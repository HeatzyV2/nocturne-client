package dev.nocturne.client.hud;

/** Conditional visibility of a HUD element. */
public enum HudVisibility {
	/** Always shown (except with F1, like every HUD). */
	ALWAYS,
	/** Hidden while a screen (inventory, chat...) is open. */
	NO_SCREEN,
	/** Hidden while the F3 debug overlay is shown. */
	NO_DEBUG,
	/** Shown only in multiplayer. */
	MULTIPLAYER
}
