package dev.nocturne.client.ui.components;

import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

/**
 * Slider bound to a {@link NumberSetting}, with a numeric field: clicking the value lets the user type an exact
 * number. Arrow keys step the value when focused (Shift = ×10).
 */
public class Slider extends Widget {
	private static final float VALUE_W = 34;
	private final NumberSetting setting;
	private final TextField input;
	private boolean dragging;
	private boolean editing;

	public Slider(NumberSetting setting) {
		this.setting = setting;
		this.input = new TextField(10, c -> Character.isDigit(c) || c == '.' || c == '-' || c == ',')
				.role(FontRole.MONO).frameless(false)
				.onSubmit(this::commit)
				.onCancel(() -> editing = false)
				.onBlur(this::onInputBlur);
	}

	private void onInputBlur() {
		if (editing) commit(input.text());
	}

	private void commit(String text) {
		try {
			setting.set(Double.parseDouble(text.replace(',', '.')));
		} catch (NumberFormatException ignored) {
			// Invalid input: keep the current value.
		}
		boolean wasEditing = editing;
		editing = false;
		UiHost host = UiHost.get();
		if (wasEditing && host != null && host.focused() == input) host.focus(null);
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void setFocused(boolean value) {
		super.setFocused(value);
		if (!value && editing) commit(input.text());
	}

	private final dev.nocturne.client.ui.animation.Anim knob = new dev.nocturne.client.ui.animation.Anim(0, 18);

	private float trackX() {
		return x;
	}

	private float trackW() {
		return w - VALUE_W - 8;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		float tx = trackX();
		float tw = trackW();
		float cy = y + h / 2f;
		float p = (float) setting.progress();
		Render2D.roundRect(g, tx, cy - 1, tw, 2, 1, Theme.BORDER);
		Render2D.roundRect(g, tx, cy - 1, Math.max(2, tw * p), 2, 1, Theme.accent());
		// A plain knob that grows slightly under the pointer; no halo.
		float knobR = 4f + knob.update(Math.max(hv, dragging ? 1f : 0f)) * 0.75f;
		Render2D.circle(g, tx + tw * p, cy, knobR + Render2D.pixel(g), Theme.MIDNIGHT);
		Render2D.circle(g, tx + tw * p, cy, knobR, 0xFFF0EFF7);
		if (focused && !editing) Render2D.focusRing(g, tx, cy - 5, tw, 10, 5, Theme.accent());

		float vx = x + w - VALUE_W;
		if (editing) {
			input.bounds(vx, y + (h - 16) / 2f, VALUE_W, 16);
			input.render(g, mx, my);
		} else {
			boolean overValue = mx >= vx && mx < x + w && my >= y && my < y + h;
			Render2D.roundRect(g, vx, y + (h - 16) / 2f, VALUE_W, 16, 5, overValue ? Theme.SURFACE_ELEVATED : Colors.withAlpha(Theme.SURFACE_ELEVATED, 0.55f));
			String value = setting.format() + setting.unit();
			Text.drawMiddle(g, Text.ellipsize(value, FontRole.MONO, VALUE_W - 6), FontRole.MONO,
					vx + (VALUE_W - Math.min(VALUE_W - 6, Text.width(value, FontRole.MONO))) / 2f, y, h, Theme.TEXT_PRIMARY);
		}
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		float vx = x + w - VALUE_W;
		UiHost host = UiHost.get();
		if (mx >= vx) {
			editing = true;
			input.setText(setting.format());
			input.selectAll();
			if (host != null) host.focus(input);
			input.setFocused(true);
			return true;
		}
		if (host != null) host.focus(this);
		dragging = true;
		drag(mx);
		return true;
	}

	@Override
	public boolean mouseDragged(double mx, double my, int button) {
		if (!dragging) return false;
		drag(mx);
		return true;
	}

	@Override
	public boolean mouseReleased(double mx, double my, int button) {
		dragging = false;
		return false;
	}

	private void drag(double mx) {
		setting.setProgress((mx - trackX()) / trackW());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (editing) return input.keyPressed(event);
		if (!focused) return false;
		double step = setting.step() > 0 ? setting.step() : (setting.max() - setting.min()) / 100;
		if (event.hasShiftDown()) step *= 10;
		if (event.key() == GLFW.GLFW_KEY_LEFT || event.key() == GLFW.GLFW_KEY_DOWN) {
			setting.set(setting.value() - step);
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_RIGHT || event.key() == GLFW.GLFW_KEY_UP) {
			setting.set(setting.value() + step);
			return true;
		}
		return false;
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		return editing && input.charTyped(event);
	}

	public TextField input() {
		return input;
	}

	public boolean isEditing() {
		return editing;
	}
}
