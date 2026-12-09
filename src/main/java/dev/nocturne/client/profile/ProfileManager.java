package dev.nocturne.client.profile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.client.config.ConfigMigration;
import dev.nocturne.client.config.ProfileCodec;
import dev.nocturne.client.config.ProfileFormat;
import dev.nocturne.client.config.ProfileStorage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Create, rename, delete, load, duplicate, export and import profiles.
 *
 * <p>Every operation returns a {@link Result} carrying a translation key, so the UI can report precisely what
 * happened. Nothing here throws to the caller: a broken file never prevents the client from running.</p>
 */
public final class ProfileManager {
	public static final String DEFAULT_PROFILE = "Default";

	private final ProfileStorage storage;
	private final ProfileCodec codec;
	private final Path stateFile;
	private final Consumer<String> log;
	private String active = DEFAULT_PROFILE;
	private List<String> cachedNames = new ArrayList<>();

	public ProfileManager(Path root, ProfileCodec codec, Consumer<String> log) {
		this.storage = new ProfileStorage(root.resolve("profiles"));
		this.stateFile = root.resolve("state.json");
		this.codec = codec;
		this.log = log;
	}

	public record Result(boolean success, String messageKey, String argument) {
		static Result ok(String key, String arg) {
			return new Result(true, key, arg);
		}

		static Result fail(String key, String arg) {
			return new Result(false, key, arg);
		}
	}

	// ------------------------------------------------------------------ startup / state

	/** Loads the active profile, creating "Default" on first launch. Never throws. */
	public Result initialize() {
		try {
			Files.createDirectories(storage.directory());
		} catch (IOException e) {
			log.accept("Cannot create profile directory: " + e.getMessage());
		}
		active = readActiveName();
		refreshNames();
		if (!cachedNames.contains(active)) {
			if (cachedNames.isEmpty()) {
				active = DEFAULT_PROFILE;
				return saveActive();
			}
			active = cachedNames.getFirst();
		}
		return applyFromDisk(active);
	}

	private String readActiveName() {
		try {
			if (Files.exists(stateFile)) {
				JsonObject state = ProfileStorage.readFile(stateFile);
				JsonElement name = state.get("active_profile");
				if (name != null && name.isJsonPrimitive() && ProfileFormat.isValidName(name.getAsString())) return name.getAsString();
			}
		} catch (IOException e) {
			log.accept("Ignoring unreadable state.json: " + e.getMessage());
		}
		return DEFAULT_PROFILE;
	}

	private void writeState() {
		JsonObject state = new JsonObject();
		state.addProperty("schema", 1);
		state.addProperty("active_profile", active);
		try {
			ProfileStorage.writeAtomic(stateFile, ProfileStorage.GSON.toJson(state));
		} catch (IOException e) {
			log.accept("Cannot write state.json: " + e.getMessage());
		}
	}

	public String active() {
		return active;
	}

	public List<String> names() {
		return List.copyOf(cachedNames);
	}

	public Path directory() {
		return storage.directory();
	}

	public void refreshNames() {
		try {
			cachedNames = storage.list();
		} catch (IOException e) {
			log.accept("Cannot list profiles: " + e.getMessage());
			cachedNames = new ArrayList<>();
		}
	}

	// ------------------------------------------------------------------ save

	/** Serialises the live state. Must be called on the client thread. */
	public JsonObject snapshot() {
		return codec.write(active);
	}

	public Result saveActive() {
		return write(active, snapshot());
	}

	public Result write(String name, JsonObject document) {
		try {
			storage.write(name, document);
			writeState();
			if (!cachedNames.contains(name)) refreshNames();
			return Result.ok("nocturne.profile.saved", name);
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Cannot save profile " + name + ": " + e.getMessage());
			return Result.fail("nocturne.profile.error.save", name);
		}
	}

	// ------------------------------------------------------------------ operations

	public Result load(String name) {
		if (!cachedNames.contains(name)) return Result.fail("nocturne.profile.error.missing", name);
		saveActive();
		return applyFromDisk(name);
	}

	private Result applyFromDisk(String name) {
		JsonObject document;
		try {
			document = ConfigMigration.migrate(storage.read(name));
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Profile " + name + " is unreadable (" + e.getMessage() + "), moving it aside");
			try {
				storage.quarantine(name);
			} catch (IOException ignored) {
				// Keep the file in place rather than lose it.
			}
			refreshNames();
			codec.apply(new JsonObject()); // every section missing: everything returns to its default
			active = name;
			saveActive(); // recreate a clean profile from the defaults
			return Result.fail("nocturne.profile.error.corrupt", name);
		}
		List<String> errors = ProfileFormat.validate(document);
		if (!errors.isEmpty()) {
			log.accept("Profile " + name + " failed validation: " + errors);
			return Result.fail("nocturne.profile.error.invalid", name);
		}
		codec.apply(document);
		active = name;
		writeState();
		return Result.ok("nocturne.profile.loaded", name);
	}

	public Result create(String name) {
		if (!ProfileFormat.isValidName(name)) return Result.fail("nocturne.profile.error.name", name);
		if (exists(name)) return Result.fail("nocturne.profile.error.exists", name);
		JsonObject document = new JsonObject();
		document.addProperty("format", ProfileFormat.FORMAT_ID);
		document.addProperty("schema", ConfigMigration.CURRENT_SCHEMA);
		document.addProperty("name", name);
		Result result = write(name, document);
		refreshNames();
		return result.success() ? Result.ok("nocturne.profile.created", name) : result;
	}

	public Result rename(String from, String to) {
		if (!ProfileFormat.isValidName(to)) return Result.fail("nocturne.profile.error.name", to);
		if (!from.equalsIgnoreCase(to) && exists(to)) return Result.fail("nocturne.profile.error.exists", to);
		try {
			if (from.equals(active)) saveActive();
			storage.rename(from, to);
			if (from.equals(active)) {
				active = to;
				writeState();
			}
			refreshNames();
			return Result.ok("nocturne.profile.renamed", to);
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Cannot rename profile: " + e.getMessage());
			return Result.fail("nocturne.profile.error.save", from);
		}
	}

	public Result delete(String name) {
		if (cachedNames.size() <= 1) return Result.fail("nocturne.profile.error.last", name);
		try {
			if (name.equals(active)) {
				String fallback = cachedNames.stream().filter(n -> !n.equals(name)).findFirst().orElse(DEFAULT_PROFILE);
				applyFromDisk(fallback);
			}
			storage.delete(name);
			refreshNames();
			return Result.ok("nocturne.profile.deleted", name);
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Cannot delete profile: " + e.getMessage());
			return Result.fail("nocturne.profile.error.save", name);
		}
	}

	public Result duplicate(String name) {
		try {
			JsonObject document = name.equals(active) ? snapshot() : ConfigMigration.migrate(storage.read(name));
			String copy = uniqueName(name + " copy");
			document.addProperty("name", copy);
			Result result = write(copy, document);
			refreshNames();
			return result.success() ? Result.ok("nocturne.profile.duplicated", copy) : result;
		} catch (IOException | IllegalArgumentException e) {
			return Result.fail("nocturne.profile.error.corrupt", name);
		}
	}

	public Result export(String name, Path target) {
		try {
			JsonObject document = name.equals(active) ? snapshot() : ConfigMigration.migrate(storage.read(name));
			ProfileStorage.writeAtomic(target, ProfileStorage.GSON.toJson(document));
			return Result.ok("nocturne.profile.exported", target.getFileName().toString());
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Export failed: " + e.getMessage());
			return Result.fail("nocturne.profile.error.export", name);
		}
	}

	/** Imports a profile file after size, JSON, schema and structure validation. The file is data only. */
	public Result importFile(Path source) {
		JsonObject document;
		try {
			document = ConfigMigration.migrate(ProfileStorage.readFile(source));
		} catch (IOException | IllegalArgumentException e) {
			log.accept("Import rejected: " + e.getMessage());
			return Result.fail("nocturne.profile.error.import", source.getFileName().toString());
		}
		if (!ProfileFormat.validate(document).isEmpty()) {
			return Result.fail("nocturne.profile.error.import", source.getFileName().toString());
		}
		String base;
		JsonElement nameElement = document.get("name");
		if (nameElement != null && nameElement.isJsonPrimitive()) base = nameElement.getAsString();
		else {
			String file = source.getFileName().toString();
			base = file.contains(".") ? file.substring(0, file.indexOf('.')) : file;
		}
		String name = uniqueName(ProfileFormat.sanitizeName(base));
		document.addProperty("name", name);
		Result result = write(name, document);
		refreshNames();
		return result.success() ? Result.ok("nocturne.profile.imported", name) : result;
	}

	private boolean exists(String name) {
		for (String n : cachedNames) if (n.equalsIgnoreCase(name)) return true;
		return false;
	}

	public String uniqueName(String base) {
		String trimmedBase = ProfileFormat.sanitizeName(base);
		if (!exists(trimmedBase)) return trimmedBase;
		for (int i = 2; i < 1000; i++) {
			String suffix = " " + i;
			String stem = trimmedBase.length() + suffix.length() > ProfileFormat.MAX_NAME_LENGTH
					? trimmedBase.substring(0, ProfileFormat.MAX_NAME_LENGTH - suffix.length()).trim() : trimmedBase;
			String candidate = stem + suffix;
			if (!exists(candidate)) return candidate;
		}
		return trimmedBase + " " + System.currentTimeMillis() % 10000;
	}
}
