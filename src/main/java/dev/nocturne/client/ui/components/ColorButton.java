package dev.nocturne.client.ui.components;

import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** Colour swatch with its hex value; opens a full picker (saturation/value, hue, alpha, hex, palette). */
public class ColorButton extends Widget {
	private final ColorSetting setting;

	public ColorButton(ColorSetting setting) {
		this.setting = setting;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		Render2D.roundRectBordered(g, x, y, w, h, 6, Colors.mix(Theme.OBSIDIAN, Theme.SURFACE, hv), Colors.mix(Theme.BORDER, 0xFF3A3C58, hv), 0.5f);
		Picker.checker(g, x + 4, y + 4, h - 8, h - 8);
		Render2D.roundRect(g, x + 4, y + 4, h - 8, h - 8, 4, setting.argb());
		Text.drawMiddle(g, ColorSetting.toHex(setting.argb(), setting.hasAlpha()), FontRole.MONO, x + h + 2, y, h, Theme.TEXT_PRIMARY);
		if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		activate();
		return true;
	}

	@Override
	public void activate() {
		UiSounds.click();
		UiHost host = UiHost.get();
		if (host == null) return;
		if (host.overlay() instanceof Picker picker && picker.setting == setting) host.closeOverlay();
		else host.openOverlay(new Picker(setting, this));
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (focused && (event.isConfirmation() || event.key() == 32)) {
			activate();
			return true;
		}
		return false;
	}

	/** The picker popover. */
	static final class Picker extends Overlay {
		private static final int[] PALETTE = {Theme.PRIMARY, Theme.SECONDARY, Theme.LAVENDER, Theme.TEXT_PRIMARY,
				Theme.SUCCESS, Theme.WARNING, Theme.DANGER, Theme.OBSIDIAN};
		final ColorSetting setting;
		private float hue, sat, val, alpha;
		private int dragging = -1; // 0 = square, 1 = hue, 2 = alpha
		private final TextField hex;

		Picker(ColorSetting setting, Widget anchor) {
			this.setting = setting;
			float[] hsv = Colors.toHsv(setting.argb());
			hue = hsv[0];
			sat = hsv[1];
			val = hsv[2];
			alpha = Colors.a(setting.argb()) / 255f;
			hex = new TextField(9, c -> c == '#' || Character.digit(c, 16) >= 0).role(FontRole.MONO)
					.onSubmit(this::applyHex).onBlur(() -> applyHex(this.hex().text()));
			hex.setText(ColorSetting.toHex(setting.argb(), setting.hasAlpha()));
			float height = 150 + (setting.hasAlpha() ? 14 : 0);
			float px = anchor.x + anchor.w - 160;
			bounds(px, anchor.y + anchor.h + 4, 160, height);
		}

		private TextField hex() {
			return hex;
		}

		private void applyHex(String text) {
			Integer parsed = ColorSetting.parseHex(text);
			if (parsed == null) return;
			if (!setting.hasAlpha()) parsed |= 0xFF000000;
			setting.set(parsed);
			float[] hsv = Colors.toHsv(parsed);
			hue = hsv[0];
			sat = hsv[1];
			val = hsv[2];
			alpha = Colors.a(parsed) / 255f;
		}

		private void push() {
			int a = setting.hasAlpha() ? Math.round(alpha * 255) : 255;
			setting.set(Colors.fromHsv(hue, sat, val, a));
			if (!hex.isFocused()) hex.setText(ColorSetting.toHex(setting.argb(), setting.hasAlpha()));
		}

		static void checker(GuiGraphics g, float x, float y, float w, float h) {
			Render2D.rect(g, x, y, w, h, 0xFF2A2B3A);
			float cell = 3;
			for (float cy = 0; cy < h; cy += cell) {
				for (float cx = ((int) (cy / cell) % 2) * cell; cx < w; cx += cell * 2) {
					Render2D.rect(g, x + cx, y + cy, Math.min(cell, w - cx), Math.min(cell, h - cy), 0xFF3A3B4C);
				}
			}
		}

		private float squareX() { return x + 8; }
		private float squareY() { return y + 8; }
		private float squareW() { return w - 16; }
		private float squareH() { return 82; }
		private float hueY() { return squareY() + squareH() + 7; }
		private float alphaY() { return hueY() + 14; }
		private float bottomY() { return (setting.hasAlpha() ? alphaY() : hueY()) + 14; }

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			Render2D.roundRect(g, x - 1, y + 1, w + 2, h + 2, 9, 0x66000000);
			Render2D.roundRectBordered(g, x, y, w, h, 8, Theme.SURFACE, Theme.BORDER, 0.5f);
			if (dragging >= 0) drag(mx, my);
			// Saturation / value square
			float sx = squareX(), sy = squareY(), sw = squareW(), sh = squareH();
			int columns = 48;
			float cw = sw / columns;
			for (int i = 0; i < columns; i++) {
				int top = Colors.fromHsv(hue, i / (float) (columns - 1), 1f, 255);
				Render2D.gradientV(g, sx + i * cw, sy, cw + 0.05f, sh, top, 0xFF000000);
			}
			float kx = sx + sat * sw, ky = sy + (1 - val) * sh;
			Render2D.ring(g, kx, ky, 4, 0xFFFFFFFF);
			// Hue
			float hy = hueY();
			for (int i = 0; i < 6; i++) {
				Render2D.gradientH(g, sx + i * sw / 6f, hy, sw / 6f + 0.05f, 7, Colors.fromHsv(i / 6f, 1, 1, 255), Colors.fromHsv((i + 1) / 6f, 1, 1, 255));
			}
			Render2D.roundRect(g, sx + hue * sw - 1.5f, hy - 1.5f, 3, 10, 1.5f, 0xFFFFFFFF);
			// Alpha
			if (setting.hasAlpha()) {
				float ay = alphaY();
				checker(g, sx, ay, sw, 7);
				int opaque = Colors.fromHsv(hue, sat, val, 255);
				Render2D.gradientH(g, sx, ay, sw, 7, opaque & 0x00FFFFFF, opaque);
				Render2D.roundRect(g, sx + alpha * sw - 1.5f, ay - 1.5f, 3, 10, 1.5f, 0xFFFFFFFF);
			}
			// Hex + palette
			float by = bottomY();
			hex.bounds(sx, by, 62, 16);
			hex.render(g, mx, my);
			float px = sx + 68;
			for (int i = 0; i < PALETTE.length; i++) {
				float cx = px + (i % 4) * 18 + 6;
				float cy = by + (i / 4) * 10 + 3;
				Render2D.circle(g, cx, cy, 3.6f, Theme.BORDER);
				Render2D.circle(g, cx, cy, 3f, PALETTE[i]);
			}
		}

		private void drag(double mx, double my) {
			float sx = squareX(), sw = squareW();
			switch (dragging) {
				case 0 -> {
					sat = clamp((float) ((mx - sx) / sw));
					val = 1 - clamp((float) ((my - squareY()) / squareH()));
				}
				case 1 -> hue = clamp((float) ((mx - sx) / sw)) * 0.9999f;
				case 2 -> alpha = clamp((float) ((mx - sx) / sw));
				default -> {
				}
			}
			push();
		}

		private static float clamp(float v) {
			return Math.max(0, Math.min(1, v));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!contains(mx, my)) return false;
			float sx = squareX(), sw = squareW();
			if (mx >= sx && mx <= sx + sw) {
				if (my >= squareY() && my <= squareY() + squareH()) dragging = 0;
				else if (my >= hueY() - 2 && my <= hueY() + 9) dragging = 1;
				else if (setting.hasAlpha() && my >= alphaY() - 2 && my <= alphaY() + 9) dragging = 2;
			}
			if (dragging >= 0) {
				drag(mx, my);
				return true;
			}
			if (hex.contains(mx, my)) return hex.mouseClicked(mx, my, button);
			float by = bottomY();
			float px = sx + 68;
			for (int i = 0; i < PALETTE.length; i++) {
				float cx = px + (i % 4) * 18 + 6;
				float cy = by + (i / 4) * 10 + 3;
				if (Math.abs(mx - cx) <= 5 && Math.abs(my - cy) <= 5) {
					int a = setting.hasAlpha() ? Colors.a(setting.argb()) : 255;
					applyHex(ColorSetting.toHex((a << 24) | (PALETTE[i] & 0xFFFFFF), true));
					hex.setText(ColorSetting.toHex(setting.argb(), setting.hasAlpha()));
					UiSounds.click();
				}
			}
			return true;
		}

		@Override
		public boolean mouseDragged(double mx, double my, int button) {
			if (dragging < 0) return false;
			drag(mx, my);
			return true;
		}

		@Override
		public boolean mouseReleased(double mx, double my, int button) {
			dragging = -1;
			return false;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (hex.isFocused()) return hex.keyPressed(event);
			if (event.isEscape()) {
				UiHost host = UiHost.get();
				if (host != null) host.closeOverlay();
				return true;
			}
			return false;
		}

		@Override
		public boolean charTyped(CharacterEvent event) {
			return hex.isFocused() && hex.charTyped(event);
		}
	}
}
