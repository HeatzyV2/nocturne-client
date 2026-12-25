package dev.nocturne.client.ui.navigation;

import dev.nocturne.client.ui.Icons;

import java.util.Locale;

/** ClickGUI destinations, in sidebar order. Items after {@link #CHAT} form the secondary group. */
public enum Nav {
	OVERVIEW(Icons.HOUSE),
	COSMOS(Icons.STAR),
	COMBAT(Icons.SWORDS),
	VISUAL(Icons.EYE),
	UTILITY(Icons.LAYERS),
	CRYSTAL_PVP(Icons.SPARKLES),
	ANCHOR_PVP(Icons.TARGET),
	HUD(Icons.MONITOR),
	RESOURCE_PACKS(Icons.IMAGE),
	SKINS(Icons.USERS),
	CHAT(Icons.MESSAGE_CIRCLE),
	APPEARANCE(Icons.PALETTE),
	KEYBINDS(Icons.KEYBOARD),
	PROFILES(Icons.FOLDER),
	SETTINGS(Icons.SETTINGS);

	public final char icon;

	Nav(char icon) {
		this.icon = icon;
	}

	public String translationKey() {
		return "nocturne.nav." + name().toLowerCase(Locale.ROOT);
	}

	public boolean secondaryGroup() {
		return ordinal() > CHAT.ordinal();
	}
}
