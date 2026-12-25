package dev.nocturne.client.ui.screen;

import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;

import java.util.function.BooleanSupplier;

/** The buttons of the night-sky screens: dark glass, or filled with moonlight while {@code strong}. */
final class GlowPill extends Widget {
	String label = "";
	private final char icon;
	private final BooleanSupplier strong;
	private final Runnable action;
	private final Anim focus = new Anim(0, 10);

	GlowPill(char icon, BooleanSupplier strong, Runnable action) {
		this.icon = icon;
		this.strong = strong;
		this.action = action;
	}

	GlowPill label(String text) {
		label = text;
		return this;
	}

	float width() {
		return Text.width(label, FontRole.SEMIBOLD) + 44;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float f = Math.max(focus.update(strong.getAsBoolean()), hoverAmount(mx, my));
		float pulse = 0.5f + 0.5f * (float) Math.sin(System.nanoTime() / 1e9 * 2.2);
		int light = Colors.mix(NightScene.light(true), 0xFFFFFFFF, 0.55f);
		Render2D.glow(g, x + w / 2, y + h / 2, w * 0.85f, h * 1.7f, Colors.withAlpha(light, (0.16f + 0.08f * pulse) * f));
		Render2D.roundRect(g, x, y, w, h, h / 2, Colors.mix(Colors.withAlpha(0xFF0A0A18, 0.55f), light, f));
		Render2D.roundOutline(g, x, y, w, h, h / 2, Colors.withAlpha(0xFFFFFFFF, 0.28f));
		int ink = Colors.mix(0xFFFFFFFF, 0xFF100F22, f);
		Text.drawMiddle(g, label, FontRole.SEMIBOLD, x + 15, y, h, ink);
		Text.icon(g, icon, FontRole.ICONS_SMALL, x + w - 16 + 1.5f * hover.get(), y + h / 2, ink);
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0 || !contains(mx, my)) return false;
		action.run();
		return true;
	}
}
