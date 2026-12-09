package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.nocturne.client.keybind.Bind;

/** A keyboard key or mouse button. Every KeySetting is indexed by the keybind manager for conflict detection. */
public final class KeySetting extends Setting<Bind> {
	public enum Mode { TOGGLE, HOLD }

	private final Mode mode;

	public KeySetting(String id, Bind defaultValue, Mode mode) {
		super(id, defaultValue);
		this.mode = mode;
	}

	public Mode mode() {
		return mode;
	}

	public Bind bind() {
		return get();
	}

	public void clear() {
		set(Bind.NONE);
	}

	@Override
	public JsonElement write() {
		return new JsonPrimitive(get().serialize());
	}

	@Override
	protected Bind parse(JsonElement element) {
		return Bind.parse(element.getAsString());
	}
}
