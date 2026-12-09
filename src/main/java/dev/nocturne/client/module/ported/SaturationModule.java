package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Colour saturation of the world (ported from Nocturne 1.1). */
public final class SaturationModule extends Module {
	private final NumberSetting level = settings.number("level", 1.35, 0, 2.5, 0.05);

	public SaturationModule() {
		super("saturation", ModuleCategory.VISUAL, Icons.PALETTE, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setSaturationLevel(level.floatValue());
			c.setSaturationEnabled(isEnabled());
		});
	}
}
