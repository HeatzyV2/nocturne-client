package dev.nocturne.client.hud;

import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Per-element drawing context: resolves the element's font, colours and opacity (element overrides falling back
 * to the global HUD appearance) and exposes text helpers that behave identically for the TrueType fonts and the
 * Minecraft font. A single instance is reused for every element and frame.
 */
public final class HudContext {
	private final Appearance appearance;
	private GuiGraphics graphics;
	private HudElement element;
	private Appearance.HudFont font;
	private float opacity;
	private int text;
	private int muted;
	private int accent;
	private boolean shadow;

	public HudContext(Appearance appearance) {
		this.appearance = appearance;
	}

	void begin(GuiGraphics g, HudElement element, double pixelRatio) {
		this.graphics = g;
		this.element = element;
		HudElement.FontChoice choice = element.font.value();
		this.font = choice == HudElement.FontChoice.INHERIT ? appearance.hudFont.value() : choice.font;
		this.opacity = element.opacity.floatValue();
		int baseText = element.customColors.value() ? element.textColor.argb() : appearance.hudText.argb();
		this.text = Colors.fade(baseText, opacity);
		this.muted = Colors.fade(Colors.mix(baseText, Theme.OBSIDIAN, 0.42f), opacity);
		int accentBase = element.customColors.value() ? element.accentColor.argb() : Theme.accent();
		this.accent = Colors.fade(accentBase, opacity);
		this.shadow = element.shadow.value() || appearance.hudShadow.value();
		Text.setPixelRatio(pixelRatio);
	}

	public GuiGraphics graphics() {
		return graphics;
	}

	public HudElement element() {
		return element;
	}

	public float opacity() {
		return opacity;
	}

	public int textColor() {
		return text;
	}

	public int mutedColor() {
		return muted;
	}

	public int accentColor() {
		return accent;
	}

	public int fade(int argb) {
		return Colors.fade(argb, opacity);
	}

	public boolean minecraftFont() {
		return font == Appearance.HudFont.MINECRAFT;
	}

	private FontRole role(boolean numeric) {
		if (font == Appearance.HudFont.GEIST_MONO) return FontRole.MONO_HUD;
		return FontRole.HUD;
	}

	public float width(String s) {
		if (minecraftFont()) return Minecraft.getInstance().font.width(s);
		return Text.width(s, role(false));
	}

	/** Height of capital letters: the visual height of a line of HUD text. */
	public float capHeight() {
		return minecraftFont() ? 7f : Text.capHeight(role(false));
	}

	/** Distance between two baselines in multi-line elements. */
	public float lineHeight() {
		return capHeight() + 4f;
	}

	/** Draws text with its cap top at {@code top}. */
	public void text(String s, float x, float top, int color) {
		if (minecraftFont()) {
			graphics.drawString(Minecraft.getInstance().font, s, Math.round(x), Math.round(top), color, shadow);
		} else if (shadow) {
			Text.draw(graphics, s, role(false), x + 0.5f, top + 0.5f, Colors.fade(0xFF000000, Colors.a(color) / 255f * 0.6f));
			Text.draw(graphics, s, role(false), x, top, color);
		} else {
			Text.draw(graphics, s, role(false), x, top, color);
		}
	}

	public float radius() {
		return appearance.hudRadius.floatValue();
	}

	public int defaultBackground() {
		return appearance.hudBackground.argb();
	}
}
