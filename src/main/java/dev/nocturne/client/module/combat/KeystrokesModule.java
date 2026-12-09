package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** WASD, mouse buttons (with CPS) and jump, with animated press states. Draws its own key tiles. */
public final class KeystrokesModule extends HudModule {
	private final ClickTracker clicks;
	private final NumberSetting keySize = settings.number("key_size", 22, 14, 36, 1);
	private final NumberSetting gap = settings.number("gap", 2, 0, 6, 0.5);
	private final NumberSetting radius = settings.number("radius", 3, 0, 8, 0.5);
	private final BoolSetting showMouse = settings.bool("show_mouse", true);
	private final BoolSetting showCps = settings.bool("show_cps", true);
	private final BoolSetting showSpace = settings.bool("show_space", true);
	private final ColorSetting keyColor = settings.color("key_color", 0x9909090F, true);
	private final ColorSetting pressedColor = settings.color("pressed_color", 0xFFF0EFF7, true);
	private final ColorSetting pressedText = settings.color("pressed_text", 0xFF09090F, false);

	private final Anim[] anims = {new Anim(0, 22), new Anim(0, 22), new Anim(0, 22), new Anim(0, 22),
			new Anim(0, 22), new Anim(0, 22), new Anim(0, 22)};
	private final boolean[] down = new boolean[7];
	private final String[] labels = {"W", "A", "S", "D", "LMB", "RMB", ""};
	private int leftCps;
	private int rightCps;
	private boolean previewing;

	public KeystrokesModule(ClickTracker clicks) {
		super("keystrokes", ModuleCategory.COMBAT, Icons.KEYBOARD, false, HudAnchor.TOP_LEFT, 4, 40);
		this.clicks = clicks;
		this.hud.background.set(false);
	}

	@Override
	public boolean realtime() {
		return true;
	}

	@Override
	public void update(Minecraft mc) {
		previewing = false;
		KeyMapping[] keys = {mc.options.keyUp, mc.options.keyLeft, mc.options.keyDown, mc.options.keyRight,
				mc.options.keyAttack, mc.options.keyUse, mc.options.keyJump};
		for (int i = 0; i < keys.length; i++) {
			down[i] = keys[i].isDown();
			if (i < 4) labels[i] = shortName(keys[i]);
		}
		leftCps = clicks.leftCps();
		rightCps = clicks.rightCps();
	}

	@Override
	public void preview() {
		previewing = true;
		leftCps = 11;
		rightCps = 3;
		long t = System.currentTimeMillis() / 400;
		for (int i = 0; i < down.length; i++) down[i] = (t + i) % 5 == 0;
	}

	private static String shortName(KeyMapping mapping) {
		String name = mapping.getTranslatedKeyMessage().getString();
		return name.length() > 3 ? name.substring(0, 3) : name;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return keySize.floatValue() * 3 + gap.floatValue() * 2;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		float k = keySize.floatValue();
		float g = gap.floatValue();
		float h = k * 2 + g;
		if (showMouse.value()) h += g + k * 0.9f;
		if (showSpace.value()) h += g + k * 0.45f;
		return h;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		if (previewing) preview();
		float k = keySize.floatValue();
		float gp = gap.floatValue();
		tile(g, ctx, 0, x + k + gp, y, k, k, labels[0], null);
		tile(g, ctx, 1, x, y + k + gp, k, k, labels[1], null);
		tile(g, ctx, 2, x + k + gp, y + k + gp, k, k, labels[2], null);
		tile(g, ctx, 3, x + (k + gp) * 2, y + k + gp, k, k, labels[3], null);
		float cy = y + (k + gp) * 2;
		if (showMouse.value()) {
			float mw = (width - gp) / 2f;
			float mh = k * 0.9f;
			tile(g, ctx, 4, x, cy, mw, mh, labels[4], showCps.value() ? leftCps + " CPS" : null);
			tile(g, ctx, 5, x + mw + gp, cy, mw, mh, labels[5], showCps.value() ? rightCps + " CPS" : null);
			cy += mh + gp;
		}
		if (showSpace.value()) {
			float sh = k * 0.45f;
			tile(g, ctx, 6, x, cy, width, sh, null, null);
			float barW = width * 0.3f;
			Render2D.rect(g, x + (width - barW) / 2f, cy + sh / 2f - 0.5f, barW, 1f,
					Colors.mix(ctx.textColor(), ctx.fade(pressedText.argb()), anims[6].get()));
		}
	}

	private void tile(GuiGraphics g, HudContext ctx, int index, float x, float y, float w, float h, String label, String sub) {
		float p = anims[index].update(down[index]);
		int bg = Colors.mix(ctx.fade(keyColor.argb()), ctx.fade(pressedColor.argb()), p);
		Render2D.roundRect(g, x, y, w, h, radius.floatValue(), bg);
		if (label == null) return;
		int fg = Colors.mix(ctx.textColor(), ctx.fade(pressedText.argb()), p);
		float cap = ctx.capHeight();
		if (sub == null) {
			ctx.text(label, x + (w - ctx.width(label)) / 2f, y + (h - cap) / 2f, fg);
		} else {
			float total = cap + 2.5f + cap * 0.8f;
			float top = y + (h - total) / 2f;
			ctx.text(label, x + (w - ctx.width(label)) / 2f, top, fg);
			var pose = g.pose();
			pose.pushMatrix();
			float subW = ctx.width(sub) * 0.7f;
			pose.translate(x + (w - subW) / 2f, top + cap + 2.5f);
			pose.scale(0.7f, 0.7f);
			ctx.text(sub, 0, 0, Colors.mix(ctx.mutedColor(), ctx.fade(pressedText.argb()), p));
			pose.popMatrix();
		}
	}

	public static int defaultPressed() {
		return Theme.TEXT_PRIMARY;
	}
}
