package dev.nocturne.client.core;

import net.minecraft.util.Util;

import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The threads that load resources. Same number as Minecraft's own, but one that waits for another's work is replaced
 * in the meantime: with Continuity installed, Minecraft's all waited but one, which then did everything alone.
 * They end a few seconds after the loading.
 */
public final class ReloadThreads {
	private static final AtomicInteger COUNT = new AtomicInteger();
	private static final int CORES = Util.maxAllowedExecutorThreads();
	/** How many waiting threads may be replaced at once, as in Minecraft's pool: with too few, all could end up waiting. */
	private static final int SPARE = 256;

	public static final ForkJoinPool POOL = new ForkJoinPool(CORES, pool -> {
		ForkJoinWorkerThread thread = new ForkJoinWorkerThread(pool) {
		};
		thread.setName("Nocturne-Reload-" + COUNT.incrementAndGet());
		return thread;
	}, null, true, CORES, CORES + SPARE, CORES, pool -> true, 5, TimeUnit.SECONDS);

	private ReloadThreads() {
	}
}
