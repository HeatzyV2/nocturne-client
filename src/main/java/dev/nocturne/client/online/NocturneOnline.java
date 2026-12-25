package dev.nocturne.client.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.module.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * The Nocturne online features in game: presence (heartbeat), capes from the Nocturne backend, and the
 * Nocturne badge next to other Nocturne players. Renderers only read caches here; all network work runs on
 * one background thread. Everything is inert when the online service is off ({@link Endpoints}) or the
 * "Nocturne Online" module is disabled.
 */
public final class NocturneOnline {
	/** The moon glyph of the Nocturne font (assets/minecraft/font/default.json). */
	private static final String MOON = "";
	private static final long HEARTBEAT_MS = 30_000L;

	private static final ScheduledExecutorService IO = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "Nocturne-Online");
		t.setDaemon(true);
		return t;
	});

	private static final BatchCache<String> CAPES = new BatchCache<>(NocturneOnline::fetchCapes, 60_000L, 45_000L, 30_000L);
	private static final BatchCache<Boolean> ONLINE = new BatchCache<>(NocturneOnline::fetchOnline, 60_000L, 30_000L, 30_000L);
	private static final BatchCache<Look> LOOKS = new BatchCache<>(NocturneOnline::fetchLooks, 60_000L, 45_000L, 60_000L);
	/** A look must stay the same this long before it is sent: no request for every step of a colour picker. */
	private static final long LOOK_SETTLE_MS = 3_000L;
	private static final CapeTextures TEXTURES = new CapeTextures(IO);
	private static volatile boolean started;
	private static volatile long lastHeartbeat;
	private static JsonObject sentLook = new JsonObject();
	private static JsonObject seenLook = sentLook;
	private static long seenLookAt;

	private NocturneOnline() {
	}

	/** Starts the background loop once (idempotent). */
	public static synchronized void start() {
		if (started || !Endpoints.enabled()) return;
		started = true;
		IO.scheduleWithFixedDelay(NocturneOnline::loop, 2, 1, TimeUnit.SECONDS);
	}

	private static boolean active() {
		return Endpoints.enabled() && Hooks.online != null && Hooks.online.isEnabled();
	}

	private static void loop() {
		try {
			ChatService.get().tick();
			if (!active()) return;
			Minecraft mc = Minecraft.getInstance();
			long now = System.currentTimeMillis();
			if (Backend.signedIn()) Blocks.load();
			if (mc.level != null && mc.player != null && now - lastHeartbeat >= HEARTBEAT_MS) {
				lastHeartbeat = now;
				heartbeat(mc);
			}
			if (CAPES.hasPending()) CAPES.flush();
			if (ONLINE.hasPending()) ONLINE.flush();
			if (LOOKS.hasPending()) LOOKS.flush();
			if (mc.player != null) shareLook(now);
		} catch (RuntimeException e) {
			dev.nocturne.client.core.Nocturne.LOG.debug("Nocturne online loop: {}", e.toString());
		}
	}

	/** Sends what you wear when it changed. An empty look is only sent to take back one sent before. */
	private static void shareLook(long now) {
		JsonObject look = Hooks.online.cosmetics() ? Looks.own().toJson() : new JsonObject();
		if (!look.equals(seenLook)) {
			seenLook = look;
			seenLookAt = now;
			return;
		}
		if (look.equals(sentLook) || now - seenLookAt < LOOK_SETTLE_MS) return;
		JsonObject body = new JsonObject();
		body.add("look", look.isEmpty() ? com.google.gson.JsonNull.INSTANCE : look);
		int status = Backend.post("/api/cosmetics/look", body, true).status();
		// 404: this backend does not know looks yet. Anything else that failed is tried again later.
		if (status / 100 == 2 || status == 404) sentLook = look;
		else seenLookAt = now + 30_000L;
	}

	private static void heartbeat(Minecraft mc) {
		ServerData server = mc.getCurrentServer();
		JsonObject body = new JsonObject();
		body.addProperty("uuid", key(mc.player.getUUID()));
		if (server != null) body.addProperty("server", server.ip);
		if (Backend.post("/api/users/heartbeat", body, true).ok()) ONLINE.put(mc.player.getUUID(), Boolean.TRUE);
	}

	// --- Read by renderers (any thread, never blocks) ---

	/** Cape texture to draw on this player, or null for the vanilla cape. */
	public static Identifier capeFrame(UUID player) {
		if (!active() || !Hooks.online.capes()) return null;
		String id = CAPES.get(player);
		return id == null ? null : TEXTURES.frame(id);
	}

	/** What this player wears, or null. */
	public static Look look(UUID player) {
		if (!active() || !Hooks.online.cosmetics() || Blocks.blocked(player)) return null;
		return LOOKS.get(player);
	}

	/** Development self-test only: what the service would have answered for this player. */
	public static void lookForTest(UUID player, Look look) {
		LOOKS.put(player, look);
	}

	/** Whether this player plays with Nocturne right now. */
	public static boolean isNocturnePlayer(UUID player) {
		if (!active() || !Hooks.online.badges()) return false;
		return Boolean.TRUE.equals(ONLINE.get(player));
	}

	/** "☾ " before a name, or null when the player is not a Nocturne player. */
	public static Component badge(UUID player, Component name) {
		if (name == null || !isNocturnePlayer(player) || name.getString().contains(MOON)) return null;
		return Component.empty()
				.append(Component.literal(MOON + " ").setStyle(Style.EMPTY.withColor(ChatFormatting.WHITE)))
				.append(name);
	}

	/** Forgets everything (module switched off, account changed). */
	public static void reset() {
		ChatService.get().reset();
		CAPES.clear();
		ONLINE.clear();
		LOOKS.clear();
		Blocks.reset();
		sentLook = new JsonObject();
		lastHeartbeat = 0;
		Minecraft.getInstance().execute(TEXTURES::clear);
	}

	// --- Backend calls (IO thread) ---

	static String key(UUID uuid) {
		return uuid.toString().replace("-", "");
	}

	private static JsonObject batchBody(List<UUID> uuids) {
		JsonArray arr = new JsonArray();
		for (UUID u : uuids) arr.add(key(u));
		JsonObject body = new JsonObject();
		body.add("uuids", arr);
		return body;
	}

	private static <V> Map<UUID, V> batch(String path, List<UUID> uuids, java.util.function.Function<JsonElement, V> read) {
		Backend.Response r = Backend.post(path, batchBody(uuids), true);
		JsonElement j = r.ok() ? r.json() : null;
		if (j == null || !j.isJsonObject()) return null;
		JsonObject o = j.getAsJsonObject();
		Map<UUID, V> out = new HashMap<>();
		for (UUID u : uuids) {
			JsonElement v = o.get(key(u));
			if (v == null || v.isJsonNull()) continue;
			try {
				V value = read.apply(v);
				if (value != null) out.put(u, value);
			} catch (RuntimeException ignored) {
			}
		}
		return out;
	}

	private static Map<UUID, String> fetchCapes(List<UUID> uuids) {
		// "mojang:<url>" means the player wears a Mojang cape: vanilla already draws it.
		return batch("/api/cosmetics/equipped", uuids, e -> {
			String s = e.getAsString();
			return s.isEmpty() || s.startsWith("mojang:") ? null : s;
		});
	}

	private static Map<UUID, Boolean> fetchOnline(List<UUID> uuids) {
		return batch("/api/users/online", uuids, JsonElement::getAsBoolean);
	}

	private static Map<UUID, Look> fetchLooks(List<UUID> uuids) {
		return batch("/api/cosmetics/looks", uuids, e -> e.isJsonObject() ? Look.fromJson(e.getAsJsonObject()) : null);
	}
}
