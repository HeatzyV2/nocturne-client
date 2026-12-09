package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.client.keybind.Bind;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * An ordered, named collection of settings that (de)serialises as a JSON object.
 * Modules, HUD elements, the appearance system and the client preferences all use one.
 */
public class SettingGroup {
	private final String translationPrefix;
	private final Map<String, Setting<?>> settings = new LinkedHashMap<>();
	private Runnable changeListener = () -> {};

	public SettingGroup(String translationPrefix) {
		this.translationPrefix = translationPrefix;
	}

	public <S extends Setting<?>> S add(S setting) {
		if (settings.containsKey(setting.id())) {
			throw new IllegalStateException("Duplicate setting id " + setting.id() + " in " + translationPrefix);
		}
		setting.setTranslationKey(translationPrefix + "." + setting.id());
		settings.put(setting.id(), setting);
		setting.onChange(v -> changeListener.run());
		return setting;
	}

	public BoolSetting bool(String id, boolean def) {
		return add(new BoolSetting(id, def));
	}

	public NumberSetting number(String id, double def, double min, double max, double step) {
		return add(new NumberSetting(id, def, min, max, step));
	}

	public <E extends Enum<E>> EnumSetting<E> choice(String id, E def) {
		return add(new EnumSetting<>(id, def));
	}

	public ColorSetting color(String id, int argb, boolean alpha) {
		return add(new ColorSetting(id, argb, alpha));
	}

	public KeySetting key(String id, Bind def, KeySetting.Mode mode) {
		return add(new KeySetting(id, def, mode));
	}

	public void setChangeListener(Runnable listener) {
		this.changeListener = listener == null ? () -> {} : listener;
	}

	public Collection<Setting<?>> all() {
		return Collections.unmodifiableCollection(settings.values());
	}

	public Setting<?> get(String id) {
		return settings.get(id);
	}

	public String translationPrefix() {
		return translationPrefix;
	}

	public void resetAll() {
		for (Setting<?> setting : settings.values()) setting.reset();
	}

	public JsonObject write() {
		JsonObject object = new JsonObject();
		for (Setting<?> setting : settings.values()) object.add(setting.id(), setting.write());
		return object;
	}

	/** Applies known keys; unknown keys are ignored, missing keys fall back to defaults when {@code resetMissing}. */
	public void read(JsonObject object, boolean resetMissing) {
		for (Setting<?> setting : settings.values()) {
			JsonElement element = object == null ? null : object.get(setting.id());
			if (element != null) setting.read(element);
			else if (resetMissing) setting.reset();
		}
	}
}
