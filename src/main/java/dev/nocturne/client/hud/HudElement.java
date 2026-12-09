package dev.nocturne.client.hud;

import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.module.setting.SettingGroup;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

/**
 * A positioned, styled HUD component. Layout and style live in their own {@link SettingGroup} (persisted under
 * {@code "hud"} in the module entry); the content comes from a {@link HudContent}.
 */
public final class HudElement {
	public enum FontChoice {
		INHERIT(null), GEIST(Appearance.HudFont.GEIST), GEIST_MONO(Appearance.HudFont.GEIST_MONO),
		INTER(Appearance.HudFont.INTER), MINECRAFT(Appearance.HudFont.MINECRAFT);

		final Appearance.HudFont font;

		FontChoice(Appearance.HudFont font) {
			this.font = font;
		}
	}

	private final String id;
	private final HudContent content;
	public final SettingGroup settings = new SettingGroup("nocturne.hud");

	public final EnumSetting<HudAnchor> anchor;
	public final NumberSetting x;
	public final NumberSetting y;
	public final NumberSetting scale = settings.number("scale", 1.0, 0.5, 3.0, 0.05);
	public final NumberSetting opacity = settings.number("opacity", 1.0, 0.1, 1.0, 0.05);
	public final BoolSetting background = settings.bool("background", true);
	public final NumberSetting padding = settings.number("padding", 4, 0, 10, 0.5);
	public final EnumSetting<HudAlign> align = settings.choice("align", HudAlign.LEFT);
	public final EnumSetting<FontChoice> font = settings.choice("font", FontChoice.INHERIT);
	public final BoolSetting shadow = settings.bool("shadow", false);
	public final EnumSetting<HudVisibility> visibility = settings.choice("visibility", HudVisibility.ALWAYS);
	public final BoolSetting customColors = settings.bool("custom_colors", false);
	public final ColorSetting textColor = settings.color("text_color", Theme.TEXT_PRIMARY, false);
	public final ColorSetting accentColor = settings.color("accent_color", Theme.PRIMARY, false);
	public final ColorSetting backgroundColor = settings.color("background_color", 0x8C09090F, true);

	// Last laid-out bounds in GUI coordinates (used by the editor for hit testing and snapping).
	private float boundsX, boundsY, boundsW, boundsH;

	public HudElement(String id, HudContent content, HudAnchor defaultAnchor, double defaultX, double defaultY) {
		this.id = id;
		this.content = content;
		this.anchor = settings.add(new EnumSetting<>("anchor", defaultAnchor));
		this.anchor.hidden();
		this.x = settings.number("x", defaultX, -4000, 4000, 0.5);
		this.y = settings.number("y", defaultY, -4000, 4000, 0.5);
		this.x.hidden();
		this.y.hidden();
		textColor.visibleWhen(customColors::value);
		accentColor.visibleWhen(customColors::value);
		backgroundColor.visibleWhen(() -> customColors.value() && background.value());
	}

	public String id() {
		return id;
	}

	public HudContent content() {
		return content;
	}

	/** Lays out and draws the element. {@code guiScale} is Minecraft's current GUI scale. */
	public void render(GuiGraphics g, HudContext ctx, int screenW, int screenH, double guiScale) {
		float s = scale.floatValue();
		ctx.begin(g, this, guiScale * s);
		float pad = background.value() ? padding.floatValue() : 0f;
		float cw = content.contentWidth(ctx);
		float ch = content.contentHeight(ctx);
		float w = cw + pad * 2;
		float h = ch + pad * 2;
		layout(w * s, h * s, screenW, screenH);

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(boundsX, boundsY);
		pose.scale(s, s);
		if (background.value()) {
			int bg = customColors.value() ? backgroundColor.argb() : ctx.defaultBackground();
			Render2D.roundRect(g, 0, 0, w, h, ctx.radius(), Colors.fade(bg, opacity.floatValue()));
		}
		content.renderContent(g, ctx, pad, pad, cw, ch);
		pose.popMatrix();
	}

	private void layout(float scaledW, float scaledH, int screenW, int screenH) {
		HudAnchor a = anchor.value();
		float px = a.fx * screenW + x.floatValue() - a.fx * scaledW;
		float py = a.fy * screenH + y.floatValue() - a.fy * scaledH;
		px = Math.max(0, Math.min(screenW - scaledW, px));
		py = Math.max(0, Math.min(screenH - scaledH, py));
		boundsX = px;
		boundsY = py;
		boundsW = scaledW;
		boundsH = scaledH;
	}

	/** Moves the element so that its top-left corner is at (px, py), re-anchoring to the nearest screen region. */
	public void moveTo(float px, float py, int screenW, int screenH) {
		px = Math.max(0, Math.min(screenW - boundsW, px));
		py = Math.max(0, Math.min(screenH - boundsH, py));
		HudAnchor a = HudAnchor.nearest(px + boundsW / 2, py + boundsH / 2, screenW, screenH);
		anchor.set(a);
		x.set((double) (px - a.fx * screenW + a.fx * boundsW));
		y.set((double) (py - a.fy * screenH + a.fy * boundsH));
		boundsX = px;
		boundsY = py;
	}

	/**
	 * Changes the scale (rounded to 5 %, clamped) keeping one point of the element fixed on screen:
	 * {@code px, py} are fractions of its box (0, 0 = top left, 0.5, 0.5 = centre).
	 */
	public void scaleAround(double target, float px, float py, int screenW, int screenH) {
		double old = scale.value();
		double next = Math.max(scale.min(), Math.min(scale.max(), Math.round(target * 20.0) / 20.0));
		if (next == old || boundsW <= 0) return;
		scale.set(next);
		float ratio = (float) (next / old);
		float nw = boundsW * ratio, nh = boundsH * ratio;
		float nx = boundsX + (boundsW - nw) * px;
		float ny = boundsY + (boundsH - nh) * py;
		boundsW = nw;
		boundsH = nh;
		moveTo(nx, ny, screenW, screenH);
	}

	public void resetLayout() {
		anchor.reset();
		x.reset();
		y.reset();
		scale.reset();
	}

	public boolean isVisibleNow(net.minecraft.client.Minecraft mc) {
		return switch (visibility.value()) {
			case ALWAYS -> true;
			case NO_SCREEN -> mc.screen == null;
			case NO_DEBUG -> !mc.debugEntries.isOverlayVisible();
			case MULTIPLAYER -> !mc.hasSingleplayerServer();
		};
	}

	public boolean contains(double mx, double my) {
		return mx >= boundsX && my >= boundsY && mx < boundsX + boundsW && my < boundsY + boundsH;
	}

	public float boundsX() {
		return boundsX;
	}

	public float boundsY() {
		return boundsY;
	}

	public float boundsW() {
		return boundsW;
	}

	public float boundsH() {
		return boundsH;
	}

	/** Horizontal start of a line of width {@code lineW} inside a content box of width {@code boxW}. */
	public float alignX(float boxX, float boxW, float lineW) {
		return switch (align.value()) {
			case LEFT -> boxX;
			case CENTER -> boxX + (boxW - lineW) / 2f;
			case RIGHT -> boxX + boxW - lineW;
		};
	}
}
