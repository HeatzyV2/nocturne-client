package dev.nocturne.client.ui.theme;

/** Built-in colour themes: a base (darkest surface) and two accents. */
public enum ThemePreset {
	NOCTURNE(0xFF0A0C17, 0xFF8587FF, 0xFF65C8F8),
	AURORA(0xFF08131A, 0xFF4FE0B8, 0xFF8A7CFF),
	GLACIER(0xFF09111C, 0xFF64B9FF, 0xFFA8E4FF),
	EMBER(0xFF140C0D, 0xFFFF8A5B, 0xFFFF5D8F),
	SAKURA(0xFF130D16, 0xFFFF8CC6, 0xFFB79BFF),
	CRIMSON(0xFF120A0D, 0xFFFF5470, 0xFFFF9A62),
	GRAPHITE(0xFF0D0E11, 0xFFE8EAF0, 0xFF8E97AB),
	// Expanded palette (SwiftClient-inspired modern tones).
	AZURE(0xFF08101E, 0xFF2563EB, 0xFF60A5FA),
	FOREST(0xFF0A1410, 0xFF4ADE80, 0xFFA7F3D0),
	MIDNIGHT_GOLD(0xFF110E08, 0xFFF4C430, 0xFFFFB86B),
	ROYAL(0xFF0D0B1A, 0xFF9B5DE5, 0xFFF15BB5),
	ARCTIC(0xFF0A1420, 0xFF7DD3FC, 0xFFBAE6FD),
	OBSIDIAN(0xFF070708, 0xFF9CA3AF, 0xFF4B5563),
	CUSTOM(0xFF0B0D16, 0xFF8587FF, 0xFF65C8F8);

	public final int base;
	public final int accent;
	public final int secondary;

	ThemePreset(int base, int accent, int secondary) {
		this.base = base;
		this.accent = accent;
		this.secondary = secondary;
	}

	public String translationKey() {
		return "nocturne.theme." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
