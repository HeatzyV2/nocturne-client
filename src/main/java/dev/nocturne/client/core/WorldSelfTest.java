package dev.nocturne.client.core;

import dev.nocturne.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Development in-world test, enabled only with {@code -Dnocturne.worldtest=true}: opens the throwaway world
 * {@code run/saves/Nocturne Test}, switches the world modules on one by one and saves real screenshots into
 * {@code screenshots/nocturne-worldtest-*.png}, then quits. Never active in a normal game.
 */
final class WorldSelfTest {
	private static final String WORLD = "Nocturne Test";
	private static final int STEP_TICKS = 30;

	private final List<Runnable> steps = new ArrayList<>();
	private final Nocturne nocturne;
	private boolean opened;
	private int ready = -1;
	private int tick;
	private int index;
	private int burstRemaining, burstFrame, burstEvery, burstWait;
	private String burstName;

	static boolean enabled() {
		return Boolean.getBoolean("nocturne.worldtest");
	}

	WorldSelfTest(Nocturne nocturne) {
		this.nocturne = nocturne;
	}

	/** Steps are added once the world is loaded, so modules are registered and the player exists. */
	private void plan(Minecraft mc) {
		command(mc, "gamemode creative");
		command(mc, "time set 6000");
		command(mc, "weather clear");
		command(mc, "item replace entity @s hotbar.0 with minecraft:diamond_sword");
		steps.add(() -> {
			mc.player.getInventory().setSelectedSlot(0);
			mc.player.setXRot(12f);
		});
		steps.add(() -> shot("00-vanilla-sword"));
		with("cs_knives", m -> m.setEnabled(true));
		for (String type : new String[]{"KARAMBIT", "BUTTERFLY", "M9_BAYONET", "FLIP", "HUNTSMAN", "KUKRI", "TALON", "URSUS"}) {
			with("cs_knives", m -> set(m, "knife", type));
			steps.add(() -> shot("knife-" + type.toLowerCase()));
		}
		with("cs_knives", m -> set(m, "knife", "KARAMBIT"));
		for (String size : new String[]{"0.6", "1.5", "1.0"}) {
			with("cs_knives", m -> set(m, "size", size));
			steps.add(() -> shot("knife-size-" + size));
		}
		for (String finish : new String[]{"AMETHYST_MARBLE", "BLACKOUT", "SOLAR_FADE", "DAMASCUS", "CRIMSON_WEB", "AURORA", "OBSIDIAN_GOLD", "EMBER"}) {
			with("cs_knives", m -> set(m, "skin", finish));
			steps.add(() -> shot("finish-" + finish.toLowerCase()));
		}
		with("cs_knives", m -> set(m, "skin", "FACTORY"));
		for (String type : new String[]{"KARAMBIT", "BUTTERFLY", "M9_BAYONET"}) {
			with("cs_knives", m -> set(m, "knife", type));
			steps.add(() -> {
				((dev.nocturne.client.module.visual.knife.CsKnivesModule) nocturne.modules().get("cs_knives")).inspectNow();
				burst("inspect-" + type.toLowerCase(), 9, 6);
			});
		}
		with("cs_knives", m -> m.setEnabled(false));
		steps.add(() -> {
			mc.player.setXRot(30f);
			shot("10-world-before");
		});
		with("reflections", m -> m.setEnabled(true));
		steps.add(() -> shot("10-world-reflections"));
		command(mc, "weather rain");
		steps.add(() -> {
		});
		steps.add(() -> shot("10-world-reflections-rain"));
		command(mc, "weather clear");
		with("reflections", m -> m.setEnabled(false));
		with("jump_circles", m -> m.setEnabled(true));
		steps.add(() -> {
			mc.player.setXRot(55f);
			((dev.nocturne.client.module.visual.JumpCirclesModule) nocturne.modules().get("jump_circles")).add(mc.player.position(), 1f);
			burst("jump-circle", 4, 4);
		});
		with("jump_circles", m -> m.setEnabled(false));
		command(mc, "time set 18000");
		with("fireflies", m -> m.setEnabled(true));
		steps.add(() -> mc.player.setXRot(5f));
		steps.add(() -> {
		});
		steps.add(() -> shot("30-fireflies"));
		with("fireflies", m -> m.setEnabled(false));
		command(mc, "time set 6000");
		// Ported from Nocturne 1.1, switched on from Nocturne's own modules
		with("spotify_hud", m -> m.setEnabled(true));
		with("aura", m -> m.setEnabled(true));
		steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
		steps.add(() -> {
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("20-spotify-hud"));
		// Combat modules: a real hit on a still mob, in survival with low health.
		with("spotify_hud", m -> m.setEnabled(false));
		with("aura", m -> m.setEnabled(false));
		steps.add(() -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		for (String id : new String[]{"target_hud", "reach_display", "combat_timer", "hit_sounds", "low_health", "totem_pops"}) {
			with(id, m -> m.setEnabled(true));
		}
		command(mc, "gamemode survival");
		command(mc, "summon minecraft:husk ~-2.6 ~ ~ {NoAI:1b,PersistenceRequired:1b,Health:40f,Attributes:[{id:\"minecraft:max_health\",base:40d}]}");
		command(mc, "damage @s 13");
		steps.add(() -> mc.player.setXRot(10f));
		steps.add(() -> {
			net.minecraft.world.entity.Entity target = null;
			for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
				if (e.getType() == net.minecraft.world.entity.EntityType.HUSK) target = e;
			}
			if (target == null) {
				Nocturne.LOG.error("World self-test: no husk to hit");
				return;
			}
			mc.gameMode.attack(mc.player, target);
			mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
		});
		steps.add(() -> {
		});
		steps.add(() -> shot("40-combat"));
		command(mc, "gamemode creative");
		command(mc, "kill @e[type=minecraft:husk]");
		steps.add(() -> {
			Nocturne.LOG.info("World self-test finished");
			mc.stop();
		});
	}

	void tick(Minecraft mc) {
		if (!opened) {
			if (mc.getOverlay() != null || mc.screen == null || mc.level != null) return;
			opened = true;
			Nocturne.LOG.info("World self-test: opening {}", WORLD);
			mc.createWorldOpenFlows().openWorld(WORLD, () -> Nocturne.LOG.error("World self-test: could not open {}", WORLD));
			return;
		}
		if (mc.player == null || mc.level == null || mc.screen != null) return;
		if (ready < 0) {
			ready = 0;
			return;
		}
		if (ready < 80) {
			if (++ready == 80) plan(mc);
			return;
		}
		if (burstRemaining > 0) {
			if (burstWait-- > 0) return;
			burstWait = burstEvery - 1;
			shot(burstName + "-" + burstFrame++);
			burstRemaining--;
			return;
		}
		if (++tick < STEP_TICKS || index >= steps.size()) return;
		tick = 0;
		Runnable step = steps.get(index++);
		Nocturne.LOG.info("World self-test step {}/{}", index, steps.size());
		try {
			step.run();
		} catch (RuntimeException e) {
			Nocturne.LOG.error("World self-test step failed", e);
		}
	}

	private void command(Minecraft mc, String command) {
		steps.add(() -> mc.player.connection.sendCommand(command));
	}

	private void with(String id, Consumer<Module> action) {
		steps.add(() -> {
			Module module = nocturne.modules().get(id);
			if (module == null) Nocturne.LOG.error("World self-test: no module {}", id);
			else action.accept(module);
		});
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static void set(Module module, String setting, String value) {
		var s = module.settings().get(setting);
		if (s instanceof dev.nocturne.client.module.setting.EnumSetting e) {
			e.set(Enum.valueOf(e.value().getDeclaringClass(), value));
		} else if (s instanceof dev.nocturne.client.module.setting.NumberSetting n) {
			n.set(Double.parseDouble(value));
		}
	}

	private void burst(String name, int frames, int every) {
		burstName = name;
		burstFrame = 0;
		burstRemaining = frames;
		burstEvery = every;
		burstWait = 0;
	}

	private static void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		Screenshot.grab(mc.gameDirectory, "nocturne-worldtest-" + name + ".png", mc.getMainRenderTarget(), 1,
				message -> Nocturne.LOG.info("World self-test: {}", message.getString()));
	}
}
