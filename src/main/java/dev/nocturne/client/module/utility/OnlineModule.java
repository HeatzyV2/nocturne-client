package dev.nocturne.client.module.utility;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.online.NocturneOnline;
import dev.nocturne.client.ui.Icons;

/**
 * Nocturne Online: chat, presence, capes, the Nocturne badge and emote sync through the Nocturne online service
 * (https://api.nocturneclient.fr unless -Dnocturne.api says otherwise; "off" sends nothing).
 */
public final class OnlineModule extends Module {
	private final BoolSetting capes = settings.bool("capes", true);
	private final BoolSetting cosmetics = settings.bool("cosmetics", true);
	private final BoolSetting badges = settings.bool("badges", true);
	private final BoolSetting emoteSync = settings.bool("emote_sync", true);
	private final BoolSetting chat = settings.bool("chat", true);
	private final BoolSetting chatPopups = settings.bool("chat_popups", true);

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

	/** Share your cosmetics and see those of other Nocturne players. */
	public boolean cosmetics() {
		return isEnabled() && cosmetics.value();
	}

	public boolean badges() {
		return badges.value();
	}

	public boolean emoteSync() {
		return isEnabled() && emoteSync.value();
	}

	public boolean chat() {
		return isEnabled() && chat.value();
	}

	public boolean chatPopups() {
		return chat() && chatPopups.value();
	}

	/** Turns the Chat setting on (from the chat page). */
	public void enableChat() {
		chat.set(true);
	}
}
