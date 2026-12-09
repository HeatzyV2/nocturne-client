package dev.nocturne.client.module.combat;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.gui.GuiGraphics;

/** Replaces the vanilla crosshair with a configurable vector crosshair (drawn by the crosshair HUD override). */
public final class CrosshairModule extends Module {
	public enum Style { CROSS, DOT, CROSS_DOT, CIRCLE, T_SHAPE }

	public final EnumSetting<Style> style = settings.choice("style", Style.CROSS);
	public final NumberSetting size = settings.number("size", 5, 1, 20, 0.5);
	public final NumberSetting thickness = settings.number("thickness", 1, 0.5, 4, 0.5);
	public final NumberSetting gap = settings.number("gap", 2, 0, 10, 0.5);
	public final NumberSetting dotSize = settings.number("dot_size", 1, 0.5, 4, 0.5);
	public final ColorSetting color = settings.color("color", 0xFFF0EFF7, false);
	public final NumberSetting opacity = settings.number("opacity", 1, 0.1, 1, 0.05);
	public final BoolSetting outline = settings.bool("outline", true);
	public final ColorSetting outlineColor = settings.color("outline_color", 0xFF09090F, false);
	public final BoolSetting targetColor = settings.bool("target_highlight", false);
	public final ColorSetting targetTint = settings.color("target_color", 0xFFF27A8A, false);
	// Icon crosshairs ported from Nocturne 1.1 (drawn by CrosshairHudMixin instead of the shapes above).
	private final BoolSetting icon = settings.bool("icon", false);
	private final EnumSetting<dev.nocturne.client.crosshair.CrosshairStyle> iconStyle =
			settings.choice("icon_style", dev.nocturne.client.crosshair.CrosshairStyle.NOCTURNE);
	private final EnumSetting<dev.nocturne.client.crosshair.CrosshairColor> iconColor =
			settings.choice("icon_color", dev.nocturne.client.crosshair.CrosshairColor.PURE_WHITE);
	private final NumberSetting iconScale = settings.number("icon_scale", 1.0, 0.5, 2.5, 0.05);

	public CrosshairModule() {
		super("crosshair", ModuleCategory.COMBAT, Icons.CROSSHAIR, false);
		dotSize.visibleWhen(() -> style.value() == Style.DOT || style.value() == Style.CROSS_DOT);
		gap.visibleWhen(() -> style.value() != Style.DOT);
		outlineColor.visibleWhen(outline::value);
		targetTint.visibleWhen(targetColor::value);
		iconStyle.visibleWhen(icon::value);
		iconColor.visibleWhen(icon::value);
		iconScale.visibleWhen(icon::value);
		dev.nocturne.client.module.ported.PortedSync.bind(this, () -> {
			dev.nocturne.client.config.NocturneClientConfig c = dev.nocturne.client.config.NocturneClientConfig.getInstance();
			c.setCrosshairStyle(iconStyle.value());
			c.setCrosshairColor(iconColor.value());
			c.setCrosshairScale(iconScale.floatValue());
			c.setCrosshairOpacity((float) Math.max(0.25, opacity.value()));
			c.setCrosshairEnabled(isEnabled() && icon.value());
		});
	}

	/**
	 * Draws the crosshair centred on (cx, cy) in the current pose. Used in game and by the live preview in the
	 * ClickGUI, so both always match.
	 */
	public void draw(GuiGraphics g, float cx, float cy, boolean onTarget) {
		int c = Colors.fade(onTarget && targetColor.value() ? targetTint.argb() : color.argb(), opacity.floatValue());
		int o = Colors.fade(outlineColor.argb(), opacity.floatValue() * 0.85f);
		float t = thickness.floatValue();
		float s = size.floatValue();
		float gp = gap.floatValue();
		Style st = style.value();
		if (outline.value()) shape(g, st, cx, cy, s, t, gp, o, 0.5f);
		shape(g, st, cx, cy, s, t, gp, c, 0f);
	}

	private void shape(GuiGraphics g, Style st, float cx, float cy, float s, float t, float gp, int color, float grow) {
		float h = t / 2f;
		switch (st) {
			case CROSS, CROSS_DOT, T_SHAPE -> {
				if (st != Style.T_SHAPE) Render2D.rect(g, cx - h - grow, cy - gp - s - grow, t + grow * 2, s + grow * 2, color);
				Render2D.rect(g, cx - h - grow, cy + gp - grow, t + grow * 2, s + grow * 2, color);
				Render2D.rect(g, cx - gp - s - grow, cy - h - grow, s + grow * 2, t + grow * 2, color);
				Render2D.rect(g, cx + gp - grow, cy - h - grow, s + grow * 2, t + grow * 2, color);
				if (st == Style.CROSS_DOT) dot(g, cx, cy, grow, color);
			}
			case DOT -> dot(g, cx, cy, grow, color);
			case CIRCLE -> {
				float r = gp + s / 2f + grow;
				Render2D.ring(g, cx, cy, r + t, color);
			}
		}
	}

	private void dot(GuiGraphics g, float cx, float cy, float grow, int color) {
		float d = dotSize.floatValue() + grow * 2;
		Render2D.rect(g, cx - d / 2f, cy - d / 2f, d, d, color);
	}
}
