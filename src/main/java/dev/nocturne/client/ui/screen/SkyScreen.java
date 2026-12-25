package dev.nocturne.client.ui.screen;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** What the server list and the world list share: heading, footer, inputs and the dive into the landscape. */
abstract class SkyScreen extends NocturneScreen {
	protected static final float PAD = 28;
	private static final float DIVE_SECONDS = 0.42f;
	protected static final int BAD = 0xFFFF7A8A;

	protected final Anim uiIn = new Anim(0, 4.5f);
	private final Anim parallaxX = new Anim(0, 3), parallaxY = new Anim(0, 3);
	protected final float panStart = NightScene.pan();
	/** When the dive into the chosen entry began; 0 while there is none. */
	protected long diveStart;
	private final IconButton back = new IconButton(Icons.CHEVRON_LEFT, () -> Lang.t("nocturne.accounts.back"), this::onClose);

	protected SkyScreen(Component title, Screen parent) {
		super(title, parent);
		openAnim.snap(1);
	}

	protected static float smooth(float t) {
		t = Math.max(0, Math.min(1, t));
		return t * t * (3 - 2 * t);
	}

	protected float dive() {
		if (diveStart == 0) return 0;
		float t = Math.min(1f, (System.nanoTime() - diveStart) / 1_000_000_000f / DIVE_SECONDS);
		return t * t;
	}

	protected float px() {
		return parallaxX.update((float) (mouseX / Math.max(1, viewW) - 0.5));
	}

	protected float py() {
		return parallaxY.update((float) (mouseY / Math.max(1, viewH) - 0.5));
	}

	/** Back button, title and a line below it; returns the top of the row for the buttons on the right. */
	protected float renderHeading(GuiGraphics g, String title, String line) {
		float y = PAD - 4;
		back.bounds(PAD, y, 24, 24);
		Render2D.circle(g, PAD + 12, y + 12, 12, Colors.withAlpha(0xFF0A0A18, 0.55f));
		Render2D.ring(g, PAD + 12, y + 12, 12, Render2D.pixel(g), Colors.withAlpha(0xFFFFFFFF, 0.28f));
		draw(g, back);
		Text.icon(g, Icons.CHEVRON_LEFT, FontRole.ICONS, PAD + 11.5f, y + 12, 0xFFFFFFFF);
		Text.draw(g, title, FontRole.TITLE, PAD + 34, y + 1, 0xFFFFFFFF);
		Text.draw(g, line, FontRole.SMALL, PAD + 34, y + 17, 0xFFC3C4D4);
		return y;
	}

	protected void renderFoot(GuiGraphics g, String hint, VanillaLink vanilla) {
		float foot = viewH - PAD + 8;
		Text.draw(g, hint, FontRole.SMALL, PAD, foot, 0xFFC3C4D4);
		float w = Text.width(Lang.t("nocturne.servers.vanilla"), FontRole.SMALL) + 16;
		vanilla.bounds(viewW - PAD - w + 8, foot - 6, w, 17);
		draw(g, vanilla);
	}

	/** Nocturne's own font covers Latin letters; other names use Minecraft's, which has every script. */
	protected static void drawName(GuiGraphics g, String text, FontRole role, float x, float y, float maxWidth, boolean centered) {
		var font = Minecraft.getInstance().font;
		if (text.chars().allMatch(c -> c < 0x250)) {
			String shown = Text.ellipsize(text, role, maxWidth);
			Text.draw(g, shown, role, centered ? x - Text.width(shown, role) / 2 : x, y, 0xFFFFFFFF);
			return;
		}
		float s = Text.capHeight(role) / 7f;
		String shown = font.plainSubstrByWidth(text, (int) (maxWidth / s));
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(centered ? x - font.width(shown) * s / 2 : x, y);
		pose.scale(s, s);
		g.drawString(font, shown, 0, 0, Render2D.fade(0xFFFFFFFF), false);
		pose.popMatrix();
	}

	/** Draws a button, clickable only while its group is the one in use. */
	protected void place(GuiGraphics g, Widget widget, boolean live) {
		if (live) draw(g, widget);
		else widget.render(g, -1, -1);
	}

	protected void input(GuiGraphics g, TextField field, String label, float x, float y, float w, boolean live, boolean wrong) {
		int light = wrong ? BAD : NightScene.light(true);
		boolean on = field.isFocused();
		Text.draw(g, label, FontRole.SMALL, x + 2, y, wrong ? BAD : 0xFFC3C4D4);
		if (on) Render2D.glow(g, x + w / 2, y + 26, w * 0.6f, 30, Colors.withAlpha(light, 0.18f));
		Render2D.roundRect(g, x, y + 11, w, 30, 10, Colors.withAlpha(0xFF0A0A18, 0.66f));
		Render2D.roundOutline(g, x, y + 11, w, 30, 10, Colors.withAlpha(on || wrong ? light : 0xFFFFFFFF, on || wrong ? 0.95f : 0.18f));
		field.bounds(x + 12, y + 11, w - 24, 30);
		place(g, field, live);
	}

	static float mainHue(NativeImage image) {
		double r = 0, gr = 0, b = 0, sum = 0;
		for (int y = 0; y < image.getHeight(); y += 4) {
			for (int x = 0; x < image.getWidth(); x += 4) {
				int c = image.getPixel(x, y);
				float[] hsv = Colors.toHsv(c);
				double weight = hsv[1] * hsv[1] * hsv[2] * (c >>> 24);
				r += weight * (c >> 16 & 255);
				gr += weight * (c >> 8 & 255);
				b += weight * (c & 255);
				sum += weight;
			}
		}
		// Grey icons say nothing about a colour.
		if (sum < 256 * 255 * 0.03) return 0.05f;
		return NightScene.hueTo(0xFF000000 | (int) (r / sum) << 16 | (int) (gr / sum) << 8 | (int) (b / sum));
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** The way back to Minecraft's own list, for mods that add buttons to it. */
	protected static final class VanillaLink extends Widget {
		private final Runnable open;

		VanillaLink(Runnable open) {
			this.open = open;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			Text.drawMiddle(g, Lang.t("nocturne.servers.vanilla"), FontRole.SMALL, x + 8, y, h, Colors.mix(0xFFC3C4D4, 0xFFFFFFFF, hoverAmount(mx, my)));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !contains(mx, my)) return false;
			open.run();
			return true;
		}
	}
}
