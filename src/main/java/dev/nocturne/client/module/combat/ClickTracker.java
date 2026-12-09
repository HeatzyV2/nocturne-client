package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.core.event.MouseInputEvent;

/**
 * Counts real mouse clicks (left and right) over the last second using fixed ring buffers. Shared by the CPS
 * counter and keystrokes. Clicks made while a screen is open are ignored.
 */
public final class ClickTracker {
	private static final int CAPACITY = 64;
	private final long[] left = new long[CAPACITY];
	private final long[] right = new long[CAPACITY];
	private int leftHead;
	private int rightHead;

	public ClickTracker(EventBus bus) {
		bus.subscribe(MouseInputEvent.class, event -> {
			if (!event.isPress() || event.screenOpen()) return;
			record(event.button(), System.currentTimeMillis());
		});
	}

	public void record(int button, long now) {
		if (button == 0) {
			left[leftHead] = now;
			leftHead = (leftHead + 1) % CAPACITY;
		} else if (button == 1) {
			right[rightHead] = now;
			rightHead = (rightHead + 1) % CAPACITY;
		}
	}

	public int leftCps() {
		return count(left, System.currentTimeMillis());
	}

	public int rightCps() {
		return count(right, System.currentTimeMillis());
	}

	public int leftCps(long now) {
		return count(left, now);
	}

	private static int count(long[] buffer, long now) {
		int n = 0;
		for (long t : buffer) if (t > 0 && now - t < 1000) n++;
		return n;
	}
}
