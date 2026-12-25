package dev.nocturne.client.cosmetic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Locale;

/**
 * What a player wears, as shared with the other Nocturne players ({@code /api/cosmetics/look}). Null ids mean
 * "nothing"; an id this version does not know is kept and simply draws nothing.
 */
public record Look(String wings, int wingsColor, float wingsScale, String hat, String blade, String pet, boolean crown, int gem,
		boolean halo, int haloColor, boolean companion, float companionScale, String aura, String auraColor, String jump, int jumpColor, String rank,
		String cosmosWeapon, String cosmosArmor, String stars) {
	public JsonObject toJson() {
		JsonObject o = new JsonObject();
		if (wings != null) {
			o.addProperty("wings", wings);
			o.addProperty("wings_color", hex(wingsColor));
			o.addProperty("wings_scale", wingsScale);
		}
		id(o, "hat", hat);
		id(o, "blade", blade);
		id(o, "pet", pet);
		if (crown) {
			o.addProperty("crown", true);
			o.addProperty("gem", hex(gem));
		}
		if (halo) {
			o.addProperty("halo", true);
			o.addProperty("halo_color", hex(haloColor));
		}
		if (companion) {
			o.addProperty("companion", true);
			o.addProperty("companion_scale", companionScale);
		}
		if (aura != null) {
			o.addProperty("aura", aura);
			id(o, "aura_color", auraColor);
		}
		if (jump != null) {
			o.addProperty("jump", jump);
			o.addProperty("jump_color", hex(jumpColor));
		}
		id(o, "rank", rank);
		id(o, "cosmos_weapon", cosmosWeapon);
		id(o, "cosmos_armor", cosmosArmor);
		id(o, "stars", stars);
		return o;
	}

	/** Reads what the backend sent; anything missing or malformed falls back to a safe value. */
	public static Look fromJson(JsonObject o) {
		return new Look(string(o, "wings"), color(o, "wings_color"), number(o, "wings_scale", 1, 0.5f, 1.5f), string(o, "hat"), string(o, "blade"),
				string(o, "pet"), flag(o, "crown"), color(o, "gem"), flag(o, "halo"), color(o, "halo_color"), flag(o, "companion"),
				number(o, "companion_scale", 0.25f, 0.1f, 0.5f), string(o, "aura"), string(o, "aura_color"), string(o, "jump"), color(o, "jump_color"),
				string(o, "rank"), string(o, "cosmos_weapon"), string(o, "cosmos_armor"), string(o, "stars"));
	}

	private static void id(JsonObject o, String key, String value) {
		if (value != null) o.addProperty(key, value);
	}

	private static String hex(int argb) {
		return String.format(Locale.ROOT, "#%06x", argb & 0xFFFFFF);
	}

	private static String string(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e != null && e.isJsonPrimitive() ? e.getAsString() : null;
	}

	private static boolean flag(JsonObject o, String key) {
		return "true".equals(string(o, key));
	}

	private static int color(JsonObject o, String key) {
		String s = string(o, key);
		return s != null && s.matches("#[0-9a-fA-F]{6}") ? 0xFF000000 | Integer.parseInt(s.substring(1), 16) : 0xFFFFFFFF;
	}

	private static float number(JsonObject o, String key, float fallback, float min, float max) {
		try {
			String s = string(o, key);
			return s == null ? fallback : Math.clamp(Float.parseFloat(s), min, max);
		} catch (NumberFormatException e) {
			return fallback;
		}
	}
}
