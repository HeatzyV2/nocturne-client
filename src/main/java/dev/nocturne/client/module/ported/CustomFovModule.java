package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Field of view beyond the vanilla slider (ported from Nocturne 1.1). */
public final class CustomFovModule extends Module {
	private final BoolSetting world = settings.bool("world", true);
	private final NumberSetting fov = settings.number("fov", 115, 30, 170, 1);
	private final BoolSetting noDynamic = settings.bool("no_dynamic", false);
	private final NumberSetting handFov = settings.number("hand_fov", 90, 40, 130, 1);

	public CustomFovModule() {
		super("custom_fov", ModuleCategory.VISUAL, Icons.EYE, false);
		fov.visibleWhen(world::value);
		noDynamic.visibleWhen(world::value);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setCustomFovValue(fov.floatValue());
			c.setCustomFovDisableDynamic(noDynamic.value());
			c.setCustomFovEnabled(world.value() && isEnabled());
			c.setCustomHandFov(isEnabled() ? handFov.intValue() : 0);
		});
	}
}
