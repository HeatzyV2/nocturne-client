package dev.nocturne.client.module.pvp;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Things hidden on screen while the server has not answered yet. Each one comes back on its own after its timeout,
 * so a refused action or a lost packet never leaves a ghost. Read from render and chunk-building threads.
 */
public final class PendingHides<K> {
	private final Map<K, Integer> ticksLeft = new ConcurrentHashMap<>();

	public void hide(K key, int ticks) {
		// Hitting again does not hide for longer.
		ticksLeft.putIfAbsent(key, ticks);
	}

	public boolean isHidden(K key) {
		return ticksLeft.containsKey(key);
	}

	/** The server said something about it: show the truth. Returns whether it was hidden. */
	public boolean release(K key) {
		return ticksLeft.remove(key) != null;
	}

	/** One client tick; {@code shown} receives what timed out. */
	public void tick(Consumer<K> shown) {
		for (var entry : ticksLeft.entrySet()) {
			if (entry.getValue() <= 1) {
				ticksLeft.remove(entry.getKey());
				shown.accept(entry.getKey());
			} else {
				entry.setValue(entry.getValue() - 1);
			}
		}
	}

	public void clear(Consumer<K> shown) {
		ticksLeft.keySet().forEach(shown);
		ticksLeft.clear();
	}

	public boolean isEmpty() {
		return ticksLeft.isEmpty();
	}
}
