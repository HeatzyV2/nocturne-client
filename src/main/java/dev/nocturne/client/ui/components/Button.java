package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

import java.util.function.Supplier;

/** Text button with optional leading icon. Primary uses the accent; secondary is a quiet surface; ghost is text only. */
public class Button extends Widget {
	public enum Style { PRIMARY, SECONDARY, GHOST, DANGER }

	private final Supplier<String> label;
	private final char icon;
	private Style style;
	private final Runnable action;

	public Button(Supplier<String> label, char icon, Style style, Runnable action) {
		this.label = label;
		this.icon = icon;
		this.style = style;
		this.action = action;
	}

	public void setStyle(Style style) {
		this.style = style;
	}

	public float preferredWidth() {
		return Text.width(label.get(), FontRole.MEDIUM) + (icon != 0 ? 14 : 0) + 22;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		int bg, fg;
		switch (style) {
			case PRIMARY -> {
				bg = Colors.mix(Theme.accent(), Colors.mix(Theme.accent(), 0xFFFFFFFF, 0.25f), hv);
				fg = 0xFF0B0B14;
			}
			case DANGER -> {
				bg = Colors.mix(Colors.withAlpha(Theme.DANGER, 0.14f), Colors.withAlpha(Theme.DANGER, 0.24f), hv);
				fg = Theme.DANGER;
			}
			case GHOST -> {
				bg = Colors.withAlpha(Theme.SURFACE_ELEVATED, 0.9f * hv);
				fg = Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv);
			}
			default -> {
				bg = Colors.mix(Theme.SURFACE_ELEVATED, 0xFF2A2C45, hv);
				fg = Theme.TEXT_PRIMARY;
			}
		}
		if (!enabled) {
			bg = Colors.fade(bg, 0.45f);
			fg = Colors.fade(fg, 0.45f);
		}
		float press = pressed ? 0.5f : 0f;
		Render2D.roundRect(g, x + press, y + press, w - press * 2, h - press * 2, 6, bg);
		String text = label.get();
		float tw = Text.width(text, FontRole.MEDIUM) + (icon != 0 ? 14 : 0);
		float cx = x + (w - tw) / 2f;
		if (icon != 0) {
			Text.icon(g, icon, FontRole.ICONS_SMALL, cx + 4, y + h / 2f, fg);
			cx += 14;
		}
		Text.drawMiddle(g, text, FontRole.MEDIUM, cx, y, h, fg);
		if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		pressed = true;
		return true;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		boolean wasPressed = pressed;
		pressed = false;
		if (wasPressed && contains(mx, my)) {
			UiSounds.click();
			action.run();
			return true;
		}
		return false;
	}

	@Override
	public void activate() {
		if (enabled) action.run();
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (focused && (event.isConfirmation() || event.key() == 32)) {
			activate();
			return true;
		}
		return false;
	}
}
