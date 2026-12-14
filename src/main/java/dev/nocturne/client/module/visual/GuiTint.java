package dev.nocturne.client.module.visual;

/** Colour multiplied into GUI textures while a container background or the armour bar is drawn. Render thread only. */
public final class GuiTint {
	public static final int NONE = 0xFFFFFFFF;
	private static int current = NONE;

	private static boolean labels;

	public static void labels(boolean light) {
		labels = light;
	}

	/** Vanilla's dark grey container titles, made light while they sit on a darkened background. */
	public static int label(int argb) {
		return labels && argb == 0xFF404040 ? 0xFFD6D4E0 : argb;
	}

	private GuiTint() {
	}

	public static void set(int argb) {
		current = argb;
	}

	public static int apply(int argb) {
		return current == NONE ? argb : multiply(argb, current);
	}

	public static int multiply(int a, int b) {
		int out = 0;
		for (int shift = 0; shift < 32; shift += 8) out |= ((a >>> shift & 0xFF) * (b >>> shift & 0xFF) / 255) << shift;
		return out;
	}

	public static int argb(double alpha, double brightness) {
		int c = (int) (brightness * 255);
		return (int) (alpha * 255) << 24 | c << 16 | c << 8 | c;
	}
}
