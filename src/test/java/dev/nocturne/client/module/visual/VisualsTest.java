package dev.nocturne.client.module.visual;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class VisualsTest {
	@Test
	void clockHoursMapToWorldTicks() {
		assertEquals(0, CustomTimeModule.ticks(6));
		assertEquals(6000, CustomTimeModule.ticks(12));
		assertEquals(18000, CustomTimeModule.ticks(0));
	}

	@Test
	void guiTintMultipliesEveryChannel() {
		assertEquals(0x80FF0000, GuiTint.multiply(0xFFFF0000, 0x80FFFFFF));
		GuiTint.set(GuiTint.NONE);
		assertEquals(0x12345678, GuiTint.apply(0x12345678));
	}
}
