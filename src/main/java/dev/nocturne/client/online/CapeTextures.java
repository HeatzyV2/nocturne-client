package dev.nocturne.client.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Cape sheets from the backend as Minecraft textures ({@code nocturne:online_cape/<id>/<frame>}).
 *
 * <p>A sheet is a vertical strip of frames, each {@code frameW × frameH} from the catalogue, else the sheet
 * width × half the width (the vanilla 64×32 layout, scaled). Animated capes cycle through their frames at
 * the catalogue's fps. Downloads and decoding run on the IO thread, texture uploads on the game thread.
 */
final class CapeTextures {
	private record Meta(int frames, int fps, int frameW, int frameH) {
	}

	private record Loaded(Identifier[] frames, int fps) {
	}

	private static final Loaded FAILED = new Loaded(new Identifier[0], 0);
	private static final long CATALOG_TTL_MS = 10 * 60_000L;

	private final Executor io;
	private final Map<String, Loaded> loaded = new ConcurrentHashMap<>();
	private final Map<String, Long> loading = new ConcurrentHashMap<>();
	private volatile Map<String, Meta> catalog = Map.of();
	private volatile long catalogAt;

	CapeTextures(Executor io) {
		this.io = io;
	}

	/** Texture to draw for {@code capeId} right now, or null while it is not loaded (queues the download). */
	Identifier frame(String capeId) {
		Loaded l = loaded.get(capeId);
		if (l == null) {
			long now = System.currentTimeMillis();
			Long since = loading.get(capeId);
			// Retry a failed or stuck download after a while, never in a tight loop.
			if (since == null || now - since > 60_000L) {
				loading.put(capeId, now);
				io.execute(() -> download(capeId));
			}
			return null;
		}
		if (l.frames.length == 0) return null;
		if (l.frames.length == 1 || l.fps <= 0) return l.frames[0];
		int i = (int) ((System.currentTimeMillis() * l.fps / 1000L) % l.frames.length);
		return l.frames[i];
	}

	/** Forgets every texture (sign-out, settings change). Game thread. */
	void clear() {
		for (Loaded l : loaded.values()) {
			for (Identifier id : l.frames) Minecraft.getInstance().getTextureManager().release(id);
		}
		loaded.clear();
		loading.clear();
	}

	private Meta meta(String capeId) {
		long now = System.currentTimeMillis();
		if (now - catalogAt > CATALOG_TTL_MS) {
			catalogAt = now;
			Backend.Response r = Backend.get("/api/cosmetics/catalog", false);
			JsonElement j = r.ok() ? r.json() : null;
			if (j != null && j.isJsonArray()) {
				Map<String, Meta> next = new ConcurrentHashMap<>();
				for (JsonElement e : (JsonArray) j) {
					if (!e.isJsonObject()) continue;
					JsonObject o = e.getAsJsonObject();
					try {
						next.put(o.get("id").getAsString(), new Meta(intOr(o, "frames", 1), intOr(o, "fps", 0), intOr(o, "frameW", 0), intOr(o, "frameH", 0)));
					} catch (RuntimeException ignored) {
					}
				}
				catalog = next;
			}
		}
		return catalog.getOrDefault(capeId, new Meta(1, 0, 0, 0));
	}

	private static int intOr(JsonObject o, String key, int fallback) {
		return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsInt() : fallback;
	}

	private void download(String capeId) {
		Meta m = meta(capeId);
		byte[] png = Backend.getBytes("/api/cosmetics/texture/" + capeId, true);
		if (png == null) {
			loading.put(capeId, System.currentTimeMillis());
			return;
		}
		NativeImage[] frames;
		try {
			frames = decode(png, m.frameW, m.frameH);
		} catch (Exception e) {
			Nocturne.LOG.warn("Unreadable cape {}: {}", capeId, e.toString());
			loaded.put(capeId, FAILED);
			return;
		}
		NativeImage[] ready = frames;
		Minecraft.getInstance().execute(() -> {
			String safe = capeId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "_") + "-" + Integer.toHexString(capeId.hashCode());
			Identifier[] ids = new Identifier[ready.length];
			for (int f = 0; f < ready.length; f++) {
				ids[f] = Identifier.fromNamespaceAndPath("nocturne", "online_cape/" + safe + "/" + f);
				Minecraft.getInstance().getTextureManager().register(ids[f], new DynamicTexture(() -> "nocturne-cape", ready[f]));
			}
			loaded.put(capeId, new Loaded(ids, ready.length > 1 ? Math.max(1, m.fps) : 0));
			loading.remove(capeId);
		});
	}

	private static NativeImage[] decode(byte[] png, int frameW, int frameH) throws Exception {
		try (NativeImage full = NativeImage.read(png)) {
			int fw = frameW > 0 && frameW <= full.getWidth() ? frameW : full.getWidth();
			int fh = frameH > 0 ? frameH : full.getWidth() / 2;
			// The image wins over a catalogue size that does not fit it.
			if (fh <= 0 || full.getHeight() % fh != 0) {
				fw = full.getWidth();
				fh = full.getWidth() / 2;
			}
			if (fw <= 0 || fh <= 0) throw new IllegalArgumentException("bad cape size " + full.getWidth() + "x" + full.getHeight());
			int count = Math.max(1, Math.min(256, full.getHeight() / fh));
			NativeImage[] out = new NativeImage[count];
			try {
				for (int f = 0; f < count; f++) {
					NativeImage fi = new NativeImage(fw, fh, false);
					out[f] = fi;
					int y0 = f * fh;
					for (int y = 0; y < fh && y0 + y < full.getHeight(); y++) {
						for (int x = 0; x < fw; x++) fi.setPixel(x, y, full.getPixel(x, y0 + y));
					}
				}
			} catch (RuntimeException e) {
				for (NativeImage n : out) if (n != null) n.close();
				throw e;
			}
			return out;
		}
	}
}
