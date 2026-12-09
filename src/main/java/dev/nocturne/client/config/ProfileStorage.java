package dev.nocturne.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * File access for profiles. All writes are atomic (temp file + move) so a crash never leaves a truncated profile,
 * and unreadable files are moved aside instead of being overwritten.
 */
public final class ProfileStorage {
	public static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final String EXTENSION = ".json";

	private final Path directory;

	public ProfileStorage(Path directory) {
		this.directory = directory;
	}

	public Path directory() {
		return directory;
	}

	public List<String> list() throws IOException {
		List<String> names = new ArrayList<>();
		if (!Files.isDirectory(directory)) return names;
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(directory, "*" + EXTENSION)) {
			for (Path path : stream) {
				String file = path.getFileName().toString();
				String name = file.substring(0, file.length() - EXTENSION.length());
				if (ProfileFormat.isValidName(name)) names.add(name);
			}
		}
		names.sort(String.CASE_INSENSITIVE_ORDER);
		return names;
	}

	/** Case-insensitive existence check: Windows file systems are case-insensitive. */
	public boolean exists(String name) throws IOException {
		for (String existing : list()) if (existing.equalsIgnoreCase(name)) return true;
		return false;
	}

	public Path pathOf(String name) {
		if (!ProfileFormat.isValidName(name)) throw new IllegalArgumentException("Invalid profile name: " + name);
		Path path = directory.resolve(name + EXTENSION).normalize();
		if (!path.getParent().equals(directory.normalize())) throw new IllegalArgumentException("Invalid profile path");
		return path;
	}

	public JsonObject read(String name) throws IOException {
		return readFile(pathOf(name));
	}

	/** Reads and parses a JSON object, enforcing the size limit. */
	public static JsonObject readFile(Path path) throws IOException {
		long size = Files.size(path);
		if (size > ProfileFormat.MAX_FILE_BYTES) throw new IOException("File too large (" + size + " bytes)");
		try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
			JsonElement element = JsonParser.parseReader(reader);
			if (!element.isJsonObject()) throw new IOException("Root element is not a JSON object");
			return element.getAsJsonObject();
		} catch (RuntimeException e) {
			throw new IOException("Malformed JSON: " + e.getMessage(), e);
		}
	}

	public void write(String name, JsonObject document) throws IOException {
		writeAtomic(pathOf(name), GSON.toJson(document));
	}

	public void delete(String name) throws IOException {
		Files.deleteIfExists(pathOf(name));
	}

	public void rename(String from, String to) throws IOException {
		Path source = pathOf(from);
		Path target = pathOf(to);
		if (!from.equalsIgnoreCase(to) && exists(to)) throw new IOException("A profile named " + to + " already exists");
		JsonObject document = readFile(source);
		document.addProperty("name", to);
		writeAtomic(target, GSON.toJson(document));
		if (!source.equals(target)) Files.deleteIfExists(source);
	}

	/** Moves an unreadable file aside so the user's data is preserved for inspection. */
	public Path quarantine(String name) throws IOException {
		Path source = pathOf(name);
		String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss", Locale.ROOT));
		Path target = directory.resolve(name + ".corrupt-" + stamp + ".bak");
		Files.move(source, target, StandardCopyOption.REPLACE_EXISTING);
		return target;
	}

	public static void writeAtomic(Path target, String content) throws IOException {
		Files.createDirectories(target.getParent());
		Path temp = target.resolveSibling(target.getFileName() + ".tmp");
		Files.writeString(temp, content, StandardCharsets.UTF_8);
		try {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
