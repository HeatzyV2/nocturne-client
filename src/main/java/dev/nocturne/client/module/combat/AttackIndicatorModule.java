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
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Restyled attack cooldown indicator under the crosshair. Reads the same value as the vanilla indicator
 * ({@code getAttackStrengthScale}); replaces the vanilla crosshair indicator while enabled.
 */
public final class AttackIndicatorModule extends Module {
	public enum Style { BAR, RING, PERCENT }

	public final EnumSetting<Style> style = settings.choice("style", Style.BAR);
	public final NumberSetting width = settings.number("width", 16, 8, 40, 1);
	public final NumberSetting offset = settings.number("offset", 10, 4, 30, 1);
	public final BoolSetting hideWhenReady = settings.bool("hide_when_ready", true);
	public final ColorSetting color = settings.color("color", Theme.PRIMARY, false);
	public final ColorSetting track = settings.color("track_color", 0x8009090F, true);

	public AttackIndicatorModule() {
		super("attack_indicator", ModuleCategory.COMBAT, Icons.TIMER, false);
		width.visibleWhen(() -> style.value() == Style.BAR);
	}

	/** @param strength attack strength in [0, 1] */
	public void draw(GuiGraphics g, float cx, float cy, float strength) {
		if (hideWhenReady.value() && strength >= 1f) return;
		float top = cy + offset.floatValue();
		switch (style.value()) {
			case BAR -> {
				float w = width.floatValue();
				Render2D.roundRect(g, cx - w / 2f, top, w, 2f, 1f, track.argb());
				Render2D.roundRect(g, cx - w / 2f, top, Math.max(2f, w * strength), 2f, 1f, color.argb());
			}
			case RING -> {
				int segments = 20;
				float r = 4.5f;
				for (int i = 0; i < segments; i++) {
					double a = -Math.PI / 2 + i * 2 * Math.PI / segments;
					float x = cx + (float) Math.cos(a) * r;
					float y = top + r + (float) Math.sin(a) * r;
					boolean filled = (i + 0.5f) / segments <= strength;
					Render2D.circle(g, x, y, 0.75f, filled ? color.argb() : track.argb());
				}
			}
			case PERCENT -> {
				Text.setPixelRatio(net.minecraft.client.Minecraft.getInstance().getWindow().getGuiScale());
				String s = Math.round(strength * 100) + "%";
				Text.drawCentered(g, s, FontRole.MONO_SMALL, cx, top, Colors.mix(track.argb() | 0xFF000000, color.argb(), strength));
			}
		}
	}
}
