package dev.nocturne.client.core;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Remembers where the player last played (a singleplayer world or a server), so the main menu can offer to resume
 * it in one click. Stored in {@code config/nocturne/last_session.json}: plain data, never executed. A missing or
 * damaged file simply means there is nothing to resume.
 */
public final class LastSession {
	public enum Kind { WORLD, SERVER }

	/** @param id world folder name, or server address */
	public record Entry(Kind kind, String id, String name, long time) {
	}

	private static final int MAX_TEXT = 256;
	private final Path file;
	private Entry entry;

	LastSession(Path root) {
		this.file = root.resolve("last_session.json");
		this.entry = read();
	}

	public Entry get() {
		return entry;
	}

	/** Called when the player joins a world or a server. */
	void record(Minecraft mc) {
		try {
			Entry next = null;
			if (mc.hasSingleplayerServer() && mc.getSingleplayerServer() != null) {
				var server = mc.getSingleplayerServer();
				Path folder = server.getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
				if (folder != null) next = new Entry(Kind.WORLD, folder.toString(), server.getWorldData().getLevelName(), System.currentTimeMillis());
			} else {
				ServerData data = mc.getCurrentServer();
				// Realms connections have no reusable address; they are not offered for resuming.
				if (data != null && !data.isRealm() && data.ip != null && !data.ip.isBlank()) {
					next = new Entry(Kind.SERVER, data.ip, data.name == null || data.name.isBlank() ? data.ip : data.name, System.currentTimeMillis());
				}
			}
			if (next == null) return;
			entry = next;
			write(next);
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Could not remember the last session", e);
		}
	}

	/** Development self-test only: shows the resume card without joining a server. */
	void setForTest(Entry e) {
		entry = e;
	}

	private Entry read() {
		if (!Files.isRegularFile(file)) return null;
		try {
			if (Files.size(file) > 16 * 1024) return null;
			JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			Kind kind = Kind.valueOf(json.get("kind").getAsString());
			String id = json.get("id").getAsString();
			String name = json.get("name").getAsString();
			long time = json.has("time") ? json.get("time").getAsLong() : 0L;
			if (id.isBlank() || id.length() > MAX_TEXT || name.length() > MAX_TEXT) return null;
			return new Entry(kind, id, name, time);
		} catch (IOException | RuntimeException e) {
			Nocturne.LOG.warn("Ignoring unreadable {}", file.getFileName());
			return null;
		}
	}

	private void write(Entry e) {
		JsonObject json = new JsonObject();
		json.addProperty("kind", e.kind().name());
		json.addProperty("id", e.id());
		json.addProperty("name", e.name());
		json.addProperty("time", e.time());
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, json.toString(), StandardCharsets.UTF_8);
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException ex) {
			Nocturne.LOG.warn("Could not save {}", file.getFileName(), ex);
		}
	}
}
