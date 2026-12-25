package dev.nocturne.client.core;

import com.sun.management.ThreadMXBean;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.navigation.Nav;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Development performance run, enabled only with {@code -Dnocturne.perftest=true}. Measures the main menu, then in the
 * test world: everything off, the current configuration, the ClickGUI, every module alone, and every module together.
 * Each phase turns the camera once around, so phases see the same landscape. Logs one {@code PERF} line per phase with
 * the frame time, render-thread CPU time and render-thread allocation per frame, then quits. It switches modules, so
 * run it on a copy of the configuration. {@code quick} instead of {@code true} (gradle {@code -Pperftest=quick}) skips the module sweep.
 */
final class PerfSelfTest {
	private static final String WORLD = "Nocturne Test";
	private static final int WARMUP_TICKS = 200, SETTLE_TICKS = 5, MEASURE_TICKS = 30;
	/** Talk to other programs or services. */
	private static final Set<String> SKIPPED = Set.of("discord_rpc", "discord_presence");

	private static final String TERRAIN = "Nocturne Terrain";

	private record Phase(String name, Runnable setup) {
	}

	private final Nocturne nocturne;
	private final ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
	private final List<Phase> phases = new ArrayList<>();
	private final List<Module> configured = new ArrayList<>();
	private final long[] frames = new long[200_000];
	private int phase = -1, ticks, count, menuTicks, worldTicks;
	private boolean opened, measuring;
	private long lastFrame, startCpu, startBytes;

	PerfSelfTest(Nocturne nocturne) {
		this.nocturne = nocturne;
		ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
			if (mc.level == null) ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> frame());
		});
	}

	static boolean enabled() {
		return System.getProperty("nocturne.perftest") != null;
	}

	/** Called every rendered frame. */
	void frame() {
		if (!measuring) return;
		long now = System.nanoTime();
		if (lastFrame != 0 && count < frames.length) frames[count++] = now - lastFrame;
		lastFrame = now;
	}

	void tick(Minecraft mc) {
		if (!opened) {
			if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
			menuTicks++;
			if (menuTicks == 1) {
				mc.options.pauseOnLostFocus = false;
				mc.options.framerateLimit().set(260);
				mc.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
			}
			if (menuTicks == 100) begin();
			if (menuTicks < 200) return;
			end("main_menu");
			opened = true;
			if (terrain() && !mc.getLevelSource().levelExists(TERRAIN)) {
				var settings = new net.minecraft.world.level.LevelSettings(TERRAIN, net.minecraft.world.level.GameType.CREATIVE, false,
						net.minecraft.world.Difficulty.PEACEFUL, true, new net.minecraft.world.level.gamerules.GameRules(net.minecraft.world.flag.FeatureFlags.VANILLA_SET),
						net.minecraft.world.level.WorldDataConfiguration.DEFAULT);
				mc.createWorldOpenFlows().createFreshLevel(TERRAIN, settings, new net.minecraft.world.level.levelgen.WorldOptions(0L, true, false),
						net.minecraft.world.level.levelgen.presets.WorldPresets::createNormalWorldDimensions, null);
				return;
			}
			mc.createWorldOpenFlows().openWorld(terrain() ? TERRAIN : WORLD, () -> Nocturne.LOG.error("Perf test: could not open {}", WORLD));
			return;
		}
		// A module may have reloaded the packs: quitting or measuring during that is wrong (it even crashed on exit).
		if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
		if (++worldTicks < WARMUP_TICKS) {
			mc.player.setYRot(mc.player.getYRot() + 12f);
			return;
		}
		if (phase < 0) {
			plan(mc);
			next();
			return;
		}
		ticks++;
		if (ticks == SETTLE_TICKS) begin();
		if (ticks >= SETTLE_TICKS) mc.player.setYRot(mc.player.getYRot() + 12f);
		mc.player.setXRot(8f);
		if (ticks == SETTLE_TICKS + MEASURE_TICKS) {
			end(phases.get(phase).name);
			if (phase + 1 == phases.size()) mc.stop();
			else next();
		}
	}

	/** A real landscape with only the video settings compared: the flat test world has nothing to draw. */
	private static boolean terrain() {
		return "terrain".equals(System.getProperty("nocturne.perftest"));
	}

	/** What each part of Cosmos costs, at night with a sword in hand. */
	private void cosmos(Minecraft mc) {
		var cosmos = (dev.nocturne.client.cosmos.CosmosModule) nocturne.modules().get("cosmos");
		String[] parts = {"sky", "weapons", "stars", "kills", "armor", "light_sky"};
		mc.player.connection.sendCommand("time set 18000");
		mc.player.connection.sendCommand("item replace entity @s weapon.mainhand with minecraft:diamond_sword");
		for (int round = 0; round < 2; round++) {
			for (String on : new String[]{"", "sky", "sky light_sky", "weapons", "stars", "sky weapons stars kills armor"}) {
				phases.add(new Phase(on.isEmpty() ? "off" : "cosmos " + on, () -> {
					allOff();
					for (String part : parts) for (var s : cosmos.settings().all()) if (s.id().equals(part)) ((dev.nocturne.client.module.setting.BoolSetting) s).set(java.util.List.of(on.split(" ")).contains(part));
					cosmos.world.set(dev.nocturne.client.cosmos.CosmosWorld.GALAXY);
					cosmos.setEnabled(!on.isEmpty());
				}));
			}
		}
		phases.add(new Phase("cosmos execution", () -> cosmos.preview(false)));
	}

	private void plan(Minecraft mc) {
		if (terrain()) {
			phases.add(new Phase("video_high", () -> {
				allOff();
				mc.options.graphicsPreset().set(net.minecraft.client.GraphicsPreset.FANCY);
			}));
			for (int i = 0; i < 5; i++) phases.add(new Phase("video_high", () -> {}));
			phases.add(new Phase("performance_mode", () -> nocturne.preferences().performanceMode.set(true)));
			for (int i = 0; i < 2; i++) phases.add(new Phase("performance_mode", () -> {}));
			phases.add(new Phase("video_high", () -> nocturne.preferences().performanceMode.set(false)));
			return;
		}
		if ("cosmos".equals(System.getProperty("nocturne.perftest"))) {
			cosmos(mc);
			return;
		}
		for (Module m : nocturne.modules().all()) if (m.isEnabled()) configured.add(m);
		phases.add(new Phase("off", this::allOff));
		phases.add(new Phase("configured", () -> configured.forEach(m -> m.setEnabled(true))));
		phases.add(new Phase("off", this::allOff));
		phases.add(new Phase("configured", () -> configured.forEach(m -> m.setEnabled(true))));
		for (Nav nav : new Nav[]{Nav.OVERVIEW, Nav.VISUAL}) {
			phases.add(new Phase("clickgui_" + nav.name().toLowerCase(Locale.ROOT), () -> {
				ClickGuiScreen gui = new ClickGuiScreen(null);
				mc.setScreen(gui);
				gui.navigate(nav);
			}));
		}
		phases.add(new Phase("off", () -> {
			mc.setScreen(null);
			allOff();
		}));
		List<Module> all = new ArrayList<>();
		for (Module m : nocturne.modules().all()) if (m.isToggleable() && !SKIPPED.contains(m.id())) all.add(m);
		if (!"quick".equals(System.getProperty("nocturne.perftest"))) {
			int i = 0;
			for (Module m : all) {
				if (++i % 10 == 0) phases.add(new Phase("off", this::allOff));
				phases.add(new Phase("module_" + m.id(), () -> {
					allOff();
					m.setEnabled(true);
				}));
			}
		}
		// Twice each: the first one still rebuilds the chunks.
		String[] video = new String[1];
		phases.add(new Phase("video_high", () -> {
			mc.options.graphicsPreset().set(net.minecraft.client.GraphicsPreset.FANCY);
			video[0] = video(mc);
		}));
		phases.add(new Phase("video_high", this::allOff));
		for (int i = 0; i < 2; i++) phases.add(new Phase("performance_mode", () -> nocturne.preferences().performanceMode.set(true)));
		for (int i = 0; i < 2; i++) phases.add(new Phase("video_high", () -> nocturne.preferences().performanceMode.set(false)));
		phases.add(new Phase("off", () -> Nocturne.LOG.info("PERF video settings restored: {}", video(mc).equals(video[0]))));
		for (ModuleCategory category : ModuleCategory.values()) {
			phases.add(new Phase("category_" + category.name().toLowerCase(Locale.ROOT), () -> {
				allOff();
				for (Module m : all) if (m.category() == category) m.setEnabled(true);
			}));
		}
		phases.add(new Phase("everything", () -> all.forEach(m -> m.setEnabled(true))));
		phases.add(new Phase("off", this::allOff));
	}

	private static String video(Minecraft mc) {
		var o = mc.options;
		return java.util.stream.Stream.of(o.renderDistance(), o.simulationDistance(), o.entityDistanceScaling(), o.entityShadows(), o.ambientOcclusion(),
				o.cutoutLeaves(), o.improvedTransparency(), o.vignette(), o.cloudStatus(), o.particles(), o.textureFiltering(), o.prioritizeChunkUpdates(),
				o.chunkSectionFadeInTime(), o.biomeBlendRadius(), o.weatherRadius(), o.menuBackgroundBlurriness()).map(v -> String.valueOf(v.get())).toList().toString();
	}

	private void allOff() {
		for (Module m : nocturne.modules().all()) if (m.isEnabled()) m.setEnabled(false);
	}

	private void next() {
		phase++;
		ticks = 0;
		try {
			phases.get(phase).setup.run();
		} catch (RuntimeException e) {
			Nocturne.LOG.error("Perf test: {} could not start", phases.get(phase).name, e);
		}
	}

	private void begin() {
		count = 0;
		lastFrame = 0;
		startCpu = threads.getCurrentThreadCpuTime();
		startBytes = threads.getCurrentThreadAllocatedBytes();
		measuring = true;
	}

	private void end(String name) {
		measuring = false;
		double cpu = (threads.getCurrentThreadCpuTime() - startCpu) / 1e3 / Math.max(1, count);
		double kb = (threads.getCurrentThreadAllocatedBytes() - startBytes) / 1024.0 / Math.max(1, count);
		long[] f = Arrays.copyOf(frames, count);
		Arrays.sort(f);
		long total = 0;
		for (long v : f) total += v;
		Nocturne.LOG.info(String.format(Locale.ROOT, "PERF %-32s fps=%7.1f p50us=%7.1f p99us=%8.1f cpuUs=%7.1f allocKb=%8.1f",
				name, count * 1e9 / Math.max(1, total), us(f, .5), us(f, .99), cpu, kb));
	}

	private static double us(long[] f, double q) {
		return f.length == 0 ? 0 : f[(int) Math.min(f.length - 1, q * f.length)] / 1e3;
	}
}
