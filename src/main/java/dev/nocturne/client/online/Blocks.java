package dev.nocturne.client.online;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.nocturne.client.i18n.Lang;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Players you blocked (stored by the Nocturne online service): no messages, emotes, cosmetics or
 * chat bubbles from them. The backend applies it both ways; this list only answers renderers without waiting.
 */
public final class Blocks {
	public record Blocked(UUID uuid, String name) {
	}

	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Nocturne-Blocks");
		t.setDaemon(true);
		return t;
	});
	private static volatile Map<UUID, Blocked> blocked = Map.of();
	private static volatile boolean loaded;

	private Blocks() {
	}

	public static boolean blocked(UUID player) {
		return blocked.containsKey(player);
	}

	public static List<Blocked> all() {
		return List.copyOf(blocked.values());
	}

	/** Loads the list once per session; called by the online loop (its thread, blocking). */
	static void load() {
		if (loaded) return;
		Backend.Response r = Backend.get("/api/social/blocks", true);
		if (r.status() == 404) loaded = true; // this backend does not know blocking yet
		if (!r.ok() || !(r.json() instanceof JsonArray list)) return;
		Map<UUID, Blocked> next = new HashMap<>();
		for (JsonElement e : list) {
			if (!(e instanceof JsonObject o)) continue;
			try {
				UUID id = uuid(o.get("uuid").getAsString());
				next.put(id, new Blocked(id, o.get("name").getAsString()));
			} catch (RuntimeException ignored) {
				// one bad row must not lose the others
			}
		}
		blocked = Map.copyOf(next);
		loaded = true;
	}

	static void reset() {
		blocked = Map.of();
		loaded = false;
	}

	/** The callback gets true once the service accepted; called on the client thread. */
	public static void set(UUID player, String name, boolean block, Consumer<Boolean> done) {
		IO.execute(() -> {
			JsonObject body = new JsonObject();
			body.addProperty("uuid", NocturneOnline.key(player));
			body.addProperty("name", name);
			String path = block ? "/api/social/blocks" : "/api/social/blocks/" + NocturneOnline.key(player) + "/remove";
			boolean ok = Backend.post(path, body, true).ok();
			if (ok) {
				Map<UUID, Blocked> next = new HashMap<>(blocked);
				if (block) next.put(player, new Blocked(player, name));
				else next.remove(player);
				blocked = Map.copyOf(next);
			}
			Minecraft.getInstance().execute(() -> done.accept(ok));
		});
	}

	/** /nblock &lt;player&gt;: blocks or unblocks someone on this server, friend or not. */
	public static void registerCommand() {
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(ClientCommandManager.literal("nblock")
				.then(ClientCommandManager.argument("player", StringArgumentType.word())
						.suggests((c, b) -> SharedSuggestionProvider.suggest(c.getSource().getOnlinePlayerNames(), b))
						.executes(c -> {
							Minecraft mc = Minecraft.getInstance();
							String name = StringArgumentType.getString(c, "player");
							var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(name);
							Blocked known = blocked.values().stream().filter(b -> b.name.equalsIgnoreCase(name)).findFirst().orElse(null);
							if (known == null && info == null || info != null && info.getProfile().id().equals(mc.getUser().getProfileId())) {
								say("nocturne.block.unknown", name);
								return 0;
							}
							UUID id = known != null ? known.uuid : info.getProfile().id();
							set(id, known != null ? known.name : info.getProfile().name(), known == null,
									ok -> say(!ok ? "nocturne.block.failed" : known == null ? "nocturne.block.done" : "nocturne.block.undone", name));
							return 1;
						}))));
	}

	private static void say(String key, String name) {
		var player = Minecraft.getInstance().player;
		if (player != null) player.displayClientMessage(Component.literal("§7" + Lang.t(key, name)), false);
	}

	/** With or without dashes. */
	public static UUID uuid(String raw) {
		String s = raw.trim();
		if (s.length() == 32) s = s.substring(0, 8) + "-" + s.substring(8, 12) + "-" + s.substring(12, 16) + "-" + s.substring(16, 20) + "-" + s.substring(20);
		return UUID.fromString(s);
	}
}
