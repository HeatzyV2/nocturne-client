package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Draws the held shield lower in first person (see HeldItemVisualsMixin). */
public final class LowShieldModule extends Module {
	public final NumberSetting lower = settings.number("lower", 0.2, 0.05, 0.5, 0.05);

	public LowShieldModule() {
		super("low_shield", ModuleCategory.VISUAL, Icons.SHIELD, false);
	}
}
