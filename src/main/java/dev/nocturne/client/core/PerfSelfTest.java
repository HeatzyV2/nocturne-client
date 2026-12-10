package dev.nocturne.client.core;

import net.minecraft.client.Minecraft;

/**
 * Development performance run, enabled only with {@code -Dnocturne.perftest=true}: opens the test world with the
 * current configuration, turns the camera slowly for a while, logs frame rate and frame-time percentiles, then quits.
 * Meant to be run with a profiler attached. Never active in a normal game.
 */
final class PerfSelfTest {
	private static final String WORLD = "Nocturne Test";
	private static final int WARMUP_TICKS = 200, MEASURE_TICKS = 800;

	private boolean opened;
	private int ticks;
	private long lastFrame;
	private final long[] frames = new long[200_000];
	private int count;

	static boolean enabled() {
		return Boolean.getBoolean("nocturne.perftest");
	}

	/** Called every rendered frame. */
	void frame() {
		if (ticks < WARMUP_TICKS || ticks >= WARMUP_TICKS + MEASURE_TICKS) {
			lastFrame = 0;
			return;
		}
		long now = System.nanoTime();
		if (lastFrame != 0 && count < frames.length) frames[count++] = now - lastFrame;
		lastFrame = now;
	}

	void tick(Minecraft mc) {
		if (!opened) {
			if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
			opened = true;
			mc.createWorldOpenFlows().openWorld(WORLD, () -> Nocturne.LOG.error("Perf test: could not open {}", WORLD));
			return;
		}
		if (mc.player == null || mc.level == null || mc.screen != null) return;
		ticks++;
		mc.player.setYRot(mc.player.getYRot() + 1.5f);
		mc.player.setXRot(8f);
		if (ticks == WARMUP_TICKS + MEASURE_TICKS) {
			long[] f = java.util.Arrays.copyOf(frames, count);
			java.util.Arrays.sort(f);
			long total = 0;
			for (long v : f) total += v;
			double avgMs = total / 1e6 / Math.max(1, f.length);
			Nocturne.LOG.info("PERF frames={} avgFps={} avgMs={} p50={} p95={} p99={} max={}", f.length,
					String.format("%.1f", 1000 / avgMs), String.format("%.2f", avgMs), ms(f, .5), ms(f, .95), ms(f, .99), ms(f, 1));
			mc.stop();
		}
	}

	private static String ms(long[] f, double q) {
		if (f.length == 0) return "-";
		return String.format("%.2f", f[(int) Math.min(f.length - 1, q * f.length)] / 1e6);
	}
}
