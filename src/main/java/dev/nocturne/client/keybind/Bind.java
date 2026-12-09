package dev.nocturne.client.keybind;

/**
 * A physical input independent of Minecraft classes: a keyboard key (GLFW key code) or a mouse button.
 * Serialised as {@code key:<code>}, {@code mouse:<button>} or {@code none}.
 */
public record Bind(Device device, int code) {
	public static final Bind NONE = new Bind(Device.NONE, -1);

	public enum Device { NONE, KEYBOARD, MOUSE }

	public static Bind key(int glfwKey) {
		return glfwKey < 0 ? NONE : new Bind(Device.KEYBOARD, glfwKey);
	}

	public static Bind mouse(int button) {
		return button < 0 ? NONE : new Bind(Device.MOUSE, button);
	}

	public boolean isBound() {
		return device != Device.NONE;
	}

	public String serialize() {
		return switch (device) {
			case NONE -> "none";
			case KEYBOARD -> "key:" + code;
			case MOUSE -> "mouse:" + code;
		};
	}

	/** Lenient parse; anything invalid becomes {@link #NONE}. */
	public static Bind parse(String text) {
		if (text == null) return NONE;
		int colon = text.indexOf(':');
		if (colon < 0) return NONE;
		try {
			int code = Integer.parseInt(text.substring(colon + 1).trim());
			return switch (text.substring(0, colon).trim()) {
				case "key" -> code >= 32 && code <= 348 ? key(code) : NONE;
				case "mouse" -> code >= 0 && code <= 7 ? mouse(code) : NONE;
				default -> NONE;
			};
		} catch (NumberFormatException e) {
			return NONE;
		}
	}
}
