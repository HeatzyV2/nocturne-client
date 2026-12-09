package dev.nocturne.client.online;

import dev.nocturne.client.core.Nocturne;

/**
 * Stops calling a service that keeps failing. After {@code threshold} failures in a row it opens for
 * {@code baseOpenMs}, doubling on each new failure up to {@code maxOpenMs}; one success closes it again.
 * While open, {@link #allow()} lets a single probe through once the delay has passed.
 */
final class CircuitBreaker {
	private final String name;
	private final int threshold;
	private final long baseOpenMs;
	private final long maxOpenMs;
	private int failures;
	private long openUntil;
	private long openFor;
	private boolean probing;

	CircuitBreaker(String name, int threshold, long baseOpenMs, long maxOpenMs) {
		this.name = name;
		this.threshold = threshold;
		this.baseOpenMs = baseOpenMs;
		this.maxOpenMs = maxOpenMs;
	}

	synchronized boolean isOpen() {
		return failures >= threshold && System.currentTimeMillis() < openUntil;
	}

	/** Whether a call may go out now. Pair every {@code true} with success, failure or release. */
	synchronized boolean allow() {
		if (failures < threshold) return true;
		if (System.currentTimeMillis() < openUntil || probing) return false;
		probing = true;
		return true;
	}

	/** The allowed call did not happen after all. */
	synchronized void release() {
		probing = false;
	}

	synchronized void success() {
		if (failures >= threshold) Nocturne.LOG.info("{}: reachable again", name);
		failures = 0;
		openFor = 0;
		probing = false;
	}

	synchronized void failure(String why) {
		probing = false;
		failures++;
		if (failures >= threshold) {
			openFor = openFor == 0 ? baseOpenMs : Math.min(maxOpenMs, openFor * 2);
			openUntil = System.currentTimeMillis() + openFor;
			Nocturne.LOG.warn("{}: {} (paused {} s)", name, why, openFor / 1000);
		}
	}
}
