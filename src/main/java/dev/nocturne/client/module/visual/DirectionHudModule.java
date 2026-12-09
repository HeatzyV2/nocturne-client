package dev.nocturne.client.module.visual;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** A compass strip with cardinal points and the exact heading. */
public final class DirectionHudModule extends HudModule {
	private static final String[] CARDINALS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	private final NumberSetting width = settings.number("width", 120, 60, 240, 5);
	private final BoolSetting showDegrees = settings.bool("show_degrees", true);
	private float yaw;

	public DirectionHudModule() {
		super("direction_hud", ModuleCategory.VISUAL, Icons.COMPASS, false, HudAnchor.TOP_CENTER, 0, 4);
	}

	@Override
	public boolean realtime() {
		return true;
	}

	@Override
	public void update(Minecraft mc) {
		if (mc.player != null) yaw = Mth.wrapDegrees(mc.player.getYRot(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)));
	}

	@Override
	public void preview() {
		yaw = 28f;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return width.floatValue();
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return ctx.capHeight() + 7 + (showDegrees.value() ? ctx.capHeight() + 4 : 0);
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float w, float h) {
		float pxPerDegree = w / 180f;
		float center = x + w / 2f;
		Render2D.clip(g, x, y, w, h);
		for (int deg = -180; deg <= 540; deg += 15) {
			float delta = Mth.wrapDegrees(deg - yaw);
			if (Math.abs(delta) > 90 || deg >= 180 || deg < -180) continue;
			float px = center + delta * pxPerDegree;
			float edge = 1f - Math.abs(delta) / 90f;
			boolean major = deg % 45 == 0;
			if (major) {
				String label = CARDINALS[Math.floorMod((deg + 360) / 45, 8)];
				boolean north = label.equals("N");
				int color = Colors.fade(north ? ctx.accentColor() : ctx.textColor(), edge);
				ctx.text(label, px - ctx.width(label) / 2f, y, color);
			} else {
				Render2D.rect(g, px - 0.5f, y + 1, 1, ctx.capHeight() - 2, Colors.fade(ctx.mutedColor(), edge * 0.8f));
			}
		}
		Render2D.unclip(g);
		float markerY = y + ctx.capHeight() + 3;
		Render2D.rect(g, center - 0.5f, markerY, 1, 3, ctx.accentColor());
		if (showDegrees.value()) {
			String degrees = Math.round(Mth.wrapDegrees(yaw + 180) + 180) % 360 + "°";
			ctx.text(degrees, center - ctx.width(degrees) / 2f, markerY + 5, ctx.mutedColor());
		}
	}
}
