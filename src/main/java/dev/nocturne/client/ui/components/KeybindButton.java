package dev.nocturne.client.ui.components;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.keybind.KeybindManager;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Click, then press a key or a mouse button (3-8) to bind. Escape cancels, Backspace/Delete removes the bind.
 * Shows a warning tint when the bind conflicts with another control.
 */
public class KeybindButton extends Widget {
	private static KeybindButton listening;
	private final KeySetting setting;
	private boolean conflict;

	public KeybindButton(KeySetting setting) {
		this.setting = setting;
	}

	public void setConflict(boolean conflict) {
		this.conflict = conflict;
	}

	public static boolean isListening() {
		return listening != null;
	}

	public static void cancelListening() {
		listening = null;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		boolean waiting = listening == this;
		int border = waiting ? Theme.accent() : conflict ? Colors.withAlpha(Theme.WARNING, 0.7f) : Colors.mix(Theme.BORDER, 0xFF3A3C58, hv);
		Render2D.roundRectBordered(g, x, y, w, h, 6, waiting ? Colors.mix(Theme.OBSIDIAN, Theme.accent(), 0.08f) : Theme.OBSIDIAN, border, waiting ? 1f : 0.5f);
		String text;
		int color;
		if (waiting) {
			text = Lang.t("nocturne.keybind.listening");
			color = Theme.accent();
		} else if (setting.bind().isBound()) {
			text = KeybindManager.displayName(setting.bind());
			color = conflict ? Theme.WARNING : Theme.TEXT_PRIMARY;
		} else {
			text = Lang.t("nocturne.keybind.none");
			color = Theme.TEXT_MUTED;
		}
		text = Text.ellipsize(text, FontRole.MEDIUM, w - 12);
		Text.drawMiddle(g, text, FontRole.MEDIUM, x + (w - Text.width(text, FontRole.MEDIUM)) / 2f, y, h, color);
		if (focused && !waiting) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (listening == this) {
			// Mouse buttons 3+ can be bound; left/right click are reserved for the game.
			if (button >= 2) {
				setting.set(Bind.mouse(button));
				listening = null;
				return true;
			}
			if (!contains(mx, my)) {
				listening = null;
				return false;
			}
			return true;
		}
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		activate();
		return true;
	}

	@Override
	public void activate() {
		UiSounds.click();
		listening = this;
		UiHost host = UiHost.get();
		if (host != null) host.focus(this);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (listening == this) {
			int key = event.key();
			if (key == GLFW.GLFW_KEY_ESCAPE) listening = null;
			else if (key == GLFW.GLFW_KEY_BACKSPACE || key == GLFW.GLFW_KEY_DELETE) {
				setting.clear();
				listening = null;
			} else {
				setting.set(Bind.key(key));
				listening = null;
			}
			return true;
		}
		if (focused && (event.isConfirmation() || event.key() == 32)) {
			activate();
			return true;
		}
		return false;
	}
}
