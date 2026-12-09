package dev.nocturne.client.online;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Per-player values fetched from the backend in batches (equipped cape, "is a Nocturne player").
 *
 * <p>{@link #get} never blocks: it answers what is known and queues a refresh when the value is stale; queued
 * players are sent together by {@link #flush()}. A failed batch keeps every last-known value and retries
 * later, so an outage never makes capes or badges blink away. Thread-safe.
 */
final class BatchCache<V> {
	private static final int MAX_BATCH = 100;
	private static final int MAX_ENTRIES = 2_000;

	private static final class Entry<V> {
		volatile V value;
		volatile long refreshAt;
		volatile long lastRead;
	}

	private final Function<List<UUID>, Map<UUID, V>> fetcher;
	private final long ttlPresentMs;
	private final long ttlAbsentMs;
	private final long retryMs;
	private final Map<UUID, Entry<V>> entries = new ConcurrentHashMap<>();
	private final Set<UUID> pending = ConcurrentHashMap.newKeySet();

	/** {@code fetcher} returns null when the call failed; a player missing from its map has no value. */
	BatchCache(Function<List<UUID>, Map<UUID, V>> fetcher, long ttlPresentMs, long ttlAbsentMs, long retryMs) {
		this.fetcher = fetcher;
		this.ttlPresentMs = ttlPresentMs;
		this.ttlAbsentMs = ttlAbsentMs;
		this.retryMs = retryMs;
	}

	V get(UUID uuid) {
		if (uuid == null) return null;
		long now = System.currentTimeMillis();
		Entry<V> e = entries.computeIfAbsent(uuid, k -> new Entry<>());
		e.lastRead = now;
		if (now >= e.refreshAt) pending.add(uuid);
		return e.value;
	}

	void put(UUID uuid, V value) {
		Entry<V> e = entries.computeIfAbsent(uuid, k -> new Entry<>());
		e.value = value;
		e.refreshAt = System.currentTimeMillis() + (value != null ? ttlPresentMs : ttlAbsentMs);
	}

	void clear() {
		entries.clear();
		pending.clear();
	}

	boolean hasPending() {
		return !pending.isEmpty();
	}

	/** Sends the queued players (blocking, IO thread). */
	void flush() {
		while (!pending.isEmpty()) {
			List<UUID> batch = new ArrayList<>(MAX_BATCH);
			Iterator<UUID> it = pending.iterator();
			while (it.hasNext() && batch.size() < MAX_BATCH) {
				batch.add(it.next());
				it.remove();
			}
			Map<UUID, V> result;
			try {
				result = fetcher.apply(batch);
			} catch (RuntimeException ex) {
				result = null;
			}
			long now = System.currentTimeMillis();
			for (UUID u : batch) {
				Entry<V> e = entries.get(u);
				if (e == null) continue;
				if (result == null) {
					e.refreshAt = now + retryMs;
				} else {
					V v = result.get(u);
					e.value = v;
					e.refreshAt = now + (v != null ? ttlPresentMs : ttlAbsentMs);
				}
			}
			if (result == null) break;
		}
		if (entries.size() > MAX_ENTRIES) {
			long cutoff = System.currentTimeMillis() - 10 * 60_000L;
			entries.entrySet().removeIf(en -> en.getValue().lastRead < cutoff);
		}
	}
}
