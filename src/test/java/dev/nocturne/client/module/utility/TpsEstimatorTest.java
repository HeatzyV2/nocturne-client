package dev.nocturne.client.module.utility;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TpsEstimatorTest {
	private static final long SECOND = 1_000_000_000L;

	@Test
	void unknownUntilTwoPackets() {
		TpsEstimator e = new TpsEstimator();
		assertTrue(Double.isNaN(e.tps()));
		e.onTimePacket(100, 0);
		assertTrue(Double.isNaN(e.tps()));
	}

	@Test
	void fullSpeedIsCappedAtTwenty() {
		TpsEstimator e = new TpsEstimator();
		e.onTimePacket(0, 0);
		e.onTimePacket(21, SECOND);
		assertEquals(20.0, e.tps(), 1e-9);
	}

	@Test
	void halfSpeedServer() {
		TpsEstimator e = new TpsEstimator();
		for (int i = 0; i <= 5; i++) e.onTimePacket(i * 20L, i * 2 * SECOND);
		assertEquals(10.0, e.tps(), 1e-9);
	}

	@Test
	void burstsAreMergedAndTimeGoingBackResets() {
		TpsEstimator e = new TpsEstimator();
		e.onTimePacket(0, 0);
		e.onTimePacket(2, SECOND / 10); // too close: merged into the next interval
		e.onTimePacket(15, SECOND);
		assertEquals(15.0, e.tps(), 1e-9);
		e.onTimePacket(5, 2 * SECOND); // new world
		assertTrue(Double.isNaN(e.tps()));
	}
}
