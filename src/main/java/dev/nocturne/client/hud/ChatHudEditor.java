package dev.nocturne.client.hud;

import dev.nocturne.client.core.Nocturne;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.lwjgl.glfw.GLFW;

/**
 * HUD editing with the chat open: every enabled element is shown (with preview data when it has nothing to
 * display), and can be dragged, resized from its corner or with the wheel. Clicks that miss the HUD go to the
 * chat as usual.
 */
public final class ChatHudEditor {
	private static HudInteraction interaction;

	private ChatHudEditor() {
	}

	public static void register(HudManager hud) {
		interaction = new HudInteraction(hud);
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof ChatScreen)) return;
			ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
				if (!enabled() || click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return true;
				return interaction.press((float) click.x(), (float) click.y()) == null;
			});
			ScreenMouseEvents.allowMouseDrag(screen).register((s, click, dx, dy) ->
					!interaction.drag((float) click.x(), (float) click.y(), !shiftDown(), s.width, s.height));
			ScreenMouseEvents.allowMouseRelease(screen).register((s, click) -> !interaction.release());
			ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, h1, v) ->
					!enabled() || interaction.scroll((float) mx, (float) my, v, s.width, s.height) == null);
			ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> {
				if (!enabled()) return;
				Minecraft mc = Minecraft.getInstance();
				if (mc.options.hideGui) return;
				interaction.drawOverlay(g, mx, my, null, true, s.width, s.height, mc.getWindow().getGuiScale());
			});
			ScreenEvents.remove(screen).register(s -> interaction.release());
		});
	}

	private static boolean enabled() {
		return Nocturne.get().preferences().hudChatEditing.value();
	}

	/** True while HUD elements should be drawn for editing in the chat. */
	public static boolean isEditing(Minecraft mc) {
		return interaction != null && mc.screen instanceof ChatScreen && enabled();
	}

	private static boolean shiftDown() {
		long window = Minecraft.getInstance().getWindow().handle();
		return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS
				|| GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
	}
}
