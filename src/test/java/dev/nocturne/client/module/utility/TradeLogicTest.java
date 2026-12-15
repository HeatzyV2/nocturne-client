package dev.nocturne.client.module.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TradeLogicTest {
	private static final String BOOK = "Bibliothécaire Livre enchanté Protection IV 4 Émeraude Livre";

	@Test
	void findsEnchantmentsByNameAndExactLevel() {
		assertTrue(TradeLogic.matches("Protection IV", BOOK));
		assertTrue(TradeLogic.matches("protection 4", BOOK));
		assertFalse(TradeLogic.matches("Protection I", BOOK));
		assertFalse(TradeLogic.matches("Mending", BOOK));
	}

	@Test
	void ignoresAccentsAndAcceptsPlurals() {
		assertTrue(TradeLogic.matches("Émeraudes", BOOK));
		assertTrue(TradeLogic.matches("livres enchantes", BOOK));
		assertTrue(TradeLogic.matches("biblio", BOOK));
		assertTrue(TradeLogic.isBlank("  - "));
	}

	@Test
	void maxTradesUsesStockAndBothCosts() {
		assertEquals(4, TradeLogic.maxTrades(4, 64, 12, 10, 1));
		assertEquals(2, TradeLogic.maxTrades(12, 30, 12, 0, 0));
		assertEquals(1, TradeLogic.maxTrades(12, 64, 12, 1, 1));
		assertEquals(0, TradeLogic.maxTrades(0, 64, 12, 0, 0));
	}
}
