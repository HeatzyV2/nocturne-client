package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Dark inventories and containers (see ContainerScreenMixin). */
public final class DarkInventoryModule extends Module {
	public final NumberSetting brightness = settings.number("brightness", 0.35, 0.2, 0.7, 0.05);

	public DarkInventoryModule() {
		super("dark_inventory", ModuleCategory.VISUAL, Icons.MOON, false);
	}
}
