package dev.nocturne.client.update;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AutoUpdaterVersionTest {
	@Test
	void comparesNumbersNotText() {
		assertTrue(AutoUpdater.compareVersions("1.2.11", "1.2.9+1.21.11") > 0);
		assertTrue(AutoUpdater.compareVersions("1.2.10", "1.2.11+1.21.11") < 0);
		assertTrue(AutoUpdater.compareVersions("1.3", "1.2.99") > 0);
	}

	@Test
	void sameVersionIsNotAnUpdate() {
		assertEquals(0, AutoUpdater.compareVersions("1.2.11", "1.2.11+1.21.11"));
		assertEquals(0, AutoUpdater.compareVersions("1.2", "1.2.0"));
	}
}
