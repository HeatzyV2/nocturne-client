package dev.nocturne.client.module.utility;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * Latency reported by the server in the player list. Hidden in singleplayer and when the server does not send
 * it; the value is the server's, never estimated.
 */
public final class PingModule extends TextHudModule {
	private boolean available;

	public PingModule() {
		super("ping", ModuleCategory.UTILITY, Icons.WIFI, false, HudAnchor.TOP_RIGHT, -4, 32);
		labelMode.set(LabelMode.VALUE_FIRST);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		available = false;
		if (mc.player == null || mc.getConnection() == null || mc.hasSingleplayerServer()) return "";
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		if (info == null) return "";
		available = true;
		return info.getLatency() + " ms";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return available;
	}

	@Override
	public void preview() {
		super.preview();
		available = true;
	}

	@Override
	protected String label() {
		return "";
	}

	@Override
	protected String previewValue() {
		return "24 ms";
	}
}
