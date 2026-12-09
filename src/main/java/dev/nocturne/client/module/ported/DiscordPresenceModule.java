package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Discord Rich Presence (ported from Nocturne 1.1). */
public final class DiscordPresenceModule extends Module {
	private final BoolSetting status = settings.bool("show_status", true);
	private final BoolSetting elapsed = settings.bool("show_elapsed", true);

	public DiscordPresenceModule() {
		super("discord_presence", ModuleCategory.UTILITY, Icons.ACTIVITY, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setDiscordShowStatus(status.value());
			c.setDiscordShowElapsedTime(elapsed.value());
			c.setDiscordPresenceEnabled(isEnabled());
		});
	}
}
