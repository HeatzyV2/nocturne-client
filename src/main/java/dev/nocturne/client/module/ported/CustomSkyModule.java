package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.sky.CustomSkyTheme;
import dev.nocturne.client.sky.SkyEffectMode;
import dev.nocturne.client.ui.Icons;

/**
 * Animated 360° skies drawn by the live sky shader and sky effects (ported from Nocturne 1.1). Only you see them.
 * Weather lives in {@link CustomWeatherModule}.
 */
public final class CustomSkyModule extends Module {
	private final EnumSetting<CustomSkyTheme> theme = settings.choice("theme", CustomSkyTheme.AURORA);
	private final EnumSetting<SkyEffectMode> effects = settings.choice("effects", SkyEffectMode.SHOOTING_STARS);
	private final BoolSetting fluid = settings.bool("fluid", true);
	private final NumberSetting speed = settings.number("speed", 1.0, 0.0, 3.0, 0.1);

	public CustomSkyModule() {
		super("custom_sky", ModuleCategory.VISUAL, Icons.MOON, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setCustomSkyTheme(theme.value());
			c.setSkyEffectMode(effects.value());
			c.setSkyFluidEffects(fluid.value());
			c.setSkyAnimationSpeed(speed.floatValue());
			c.setCustomSkyEnabled(isEnabled());
		});
	}
}
