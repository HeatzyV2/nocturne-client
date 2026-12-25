package dev.nocturne.client.ui.typography;

/**
 * The typographic scale. Sizes are in interface units (one unit = two physical pixels at 100 % scale). Keep in sync with
 * {@code tools/fonts.py}.
 * {@code ascent} is the distance from the top of the line box to the baseline, used to centre text precisely.
 */
public enum FontRole {
	SMALL("small", true, 7f),
	BODY("body", true, 8f),
	MEDIUM("medium", true, 8f),
	SEMIBOLD("semibold", true, 8f),
	TITLE("title", true, 14f),
	DISPLAY("display", true, 24f),
	HERO("hero", true, 42f),
	HUD("hud", true, 9f),
	MONO("mono", false, 8f),
	MONO_HUD("mono_hud", false, 9f),
	MONO_SMALL("mono_small", false, 7f),
	ICONS_SMALL("icons_small", false, 8f),
	ICONS("icons", false, 10f),
	ICONS_LARGE("icons_large", false, 15f),
	ICONS_HERO("icons_hero", false, 30f);

	final String file;
	/** True when the role follows the user's font family preference. */
	final boolean family;
	public final float size;

	FontRole(String file, boolean family, float size) {
		this.file = file;
		this.family = family;
		this.size = size;
	}

	public boolean isIcon() {
		return this == ICONS || this == ICONS_SMALL || this == ICONS_LARGE || this == ICONS_HERO;
	}
}
