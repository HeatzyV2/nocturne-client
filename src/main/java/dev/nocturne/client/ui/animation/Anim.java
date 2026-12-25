package dev.nocturne.client.ui.animation;

/**
 * An animated value that follows its target like a critically damped spring.
 *
 * <p>Compared with exponential easing (which starts at full speed and therefore looks abrupt), the spring starts
 * from rest, accelerates, and settles without overshoot. Velocity is kept between updates, so changing the target
 * mid-flight (hovering in and out quickly, toggling twice) continues smoothly instead of restarting.</p>
 *
 * <p>Each instance measures its own elapsed time with {@link System#nanoTime()}, so the motion is identical at any
 * frame rate, in screens and in the HUD alike. The closed-form solution is used, which is exact and stable for any
 * time step. One instance per animated property; updating is a few float operations and never allocates.</p>
 */
public final class Anim {
	/** Longest step simulated at once, so a value that was not drawn for a while does not jump. */
	private static final float MAX_STEP = 0.1f;
	/** Global speed multiplier from the appearance settings; 0 disables animations. */
	private static float speed = 1f;

	private final float omega;
	private float value;
	private float velocity;
	private long lastNanos;

	/**
	 * @param rate responsiveness: the value covers about 60 % of the distance in {@code 1 / rate} seconds and
	 *             settles in about {@code 3 / rate} seconds.
	 */
	public Anim(float initial, float rate) {
		this.value = initial;
		this.omega = rate * 2.2f;
	}

	public Anim(float initial) {
		this(initial, 14f);
	}

	public static void setSpeed(float s) {
		speed = Math.max(0f, s);
	}

	public static float speed() {
		return speed;
	}

	/** Kept for callers that mark frames; timing is per instance. */
	public static void beginFrame() {
	}

	public float update(float target) {
		// The pointer has no position while the window is minimised; NaN would stick for ever.
		if (!Float.isFinite(target)) return value;
		long now = System.nanoTime();
		float dt = lastNanos == 0 ? 0f : Math.min(MAX_STEP, (now - lastNanos) / 1_000_000_000f);
		lastNanos = now;
		if (speed <= 0f) {
			value = target;
			velocity = 0f;
			return value;
		}
		float w = omega * speed;
		float x = value - target;
		float decay = (float) Math.exp(-w * dt);
		float temp = (velocity + w * x) * dt;
		velocity = (velocity - w * temp) * decay;
		x = (x + temp) * decay;
		if (Math.abs(x) < 0.0005f && Math.abs(velocity) < 0.01f) {
			x = 0f;
			velocity = 0f;
		}
		value = target + x;
		return value;
	}

	public float update(boolean on) {
		return update(on ? 1f : 0f);
	}

	public float get() {
		return value;
	}

	/** Jumps to {@code v} and stops. */
	public void snap(float v) {
		value = v;
		velocity = 0f;
	}

	/** Whether the value has reached {@code target} and stopped. */
	public boolean settled(float target) {
		return value == target && velocity == 0f;
	}

	public static float easeOutCubic(float t) {
		float f = 1 - t;
		return 1 - f * f * f;
	}
}
