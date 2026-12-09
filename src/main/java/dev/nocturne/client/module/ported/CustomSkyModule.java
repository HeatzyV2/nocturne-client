package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.sky.CustomSkyTheme;
import dev.nocturne.client.sky.CustomWeatherMode;
import dev.nocturne.client.sky.SkyEffectMode;
import dev.nocturne.client.ui.Icons;

/**
 * Animated 360° skies drawn by the live sky shader, sky effects and client-side weather (ported from Nocturne 1.1).
 * Only you see them; the server's weather is untouched.
 */
public final class CustomSkyModule extends Module {
	private final EnumSetting<CustomSkyTheme> theme = settings.choice("theme", CustomSkyTheme.AURORA);
	private final EnumSetting<SkyEffectMode> effects = settings.choice("effects", SkyEffectMode.SHOOTING_STARS);
	private final BoolSetting fluid = settings.bool("fluid", true);
	private final NumberSetting speed = settings.number("speed", 1.0, 0.0, 3.0, 0.1);
	private final EnumSetting<CustomWeatherMode> weather = settings.choice("weather", CustomWeatherMode.SERVER);

	public CustomSkyModule() {
		super("custom_sky", ModuleCategory.VISUAL, Icons.MOON, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setCustomSkyTheme(theme.value());
			c.setSkyEffectMode(effects.value());
			c.setSkyFluidEffects(fluid.value());
			c.setSkyAnimationSpeed(speed.floatValue());
			// Client weather only while the module is on: otherwise the server's weather shows as usual.
			c.setCustomWeatherMode(isEnabled() ? weather.value() : CustomWeatherMode.SERVER);
			c.setCustomSkyEnabled(isEnabled());
		});
	}
}
