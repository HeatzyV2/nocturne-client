package dev.nocturne.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * The documented, versioned profile format (see {@code docs/PROFILE_FORMAT.md}) and its structural validation.
 */
public final class ProfileFormat {
	public static final String FORMAT_ID = "nocturne-profile";
	/** Hard limit for imported files: a real profile is a few kilobytes. */
	public static final long MAX_FILE_BYTES = 512 * 1024;
	public static final int MAX_NAME_LENGTH = 32;
	private static final Pattern NAME = Pattern.compile("[\\p{L}\\p{N} _\\-.()']{1," + MAX_NAME_LENGTH + "}");
	private static final String[] SECTIONS = {"modules", "appearance", "preferences"};

	private ProfileFormat() {
	}

	public static boolean isValidName(String name) {
		if (name == null) return false;
		String trimmed = name.trim();
		return !trimmed.isEmpty() && trimmed.equals(name) && NAME.matcher(name).matches()
				&& !trimmed.startsWith(".") && !trimmed.endsWith(".");
	}

	/** Turns arbitrary text into a valid profile name (used for imports). */
	public static String sanitizeName(String raw) {
		if (raw == null) return "Profile";
		StringBuilder sb = new StringBuilder();
		for (char c : raw.trim().toCharArray()) {
			if (sb.length() >= MAX_NAME_LENGTH) break;
			String s = String.valueOf(c);
			if (NAME.matcher(s).matches()) sb.append(c);
		}
		String result = sb.toString().trim();
		while (result.startsWith(".")) result = result.substring(1);
		while (result.endsWith(".")) result = result.substring(0, result.length() - 1);
		result = result.trim();
		return result.isEmpty() ? "Profile" : result;
	}

	/** Structural validation of an already migrated document. Returns a list of problems (empty = valid). */
	public static List<String> validate(JsonObject root) {
		List<String> errors = new ArrayList<>();
		JsonElement format = root.get("format");
		if (format == null || !format.isJsonPrimitive() || !FORMAT_ID.equals(format.getAsString())) {
			errors.add("missing or unknown 'format' marker");
		}
		if (ConfigMigration.schemaOf(root) != ConfigMigration.CURRENT_SCHEMA) {
			errors.add("unsupported schema");
		}
		for (String section : SECTIONS) {
			JsonElement element = root.get(section);
			if (element != null && !element.isJsonObject()) errors.add("'" + section + "' must be an object");
		}
		JsonElement modules = root.get("modules");
		if (modules != null && modules.isJsonObject()) {
			for (var entry : modules.getAsJsonObject().entrySet()) {
				if (!entry.getValue().isJsonObject()) errors.add("module '" + entry.getKey() + "' must be an object");
			}
		}
		return errors;
	}
}
