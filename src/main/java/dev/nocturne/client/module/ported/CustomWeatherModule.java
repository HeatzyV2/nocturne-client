package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.sky.CustomWeatherMode;
import dev.nocturne.client.ui.Icons;

/** Client-side weather, without needing a custom sky. Only you see it; the server's weather is untouched. */
public final class CustomWeatherModule extends Module {
	private final EnumSetting<CustomWeatherMode> weather = settings.choice("weather", CustomWeatherMode.CLEAR);

	public CustomWeatherModule() {
		super("custom_weather", ModuleCategory.VISUAL, Icons.DROPLETS, false);
		PortedSync.bind(this, () -> NocturneClientConfig.getInstance()
				.setCustomWeatherMode(isEnabled() ? weather.value() : CustomWeatherMode.SERVER));
	}
}
