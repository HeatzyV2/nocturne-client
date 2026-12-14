package dev.nocturne.client.module.pvp;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PendingHidesTest {
	@Test
	void timesOutOnItsOwnAndNeverExtends() {
		var hides = new PendingHides<Integer>();
		var shown = new ArrayList<Integer>();
		hides.hide(1, 2);
		hides.tick(shown::add);
		hides.hide(1, 2);
		assertTrue(hides.isHidden(1));
		hides.tick(shown::add);
		assertFalse(hides.isHidden(1));
		assertEquals(List.of(1), shown);
	}

	@Test
	void serverAnswerReleasesAtOnce() {
		var hides = new PendingHides<Integer>();
		hides.hide(7, 20);
		assertTrue(hides.release(7));
		assertFalse(hides.release(7));
	}
}
