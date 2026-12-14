package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Sees farther under water and hides the water overlay. */
public final class ClearWaterModule extends Module {
	public final NumberSetting visibility = settings.number("visibility", 3.0, 1.5, 6.0, 0.5);
	public final BoolSetting hideOverlay = settings.bool("hide_overlay", true);

	public ClearWaterModule() {
		super("clear_water", ModuleCategory.VISUAL, Icons.DROPLETS, false);
	}
}
