package dev.nocturne.client.i18n;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Nocturne's localisation. Strings live in the standard Minecraft language files
 * ({@code assets/nocturne/lang/en_us.json}, {@code fr_fr.json}), but Nocturne can use a language independent of
 * the game's: a French interface on an English game and vice-versa. English is the fallback for missing keys.
 */
public final class Lang {
	public enum Language {
		ENGLISH("en_us"), FRENCH("fr_fr"), GAME(null);

		final String code;

		Language(String code) {
			this.code = code;
		}
	}

	private static final Map<String, String> ENGLISH = load("en_us");
	private static final Map<String, String> FRENCH = load("fr_fr");
	private static Map<String, String> current = ENGLISH;
	private static Language language = Language.ENGLISH;

	private Lang() {
	}

	static Map<String, String> load(String code) {
		Map<String, String> map = new HashMap<>();
		try (InputStream in = Lang.class.getResourceAsStream("/assets/nocturne/lang/" + code + ".json")) {
			if (in == null) return map;
			JsonObject object = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (Map.Entry<String, JsonElement> entry : object.entrySet()) map.put(entry.getKey(), entry.getValue().getAsString());
		} catch (Exception e) {
			// Missing translations fall back to keys; never crash for a language file.
		}
		return map;
	}

	/** @param gameLanguageCode Minecraft's selected language (e.g. "fr_ca"), used when {@link Language#GAME}. */
	public static void select(Language lang, String gameLanguageCode) {
		language = lang;
		Language effective = lang;
		if (lang == Language.GAME) {
			String code = gameLanguageCode == null ? "" : gameLanguageCode.toLowerCase(Locale.ROOT);
			effective = code.startsWith("fr") ? Language.FRENCH : Language.ENGLISH;
		}
		current = effective == Language.FRENCH ? FRENCH : ENGLISH;
	}

	public static Language selected() {
		return language;
	}

	public static boolean isFrench() {
		return current == FRENCH;
	}

	public static boolean has(String key) {
		return current.containsKey(key) || ENGLISH.containsKey(key);
	}

	public static String t(String key) {
		String value = current.get(key);
		if (value == null) value = ENGLISH.get(key);
		return value == null ? key : value;
	}

	public static String t(String key, Object... args) {
		try {
			return String.format(Locale.ROOT, t(key), args);
		} catch (RuntimeException e) {
			return t(key);
		}
	}

	/** Keys present in English but missing in French (used by tests). */
	public static java.util.Set<String> missingFrench() {
		java.util.Set<String> missing = new java.util.TreeSet<>(ENGLISH.keySet());
		missing.removeAll(FRENCH.keySet());
		return missing;
	}

	public static int englishSize() {
		return ENGLISH.size();
	}
}
