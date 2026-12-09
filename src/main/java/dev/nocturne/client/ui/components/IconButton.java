package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Square icon-only button with a tooltip. Can show an "on" state (e.g. favourite star). */
public class IconButton extends Widget {
	private final char icon;
	private final Supplier<String> tooltip;
	private final Runnable action;
	private BooleanSupplier active = () -> false;
	private int activeColor = 0;

	public IconButton(char icon, Supplier<String> tooltip, Runnable action) {
		this.icon = icon;
		this.tooltip = tooltip;
		this.action = action;
	}

	public IconButton activeWhen(BooleanSupplier active, int color) {
		this.active = active;
		this.activeColor = color;
		return this;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		Render2D.roundRect(g, x, y, w, h, Math.min(w, h) * 0.3f, Colors.withAlpha(Theme.SURFACE_ELEVATED, hv));
		boolean on = active.getAsBoolean();
		int color = on ? (activeColor != 0 ? activeColor : Theme.accent()) : Colors.mix(Theme.TEXT_MUTED, Theme.TEXT_PRIMARY, hv);
		if (!enabled) color = Colors.fade(color, 0.4f);
		Text.icon(g, icon, h >= 20 ? FontRole.ICONS : FontRole.ICONS_SMALL, x + w / 2f, y + h / 2f, color);
		if (hv > 0.5f && tooltip != null && UiHost.get() != null) UiHost.get().tooltip(tooltip.get());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		UiSounds.click();
		action.run();
		return true;
	}
}
