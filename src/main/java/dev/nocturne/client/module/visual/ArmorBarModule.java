package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Recolours or hides the vanilla armour bar. */
public final class ArmorBarModule extends Module {
	public final ColorSetting color = settings.color("color", 0xFF8FD8FF, false);
	public final NumberSetting opacity = settings.number("opacity", 1.0, 0.2, 1.0, 0.05);
	public final BoolSetting hide = settings.bool("hide", false);

	public ArmorBarModule() {
		super("armor_bar", ModuleCategory.VISUAL, Icons.SHIELD, false);
	}
}
