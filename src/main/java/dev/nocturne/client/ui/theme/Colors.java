package dev.nocturne.client.ui.theme;

/** ARGB colour arithmetic. Pure functions, no allocation. */
public final class Colors {
	private Colors() {
	}

	public static int a(int c) {
		return c >>> 24;
	}

	public static int r(int c) {
		return (c >> 16) & 0xFF;
	}

	public static int g(int c) {
		return (c >> 8) & 0xFF;
	}

	public static int b(int c) {
		return c & 0xFF;
	}

	public static int argb(int a, int r, int g, int b) {
		return (clamp(a) << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
	}

	private static int clamp(int v) {
		return v < 0 ? 0 : Math.min(255, v);
	}

	/** Multiplies the colour's alpha by {@code factor}. */
	public static int fade(int c, float factor) {
		int alpha = Math.round(a(c) * Math.max(0, Math.min(1, factor)));
		return (alpha << 24) | (c & 0xFFFFFF);
	}

	/** Replaces the alpha channel. */
	public static int withAlpha(int c, float alpha) {
		return (Math.round(Math.max(0, Math.min(1, alpha)) * 255) << 24) | (c & 0xFFFFFF);
	}

	public static int mix(int from, int to, float t) {
		t = Math.max(0, Math.min(1, t));
		return argb(
				Math.round(a(from) + (a(to) - a(from)) * t),
				Math.round(r(from) + (r(to) - r(from)) * t),
				Math.round(g(from) + (g(to) - g(from)) * t),
				Math.round(b(from) + (b(to) - b(from)) * t));
	}

	/** WCAG relative luminance in [0, 1]. */
	public static double luminance(int c) {
		return 0.2126 * channel(r(c)) + 0.7152 * channel(g(c)) + 0.0722 * channel(b(c));
	}

	private static double channel(int v) {
		double s = v / 255.0;
		return s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
	}

	public static double contrast(int a, int b) {
		double l1 = luminance(a);
		double l2 = luminance(b);
		return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
	}

	/**
	 * Lightens a colour until it reaches the requested contrast ratio against {@code background}. This is what keeps
	 * a user-chosen accent readable on the dark surfaces.
	 */
	public static int ensureContrast(int color, int background, double ratio) {
		int c = color | 0xFF000000;
		for (int i = 0; i < 20 && contrast(c, background) < ratio; i++) c = mix(c, 0xFFFFFFFF, 0.12f);
		return c;
	}

	public static float[] toHsv(int c) {
		float rf = r(c) / 255f, gf = g(c) / 255f, bf = b(c) / 255f;
		float max = Math.max(rf, Math.max(gf, bf)), min = Math.min(rf, Math.min(gf, bf));
		float d = max - min, h;
		if (d == 0) h = 0;
		else if (max == rf) h = ((gf - bf) / d) % 6;
		else if (max == gf) h = (bf - rf) / d + 2;
		else h = (rf - gf) / d + 4;
		h /= 6;
		if (h < 0) h += 1;
		return new float[]{h, max == 0 ? 0 : d / max, max};
	}

	public static int fromHsv(float h, float s, float v, int alpha) {
		int rgb = java.awt.Color.HSBtoRGB(h, s, v);
		return (alpha << 24) | (rgb & 0xFFFFFF);
	}
}
