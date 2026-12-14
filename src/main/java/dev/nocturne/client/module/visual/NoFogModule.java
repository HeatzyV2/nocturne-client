package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Thins or removes the air fog (see FogRendererMixin). Lava, powder snow, blindness and darkness stay. */
public final class NoFogModule extends Module {
	public final NumberSetting amount = settings.number("amount", 0.0, 0.0, 0.9, 0.1);

	public NoFogModule() {
		super("no_fog", ModuleCategory.VISUAL, Icons.EYE, false);
	}
}
