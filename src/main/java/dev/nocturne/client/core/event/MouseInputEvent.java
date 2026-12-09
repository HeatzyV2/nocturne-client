package dev.nocturne.client.core.event;

/** A raw mouse button event. Observed only, never cancelled. */
public record MouseInputEvent(int button, int action, boolean screenOpen) {
	public boolean isPress() {
		return action == 1;
	}
}
