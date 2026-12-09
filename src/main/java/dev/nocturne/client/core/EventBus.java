package dev.nocturne.client.core;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Minimal typed event bus.
 *
 * <p>Listeners are stored per exact event class in copy-on-write arrays so that {@link #post(Object)}
 * is allocation-free on the hot path (ticks, frames). Subscribing returns a {@link Subscription}
 * that modules keep and close when they are disabled.</p>
 */
public final class EventBus {
	private static final Consumer<?>[] EMPTY = new Consumer<?>[0];

	private final Map<Class<?>, Consumer<?>[]> listeners = new HashMap<>();

	public synchronized <E> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
		Consumer<?>[] current = listeners.getOrDefault(type, EMPTY);
		Consumer<?>[] next = Arrays.copyOf(current, current.length + 1);
		next[current.length] = listener;
		listeners.put(type, next);
		return () -> unsubscribe(type, listener);
	}

	private synchronized void unsubscribe(Class<?> type, Consumer<?> listener) {
		Consumer<?>[] current = listeners.get(type);
		if (current == null) return;
		for (int i = 0; i < current.length; i++) {
			if (current[i] == listener) {
				Consumer<?>[] next = new Consumer<?>[current.length - 1];
				System.arraycopy(current, 0, next, 0, i);
				System.arraycopy(current, i + 1, next, i, current.length - i - 1);
				if (next.length == 0) listeners.remove(type);
				else listeners.put(type, next);
				return;
			}
		}
	}

	@SuppressWarnings("unchecked")
	public <E> void post(E event) {
		Consumer<?>[] array;
		synchronized (this) {
			array = listeners.get(event.getClass());
		}
		if (array == null) return;
		for (Consumer<?> consumer : array) {
			((Consumer<E>) consumer).accept(event);
		}
	}

	public synchronized int listenerCount(Class<?> type) {
		Consumer<?>[] array = listeners.get(type);
		return array == null ? 0 : array.length;
	}

	@FunctionalInterface
	public interface Subscription extends AutoCloseable {
		@Override
		void close();
	}
}
