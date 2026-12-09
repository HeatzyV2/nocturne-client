package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Speed of the arm swing animation (ported from Nocturne 1.1). */
public final class SwingSpeedModule extends Module {
	private final NumberSetting multiplier = settings.number("multiplier", 1, 0.08, 2.5, 0.02);

	public SwingSpeedModule() {
		super("swing_speed", ModuleCategory.VISUAL, Icons.ZAP, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setSwingSpeedMultiplier(multiplier.floatValue());
			c.setSwingSpeedEnabled(isEnabled());
		});
	}
}
