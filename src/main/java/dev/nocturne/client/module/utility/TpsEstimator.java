package dev.nocturne.client.module.utility;

import java.util.ArrayDeque;

/**
 * Server TPS from the time packets the server sends about once a second: game ticks elapsed over real time elapsed,
 * averaged over the last few packets.
 */
public final class TpsEstimator {
	private static final int WINDOW = 5;
	/** Packets closer than this (a resend or a burst after lag) are merged into the next interval. */
	private static final long MIN_INTERVAL_NANOS = 500_000_000L;

	private final ArrayDeque<long[]> intervals = new ArrayDeque<>();
	private long lastGameTime = Long.MIN_VALUE;
	private long lastNanos;

	public void reset() {
		intervals.clear();
		lastGameTime = Long.MIN_VALUE;
	}

	public void onTimePacket(long gameTime, long nanos) {
		if (lastGameTime == Long.MIN_VALUE || gameTime < lastGameTime) {
			reset();
			lastGameTime = gameTime;
			lastNanos = nanos;
			return;
		}
		long elapsed = nanos - lastNanos;
		if (elapsed < MIN_INTERVAL_NANOS) return;
		intervals.addLast(new long[] {gameTime - lastGameTime, elapsed});
		while (intervals.size() > WINDOW) intervals.removeFirst();
		lastGameTime = gameTime;
		lastNanos = nanos;
	}

	/** Ticks per second, at most 20; NaN until two packets have arrived. */
	public double tps() {
		long ticks = 0, nanos = 0;
		for (long[] i : intervals) {
			ticks += i[0];
			nanos += i[1];
		}
		return nanos == 0 ? Double.NaN : Math.min(20.0, ticks * 1.0e9 / nanos);
	}
}
