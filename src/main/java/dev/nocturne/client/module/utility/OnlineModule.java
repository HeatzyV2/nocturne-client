package dev.nocturne.client.module.utility;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.online.NocturneOnline;
import dev.nocturne.client.ui.Icons;

/**
 * Nocturne Online: presence, capes, the Nocturne badge and emote sync through the Nocturne online service.
 * Only active when the launcher gave the game a backend address (-Dnocturne.api); nothing is sent otherwise.
 */
public final class OnlineModule extends Module {
	private final BoolSetting capes = settings.bool("capes", true);
	private final BoolSetting badges = settings.bool("badges", true);
	private final BoolSetting emoteSync = settings.bool("emote_sync", true);

	public OnlineModule() {
		super("online", ModuleCategory.UTILITY, Icons.WIFI, true);
	}

	@Override
	protected void onEnable() {
		NocturneOnline.start();
	}

	@Override
	protected void onDisable() {
		NocturneOnline.reset();
	}

	public boolean capes() {
		return capes.value();
	}

	public boolean badges() {
		return badges.value();
	}

	public boolean emoteSync() {
		return isEnabled() && emoteSync.value();
	}
}
