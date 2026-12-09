package dev.nocturne.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Upgrades profile documents written by older Nocturne versions to the current schema.
 *
 * <p>Each step migrates from schema {@code n} to {@code n + 1}. Steps only ever reshape JSON data: a profile can
 * never contain executable content.</p>
 *
 * <ul>
 *   <li><b>0 → 1</b>: pre-release builds stored a flat {@code enabled_modules} array and a top-level
 *   {@code module_settings} object. Schema 1 groups everything per module under {@code modules}.</li>
 * </ul>
 */
public final class ConfigMigration {
	public static final int CURRENT_SCHEMA = 1;

	private static final List<UnaryOperator<JsonObject>> STEPS = List.of(ConfigMigration::v0ToV1);

	private ConfigMigration() {
	}

	public static int schemaOf(JsonObject root) {
		JsonElement schema = root.get("schema");
		if (schema == null || !schema.isJsonPrimitive() || !schema.getAsJsonPrimitive().isNumber()) return 0;
		return schema.getAsInt();
	}

	/** Returns a migrated copy. Throws {@link IllegalArgumentException} for documents from a newer client. */
	public static JsonObject migrate(JsonObject input) {
		JsonObject root = input.deepCopy();
		int schema = schemaOf(root);
		if (schema > CURRENT_SCHEMA) {
			throw new IllegalArgumentException("Profile schema " + schema + " is newer than supported " + CURRENT_SCHEMA);
		}
		for (int s = Math.max(0, schema); s < CURRENT_SCHEMA; s++) {
			root = STEPS.get(s).apply(root);
			root.addProperty("schema", s + 1);
		}
		return root;
	}

	private static JsonObject v0ToV1(JsonObject root) {
		JsonObject modules = root.has("modules") && root.get("modules").isJsonObject() ? root.getAsJsonObject("modules") : new JsonObject();
		if (root.has("enabled_modules") && root.get("enabled_modules").isJsonArray()) {
			for (JsonElement element : root.getAsJsonArray("enabled_modules")) {
				if (!element.isJsonPrimitive()) continue;
				moduleEntry(modules, element.getAsString()).addProperty("enabled", true);
			}
			root.remove("enabled_modules");
		}
		if (root.has("module_settings") && root.get("module_settings").isJsonObject()) {
			for (var entry : root.getAsJsonObject("module_settings").entrySet()) {
				if (entry.getValue().isJsonObject()) moduleEntry(modules, entry.getKey()).add("settings", entry.getValue());
			}
			root.remove("module_settings");
		}
		root.add("modules", modules);
		if (!root.has("format")) root.addProperty("format", ProfileFormat.FORMAT_ID);
		return root;
	}

	private static JsonObject moduleEntry(JsonObject modules, String id) {
		if (!modules.has(id) || !modules.get(id).isJsonObject()) modules.add(id, new JsonObject());
		return modules.getAsJsonObject(id);
	}
}
