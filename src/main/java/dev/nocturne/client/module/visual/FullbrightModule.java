package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/**
 * Brightens dark areas through the lightmap's night-vision term (see LightTextureMixin). Nothing is written to
 * the game options, so there is nothing to restore and the user's gamma setting is never touched.
 */
public final class FullbrightModule extends Module {
	private final NumberSetting strength = settings.number("strength", 1.0, 0.1, 1.0, 0.05);

	public FullbrightModule() {
		super("fullbright", ModuleCategory.VISUAL, Icons.SUN, false);
	}

	/** Night-vision factor to apply, 0 when disabled (the vanilla value is then kept). */
	public float strength() {
		return isEnabled() ? strength.floatValue() : 0f;
	}
}
