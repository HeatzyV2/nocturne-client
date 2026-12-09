package dev.nocturne.client.ui.theme;

/**
 * Nocturne's colours. The surfaces follow the selected {@link ThemePreset} (they are plain static fields, updated by
 * {@link #apply}); the brand colours stay constant.
 *
 * <p>Accent colours are always passed through {@link Colors#ensureContrast} against the surface colour so that a
 * custom accent can never make labels unreadable.</p>
 */
public final class Theme {
	// Brand colours (constant)
	public static final int PRIMARY = 0xFF8587FF;
	public static final int SECONDARY = 0xFF65C8F8;
	public static final int LAVENDER = 0xFFA99AFF;

	// Surfaces, darkest to lightest (follow the theme)
	public static int OBSIDIAN = 0xFF09090F;
	public static int MIDNIGHT = 0xFF10111B;
	public static int SURFACE = 0xFF171827;
	public static int SURFACE_HOVER = 0xFF1C1D2F;
	public static int SURFACE_ELEVATED = 0xFF202237;
	public static int BORDER = 0xFF292B40;

	// Text (follows the theme's tint)
	public static int TEXT_PRIMARY = 0xFFF0EFF7;
	public static int TEXT_SECONDARY = 0xFF9293A8;
	public static int TEXT_MUTED = 0xFF63647A;

	// Status colours (constant)
	public static final int DANGER = 0xFFF27A8A;
	public static final int WARNING = 0xFFF2C46D;
	public static final int SUCCESS = 0xFF6FD8B0;

	private static ThemePreset preset = ThemePreset.NOCTURNE;
	private static int accent = PRIMARY;
	private static int accent2 = SECONDARY;
	private static int accentSoft = Colors.withAlpha(PRIMARY, 0.16f);

	private Theme() {
	}

	/**
	 * Applies a theme. For {@link ThemePreset#CUSTOM} the two given colours are used; other presets bring their own.
	 * Surfaces are derived from the preset's base colour, lightly tinted by its accent.
	 */
	public static void apply(ThemePreset p, int customAccent, int customSecondary) {
		preset = p;
		int a = p == ThemePreset.CUSTOM ? customAccent : p.accent;
		int b = p == ThemePreset.CUSTOM ? customSecondary : p.secondary;
		int base = p.base;
		OBSIDIAN = base;
		MIDNIGHT = lift(base, a, 0.025f, 0.03f);
		SURFACE = lift(base, a, 0.06f, 0.075f);
		SURFACE_HOVER = lift(base, a, 0.07f, 0.10f);
		SURFACE_ELEVATED = lift(base, a, 0.08f, 0.13f);
		BORDER = lift(base, a, 0.10f, 0.19f);
		TEXT_PRIMARY = Colors.mix(0xFFF4F5FA, a, 0.04f);
		TEXT_SECONDARY = Colors.mix(0xFF9CA0B4, a, 0.08f);
		TEXT_MUTED = Colors.mix(0xFF666A80, a, 0.08f);
		accent = Colors.ensureContrast(a, SURFACE, 4.0);
		accent2 = Colors.ensureContrast(b, SURFACE, 3.0);
		accentSoft = Colors.withAlpha(accent, 0.16f);
	}

	/** Base colour tinted towards the accent, then lightened towards white. */
	private static int lift(int base, int accent, float tint, float light) {
		return Colors.mix(Colors.mix(base, accent, tint), 0xFFFFFFFF, light);
	}

	/** Kept for callers that only change the accent (the theme stays the same). */
	public static void setAccent(int argb) {
		apply(ThemePreset.CUSTOM == preset ? ThemePreset.CUSTOM : preset, argb, accent2);
	}

	public static ThemePreset preset() {
		return preset;
	}

	/** Accent colour, guaranteed readable on surfaces. */
	public static int accent() {
		return accent;
	}

	/** The theme's second colour, used for gradients and ambient light. */
	public static int accent2() {
		return accent2;
	}

	/** Translucent accent for selected backgrounds. */
	public static int accentSoft() {
		return accentSoft;
	}

	/** Secondary accent for data highlights. */
	public static int secondary() {
		return accent2;
	}

	/** Translucent white used for glass highlights: hover and selection fills, hairlines. */
	public static int glass(float alpha) {
		return Colors.withAlpha(0xFFFFFFFF, alpha);
	}
}
