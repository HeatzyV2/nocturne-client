package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.Locale;

/** An ARGB colour, serialised as {@code #AARRGGBB}. */
public final class ColorSetting extends Setting<Integer> {
	private final boolean alpha;

	public ColorSetting(String id, int defaultArgb, boolean alpha) {
		super(id, alpha ? defaultArgb : (defaultArgb | 0xFF000000));
		this.alpha = alpha;
	}

	public boolean hasAlpha() {
		return alpha;
	}

	public int argb() {
		return get();
	}

	@Override
	protected Integer sanitize(Integer candidate) {
		return alpha ? candidate : (candidate | 0xFF000000);
	}

	public static String toHex(int argb, boolean withAlpha) {
		return withAlpha ? String.format(Locale.ROOT, "#%08X", argb) : String.format(Locale.ROOT, "#%06X", argb & 0xFFFFFF);
	}

	/** Parses {@code #RRGGBB} or {@code #AARRGGBB}; returns null when invalid. */
	public static Integer parseHex(String text) {
		if (text == null) return null;
		String s = text.trim();
		if (s.startsWith("#")) s = s.substring(1);
		if (s.length() != 6 && s.length() != 8) return null;
		try {
			long v = Long.parseLong(s, 16);
			return s.length() == 6 ? (int) (0xFF000000L | v) : (int) v;
		} catch (NumberFormatException e) {
			return null;
		}
	}

	@Override
	public JsonElement write() {
		return new JsonPrimitive(toHex(get(), true));
	}

	@Override
	protected Integer parse(JsonElement element) {
		return parseHex(element.getAsString());
	}
}
