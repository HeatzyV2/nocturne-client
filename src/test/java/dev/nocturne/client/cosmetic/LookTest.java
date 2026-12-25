package dev.nocturne.client.cosmetic;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LookTest {
	@Test
	void survivesTheTrip() {
		Look look = new Look("angel", 0xFF12AB34, 1.25f, "witch_hat", "sakura", "fox", true, 0xFFFF0000, false, 0xFFFFFFFF, true, 0.3f, null, null, "petals",
				0xFF00FF00, "ht3", "lava", "galaxy", "1f3");
		assertEquals(look, Look.fromJson(look.toJson()));
	}

	@Test
	void ignoresNonsense() {
		Look look = Look.fromJson(JsonParser.parseString("{\"wings\":\"angel\",\"wings_scale\":99,\"wings_color\":\"red\",\"crown\":1,\"hat\":[]}").getAsJsonObject());
		assertEquals(1.5f, look.wingsScale());
		assertEquals(0xFFFFFFFF, look.wingsColor());
		assertFalse(look.crown());
		assertNull(look.hat());
	}
}
