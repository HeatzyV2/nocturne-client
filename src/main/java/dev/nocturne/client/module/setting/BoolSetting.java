package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting<Boolean> {
	public BoolSetting(String id, boolean defaultValue) {
		super(id, defaultValue);
	}

	public boolean value() {
		return get();
	}

	public void toggle() {
		set(!get());
	}

	@Override
	public JsonElement write() {
		return new JsonPrimitive(get());
	}

	@Override
	protected Boolean parse(JsonElement element) {
		JsonPrimitive primitive = element.getAsJsonPrimitive();
		return primitive.isBoolean() ? primitive.getAsBoolean() : null;
	}
}
