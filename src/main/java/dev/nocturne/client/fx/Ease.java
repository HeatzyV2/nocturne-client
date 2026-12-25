package dev.nocturne.client.fx;

/** Easing curves shared by the effects. */
public final class Ease {
	private Ease() {
	}

	public static float clamp01(float v) {
		return Math.max(0, Math.min(1, v));
	}

	/** Smoothstep. */
	public static float ease(float v) {
		v = clamp01(v);
		return v * v * (3 - 2 * v);
	}

	public static float backOut(float v) {
		float t = clamp01(v) - 1;
		return 1 + 2.70158f * t * t * t + 1.70158f * t * t;
	}

	public static float elastic(float v) {
		v = clamp01(v);
		return v == 0 || v == 1 ? v : (float) (Math.pow(2, -10 * v) * Math.sin((v * 10 - 0.75) * 2.0943951023931953) + 1);
	}
}
