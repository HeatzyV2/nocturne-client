package dev.nocturne.client.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.setting.SettingGroup;

import java.util.Map;

/**
 * Converts the live client state (modules, HUD, keybinds, appearance, preferences) to and from a profile document.
 * The codec only reads values through {@link SettingGroup}, which validates and clamps everything.
 */
public final class ProfileCodec {
	private final ModuleManager modules;
	private final Map<String, SettingGroup> globalGroups;
	private final String clientVersion;

	/**
	 * @param globalGroups top level setting groups keyed by section name ("appearance", "preferences").
	 */
	public ProfileCodec(ModuleManager modules, Map<String, SettingGroup> globalGroups, String clientVersion) {
		this.modules = modules;
		this.globalGroups = globalGroups;
		this.clientVersion = clientVersion;
	}

	public JsonObject write(String name) {
		JsonObject root = new JsonObject();
		root.addProperty("format", ProfileFormat.FORMAT_ID);
		root.addProperty("schema", ConfigMigration.CURRENT_SCHEMA);
		root.addProperty("name", name);
		root.addProperty("client_version", clientVersion);
		JsonObject moduleSection = new JsonObject();
		for (Module module : modules.all()) {
			JsonObject entry = new JsonObject();
			if (module.isToggleable()) entry.addProperty("enabled", module.isEnabled());
			entry.addProperty("favorite", module.isFavorite());
			entry.add("toggle_key", module.toggleKey().write());
			entry.add("settings", module.settings().write());
			SettingGroup hud = hudGroup(module);
			if (hud != null) entry.add("hud", hud.write());
			moduleSection.add(module.id(), entry);
		}
		root.add("modules", moduleSection);
		for (var group : globalGroups.entrySet()) root.add(group.getKey(), group.getValue().write());
		return root;
	}

	/**
	 * Applies a migrated and validated document. Modules or settings that are absent fall back to their defaults so
	 * that loading a profile always produces the same state.
	 */
	public void apply(JsonObject root) {
		JsonObject moduleSection = objectOrEmpty(root, "modules");
		for (Module module : modules.all()) {
			JsonObject entry = objectOrEmpty(moduleSection, module.id());
			module.settings().read(objectOrNull(entry, "settings"), true);
			SettingGroup hud = hudGroup(module);
			if (hud != null) hud.read(objectOrNull(entry, "hud"), true);
			JsonElement key = entry.get("toggle_key");
			if (key != null) module.toggleKey().read(key);
			else module.toggleKey().reset();
			module.setFavorite(booleanOr(entry, "favorite", false));
			boolean enabled = booleanOr(entry, "enabled", module.defaultEnabled());
			try {
				module.setEnabled(enabled);
			} catch (RuntimeException e) {
				// A module that fails to start stays disabled; the rest of the profile still loads.
			}
		}
		for (var group : globalGroups.entrySet()) group.getValue().read(objectOrNull(root, group.getKey()), true);
	}

	private static SettingGroup hudGroup(Module module) {
		return module instanceof HudSettingsHolder holder ? holder.hudSettings() : null;
	}

	private static JsonObject objectOrEmpty(JsonObject parent, String key) {
		JsonObject object = objectOrNull(parent, key);
		return object == null ? new JsonObject() : object;
	}

	private static JsonObject objectOrNull(JsonObject parent, String key) {
		JsonElement element = parent == null ? null : parent.get(key);
		return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
	}

	private static boolean booleanOr(JsonObject object, String key, boolean fallback) {
		JsonElement element = object.get(key);
		if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) return element.getAsBoolean();
		return fallback;
	}

	/** Implemented by modules that own a HUD element with its own layout settings. */
	public interface HudSettingsHolder {
		SettingGroup hudSettings();
	}
}
