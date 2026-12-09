package dev.nocturne.client.core.event;

/**
 * A raw keyboard event (GLFW key code). Observed only: Nocturne never cancels Minecraft's own handling.
 *
 * @param action GLFW_PRESS (1), GLFW_RELEASE (0) or GLFW_REPEAT (2)
 */
public record KeyInputEvent(int key, int scancode, int action, int modifiers, Object screenAtPress) {
	/** Whether a screen was open when the key arrived (before Minecraft handled it). */
	public boolean screenOpen() {
		return screenAtPress != null;
	}

	public boolean isPress() {
		return action == 1;
	}
}
