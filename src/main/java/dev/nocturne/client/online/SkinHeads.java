package dev.nocturne.client.online;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Faces of players who may not be in the world (chat friends): the skin is looked up on Mojang's session server
 * by UUID, its face and hat layers are merged into an 8×8 texture. Failures are retried after a while; until a
 * face is ready the caller draws a monogram instead.
 */
public final class SkinHeads {
	private static final long RETRY_MS = 10 * 60_000L;
	private static final Map<String, Object> HEADS = new ConcurrentHashMap<>();
	private static final Object LOADING = new Object();
	private static final ExecutorService IO = Executors.newFixedThreadPool(2, r -> {
		Thread t = new Thread(r, "Nocturne-Heads");
		t.setDaemon(true);
		return t;
	});

	private record Failed(long at) {
	}

	private SkinHeads() {
	}

	/** Face texture for a player UUID (with or without dashes), or null while it loads or when unknown. */
	public static Identifier face(String uuid) {
		if (uuid == null) return null;
		String key = uuid.replace("-", "").toLowerCase(Locale.ROOT);
		if (!key.matches("[0-9a-f]{32}")) return null;
		Object v = HEADS.get(key);
		if (v instanceof Identifier id) return id;
		if (v == LOADING) return null;
		if (v instanceof Failed f && System.currentTimeMillis() - f.at < RETRY_MS) return null;
		HEADS.put(key, LOADING);
		IO.execute(() -> load(key));
		return null;
	}

	private static void load(String key) {
		try {
			String skinUrl = skinUrl(key);
			byte[] png = skinUrl == null ? null : download(skinUrl);
			NativeImage face = png == null ? null : face(png);
			if (face == null) {
				HEADS.put(key, new Failed(System.currentTimeMillis()));
				return;
			}
			Minecraft.getInstance().execute(() -> {
				Identifier id = Identifier.fromNamespaceAndPath("nocturne", "chat_head/" + key);
				Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "nocturne-head", face));
				HEADS.put(key, id);
			});
		} catch (Exception e) {
			Nocturne.LOG.debug("Skin head for {} unavailable: {}", key, e.toString());
			HEADS.put(key, new Failed(System.currentTimeMillis()));
		}
	}

	/** The textures.minecraft.net skin URL of a player (UUID without dashes), or null. */
	public static String skinUrl(String key) throws Exception {
		var r = Backend.HTTP.send(HttpRequest.newBuilder(URI.create("https://sessionserver.mojang.com/session/minecraft/profile/" + key))
				.timeout(Duration.ofSeconds(8)).header("User-Agent", "NocturneClient").GET().build(), BodyHandlers.ofString());
		if (r.statusCode() != 200) return null;
		JsonObject profile = JsonParser.parseString(r.body()).getAsJsonObject();
		for (var p : profile.getAsJsonArray("properties")) {
			JsonObject prop = p.getAsJsonObject();
			if (!"textures".equals(prop.get("name").getAsString())) continue;
			String json = new String(Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8);
			JsonObject textures = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures");
			if (textures == null || !textures.has("SKIN")) return null;
			String url = textures.getAsJsonObject("SKIN").get("url").getAsString();
			// Mojang serves skins from textures.minecraft.net only; anything else is ignored.
			return url.startsWith("http://textures.minecraft.net/") || url.startsWith("https://textures.minecraft.net/")
					? url.replaceFirst("^http://", "https://") : null;
		}
		return null;
	}

	public static byte[] download(String url) throws Exception {
		var r = Backend.HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10)).GET().build(), BodyHandlers.ofByteArray());
		return r.statusCode() == 200 && r.body().length < 2_000_000 ? r.body() : null;
	}

	/** Face (8,8)-(16,16) with the hat layer (40,8) drawn over it. */
	public static NativeImage face(byte[] png) throws Exception {
		try (NativeImage skin = NativeImage.read(png)) {
			if (skin.getWidth() < 64 || skin.getHeight() < 32) return null;
			int s = skin.getWidth() / 64;
			// Old skins (and some new ones) leave the hat layer fully opaque, often black: Minecraft ignores it then.
			boolean hatUsable = false;
			for (int y = 0; y < 8 && !hatUsable; y++) {
				for (int x = 0; x < 8; x++) {
					if (((skin.getPixel((40 + x) * s, (8 + y) * s) >>> 24) & 0xFF) < 255) {
						hatUsable = true;
						break;
					}
				}
			}
			NativeImage out = new NativeImage(8, 8, true);
			for (int y = 0; y < 8; y++) {
				for (int x = 0; x < 8; x++) {
					int base = skin.getPixel((8 + x) * s, (8 + y) * s) | 0xFF000000;
					int hat = hatUsable ? skin.getPixel((40 + x) * s, (8 + y) * s) : 0;
					int a = (hat >>> 24) & 0xFF;
					out.setPixel(x, y, a == 0 ? base : blend(base, hat, a / 255f));
				}
			}
			return out;
		}
	}

	private static int blend(int under, int over, float a) {
		int r = Math.round(((over >> 16) & 0xFF) * a + ((under >> 16) & 0xFF) * (1 - a));
		int g = Math.round(((over >> 8) & 0xFF) * a + ((under >> 8) & 0xFF) * (1 - a));
		int b = Math.round((over & 0xFF) * a + (under & 0xFF) * (1 - a));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}
}
