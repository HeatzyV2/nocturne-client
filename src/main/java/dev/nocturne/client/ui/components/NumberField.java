package dev.nocturne.client.ui.components;

import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/** Numeric input with − / + steppers, for values where a slider is not precise enough (HUD positions). */
public class NumberField extends Widget {
	private final NumberSetting setting;
	private final TextField field;
	private final double step;

	public NumberField(NumberSetting setting, double step) {
		this.setting = setting;
		this.step = step;
		this.field = new TextField(9, c -> Character.isDigit(c) || c == '.' || c == '-' || c == ',')
				.role(FontRole.MONO).onSubmit(this::commit).onBlur(this::commitCurrent);
	}

	private void commitCurrent() {
		commit(field.text());
	}

	private void commit(String text) {
		try {
			setting.set(Double.parseDouble(text.replace(',', '.')));
		} catch (NumberFormatException ignored) {
			// Keep the current value.
		}
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		float bw = h;
		if (!field.isFocused()) field.setText(setting.format());
		Render2D.roundRectBordered(g, x, y, w, h, 6, Theme.OBSIDIAN, field.isFocused() ? Theme.accent() : Colors.mix(Theme.BORDER, 0xFF3A3C58, hv), field.isFocused() ? 1f : 0.5f);
		field.frameless(true).bounds(x + bw + 2, y, w - bw * 2 - 4, h);
		field.render(g, mx, my);
		boolean overMinus = mx >= x && mx < x + bw && my >= y && my < y + h;
		boolean overPlus = mx >= x + w - bw && mx < x + w && my >= y && my < y + h;
		Text.icon(g, Icons.MINUS, FontRole.ICONS_SMALL, x + bw / 2f, y + h / 2f, overMinus ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
		Text.icon(g, Icons.PLUS, FontRole.ICONS_SMALL, x + w - bw / 2f, y + h / 2f, overPlus ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
		if (focused && !field.isFocused()) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		if (mx < x + h) setting.set(setting.value() - step);
		else if (mx >= x + w - h) setting.set(setting.value() + step);
		else {
			UiHost host = UiHost.get();
			if (host != null) host.focus(field);
			field.selectAll();
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (field.isFocused()) return field.keyPressed(event);
		if (!focused) return false;
		double s = event.hasShiftDown() ? step * 10 : step;
		if (event.key() == GLFW.GLFW_KEY_UP || event.key() == GLFW.GLFW_KEY_RIGHT) {
			setting.set(setting.value() + s);
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_DOWN || event.key() == GLFW.GLFW_KEY_LEFT) {
			setting.set(setting.value() - s);
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		return field.isFocused() && field.charTyped(event);
	}
}
