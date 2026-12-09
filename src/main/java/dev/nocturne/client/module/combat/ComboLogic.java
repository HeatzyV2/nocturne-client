package dev.nocturne.client.module.combat;

/** Pure combo state machine (unit tested). */
public final class ComboLogic {
	private final long confirmWindow;
	private long lastAttack = -1;
	private long lastHit = -1;
	private int combo;

	public ComboLogic(long confirmWindowMs) {
		this.confirmWindow = confirmWindowMs;
	}

	public void onAttack(long now) {
		lastAttack = now;
	}

	/** The attacked entity started its hurt animation. Counts only if it follows one of our attacks. */
	public void onTargetHurt(long now) {
		if (lastAttack >= 0 && now - lastAttack <= confirmWindow) {
			combo++;
			lastHit = now;
			lastAttack = -1;
		}
	}

	public void onPlayerHurt() {
		combo = 0;
	}

	public void expire(long now, long timeoutMs) {
		if (combo > 0 && lastHit >= 0 && now - lastHit > timeoutMs) combo = 0;
	}

	public void reset() {
		combo = 0;
		lastAttack = -1;
		lastHit = -1;
	}

	public int combo() {
		return combo;
	}
}
