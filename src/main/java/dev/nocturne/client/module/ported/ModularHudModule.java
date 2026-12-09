package dev.nocturne.client.module.ported;

import dev.nocturne.client.hud.compat.HudConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The extra HUD readouts of Nocturne 1.1 (minimap, reach, speed...). Elements are moved by dragging them with the
 * chat open. Readouts Nocturne already has as modules (FPS, coordinates, keystrokes, armour, effects, CPS, clock,
 * combo, ping, direction, item counter, scoreboard) are left to those modules.
 */
public final class ModularHudModule extends Module {
	private static final String[] ELEMENTS = {"minimap", "speed", "pvpinfo", "cooldowns", "itemtracker", "biome",
			"playtime", "server", "memory", "perf", "packs", "togglestatus", "bossbar"};
	private final Map<String, BoolSetting> elements = new LinkedHashMap<>();

	public ModularHudModule() {
		super("modular_hud", ModuleCategory.UTILITY, Icons.LAYERS, false);
		for (String id : ELEMENTS) elements.put(id, settings.bool(id, id.equals("minimap")));
		PortedSync.bind(this, () -> {
			HudConfig c = HudConfig.get();
			for (Map.Entry<String, BoolSetting> e : elements.entrySet()) c.setEnabled("hud_" + e.getKey(), e.getValue().value());
			c.setMasterEnabled(isEnabled());
			c.save();
		});
	}
}
