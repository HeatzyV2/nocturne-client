package dev.nocturne.client.module.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FoodInfoRegenTest {
	@Test
	void mirrorsVanillaRegeneration() {
		assertEquals(0.0F, FoodInfoModule.regen(10, 17, 5), "no regen under 18 food");
		assertEquals(4.0F, FoodInfoModule.regen(4, 20, 20), 1e-4, "capped at missing health");
		// 18 food, no saturation: 1 HP costs 6 exhaustion, which drops food to 17 and stops the regen.
		assertEquals(1.0F, FoodInfoModule.regen(20, 18, 0), 1e-4);
		// Full bar with saturation heals more than the slow path alone.
		float fast = FoodInfoModule.regen(20, 20, 12.8F);
		assertEquals(true, fast > FoodInfoModule.regen(20, 19, 0));
	}
}
