package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Segmented control for 2-3 options, with an animated selection pill. */
public class Segmented<T> extends Widget {
	private final List<T> options;
	private final Supplier<T> current;
	private final Consumer<T> setter;
	private final Function<T, String> label;
	private final Anim position = new Anim(-1, 20);

	public Segmented(List<T> options, Supplier<T> current, Consumer<T> setter, Function<T, String> label) {
		this.options = options;
		this.current = current;
		this.setter = setter;
		this.label = label;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		hoverAmount(mx, my);
		Render2D.roundRect(g, x, y, w, h, 6, Theme.OBSIDIAN);
		int index = Math.max(0, options.indexOf(current.get()));
		if (position.get() < 0) position.snap(index);
		float p = position.update(index);
		float segment = w / options.size();
		Render2D.roundRect(g, x + 2 + p * segment, y + 2, segment - 4, h - 4, 5, Theme.SURFACE_ELEVATED);
		for (int i = 0; i < options.size(); i++) {
			String text = Text.ellipsize(label.apply(options.get(i)), FontRole.MEDIUM, segment - 8);
			boolean hovered = mx >= x + i * segment && mx < x + (i + 1) * segment && my >= y && my < y + h;
			int color = i == index ? Theme.TEXT_PRIMARY : hovered ? Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, 0.5f) : Theme.TEXT_SECONDARY;
			Text.drawMiddle(g, text, FontRole.MEDIUM, x + i * segment + (segment - Text.width(text, FontRole.MEDIUM)) / 2f, y, h, color);
		}
		if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		int index = (int) ((mx - x) / (w / options.size()));
		if (index >= 0 && index < options.size()) {
			UiSounds.click();
			setter.accept(options.get(index));
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!focused) return false;
		int index = Math.max(0, options.indexOf(current.get()));
		if (event.key() == GLFW.GLFW_KEY_RIGHT) {
			setter.accept(options.get(Math.floorMod(index + 1, options.size())));
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_LEFT) {
			setter.accept(options.get(Math.floorMod(index - 1, options.size())));
			return true;
		}
		return false;
	}
}
