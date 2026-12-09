package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

/** One choice among the constants of an enum. Rendered as a dropdown (or segmented control for 2-3 options). */
public final class EnumSetting<E extends Enum<E>> extends Setting<E> {
	private final E[] values;

	public EnumSetting(String id, E defaultValue) {
		super(id, defaultValue);
		this.values = defaultValue.getDeclaringClass().getEnumConstants();
	}

	public E[] values() {
		return values;
	}

	public E value() {
		return get();
	}

	public void cycle(int direction) {
		int index = Math.floorMod(get().ordinal() + direction, values.length);
		set(values[index]);
	}

	/** Translation key of a constant: {@code nocturne.enum.<enumname>.<constant>}. */
	public static String labelKey(Enum<?> constant) {
		return "nocturne.enum." + constant.getDeclaringClass().getSimpleName().toLowerCase(Locale.ROOT)
				+ "." + constant.name().toLowerCase(Locale.ROOT);
	}

	@Override
	public JsonElement write() {
		return new JsonPrimitive(get().name());
	}

	@Override
	protected E parse(JsonElement element) {
		String name = element.getAsString();
		for (E value : values) {
			if (value.name().equalsIgnoreCase(name)) return value;
		}
		return null;
	}
}
