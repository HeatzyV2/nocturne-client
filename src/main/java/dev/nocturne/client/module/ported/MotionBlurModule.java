package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Motion blur post effect (ported from Nocturne 1.1). */
public final class MotionBlurModule extends Module {
	private final NumberSetting strength = settings.number("strength", 0.85, 0.05, 2.0, 0.05);

	public MotionBlurModule() {
		super("motion_blur", ModuleCategory.VISUAL, Icons.DROPLETS, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setMotionBlurStrength(strength.floatValue());
			c.setMotionBlurEnabled(isEnabled());
		});
	}
}
