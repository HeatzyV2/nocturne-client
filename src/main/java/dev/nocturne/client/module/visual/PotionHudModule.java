package dev.nocturne.client.module.visual;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.effect.MobEffects;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Active status effects with icon, level and remaining time. */
public final class PotionHudModule extends HudModule {
	public enum Sort { DURATION, NAME }

	private static final String[] ROMAN = {"", " II", " III", " IV", " V", " VI", " VII", " VIII", " IX", " X"};

	private final BoolSetting showIcons = settings.bool("show_icons", true);
	private final BoolSetting showNames = settings.bool("show_names", true);
	private final BoolSetting blink = settings.bool("blink", true);
	private final EnumSetting<Sort> sort = settings.choice("sort", Sort.DURATION);
	public final BoolSetting hideVanilla = settings.bool("hide_vanilla", true);

	private record Line(Identifier sprite, String name, String time, boolean expiring, boolean ambient) {
	}

	private final List<Line> lines = new ArrayList<>();

	public PotionHudModule() {
		super("potion_hud", ModuleCategory.VISUAL, Icons.DROPLETS, false, HudAnchor.MIDDLE_RIGHT, -4, 0);
	}

	@Override
	public void update(Minecraft mc) {
		lines.clear();
		if (mc.player == null || mc.level == null) return;
		List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
		if (sort.value() == Sort.DURATION) effects.sort(Comparator.comparingInt(MobEffectInstance::getDuration));
		else effects.sort(Comparator.comparing(e -> e.getEffect().value().getDisplayName().getString()));
		float tickRate = mc.level.tickRateManager().tickrate();
		for (MobEffectInstance effect : effects) {
			if (!effect.showIcon()) continue;
			lines.add(line(effect.getEffect(), effect.getAmplifier(), MobEffectUtil.formatDuration(effect, 1.0f, tickRate).getString(),
					!effect.isInfiniteDuration() && effect.getDuration() < 200, effect.isAmbient()));
		}
	}

	private static Line line(Holder<MobEffect> effect, int amplifier, String time, boolean expiring, boolean ambient) {
		String name = effect.value().getDisplayName().getString() + (amplifier > 0 && amplifier < ROMAN.length ? ROMAN[amplifier] : "");
		return new Line(Gui.getMobEffectSprite(effect), name, time, expiring, ambient);
	}

	@Override
	public void preview() {
		lines.clear();
		lines.add(line(MobEffects.SPEED, 1, "1:24", false, false));
		lines.add(line(MobEffects.STRENGTH, 0, "0:07", true, false));
		lines.add(line(MobEffects.FIRE_RESISTANCE, 0, "6:40", false, false));
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return !lines.isEmpty();
	}

	private float rowHeight(HudContext ctx) {
		return showIcons.value() ? 12 : ctx.lineHeight();
	}

	@Override
	public float contentWidth(HudContext ctx) {
		float w = 0;
		for (Line line : lines) {
			float lw = (showIcons.value() ? 14 : 0) + (showNames.value() ? ctx.width(line.name()) + 6 : 0) + ctx.width(line.time());
			w = Math.max(w, lw);
		}
		return w;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return lines.size() * rowHeight(ctx) + Math.max(0, lines.size() - 1) * 2;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float row = rowHeight(ctx);
		boolean blinkOff = blink.value() && (System.currentTimeMillis() / 500) % 2 == 0;
		float cy = y;
		for (Line line : lines) {
			float lw = (showIcons.value() ? 14 : 0) + (showNames.value() ? ctx.width(line.name()) + 6 : 0) + ctx.width(line.time());
			float cx = hud.alignX(x, width, lw);
			float textTop = cy + (row - ctx.capHeight()) / 2f;
			if (showIcons.value()) {
				var pose = g.pose();
				pose.pushMatrix();
				pose.translate(cx, cy);
				pose.scale(12f / 18f, 12f / 18f);
				g.blitSprite(RenderPipelines.GUI_TEXTURED, line.sprite(), 0, 0, 18, 18, ctx.fade(0xFFFFFFFF));
				pose.popMatrix();
				cx += 14;
			}
			if (showNames.value()) {
				ctx.text(line.name(), cx, textTop, ctx.textColor());
				cx += ctx.width(line.name()) + 6;
			}
			int timeColor = line.expiring() ? (blinkOff ? ctx.mutedColor() : ctx.accentColor()) : ctx.mutedColor();
			ctx.text(line.time(), cx, textTop, timeColor);
			cy += row + 2;
		}
	}
}
