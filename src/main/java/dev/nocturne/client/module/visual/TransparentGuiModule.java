package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** See through inventories and containers (see ContainerScreenMixin). */
public final class TransparentGuiModule extends Module {
	public final NumberSetting opacity = settings.number("opacity", 0.7, 0.3, 0.95, 0.05);

	public TransparentGuiModule() {
		super("transparent_gui", ModuleCategory.VISUAL, Icons.LAYERS, false);
	}
}
