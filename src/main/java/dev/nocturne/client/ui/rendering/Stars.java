package dev.nocturne.client.ui.rendering;

import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Random;

/** Dust of stars and soft lines of light. */
public final class Stars {
	private static final int DUST = 90;
	private static final float[][] SKY = new float[DUST][];

	static {
		Random random = new Random(7);
		for (int i = 0; i < DUST; i++) SKY[i] = new float[]{random.nextFloat(), random.nextFloat(), random.nextFloat(), random.nextFloat() * 6.28f};
	}

	private Stars() {
	}

	/** Faint stars that drift with the pointer, nearer ones more. */
	public static void dust(GuiGraphics g, float w, float h, float px, float py) {
		double t = System.nanoTime() / 1e9;
		Quads discs = Quads.shapes(g, DUST);
		for (float[] s : SKY) {
			float twinkle = 0.65f + 0.35f * (float) Math.sin(t * (0.6 + s[2]) + s[3]);
			float r = 0.35f + 0.55f * s[2];
			discs.round(s[0] * w - px * 22 * s[2], s[1] * h - py * 22 * s[2], r, r, Colors.withAlpha(0xFFFFFFFF, (0.12f + 0.38f * s[2]) * twinkle));
		}
		discs.submit();
	}

	/** A line of light, soft on both sides and at its ends. */
	public static void link(GuiGraphics g, float x0, float y0, float x1, float y1, float thickness, int color) {
		float length = (float) Math.hypot(x1 - x0, y1 - y0);
		if (length < 1) return;
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate((x0 + x1) / 2, (y0 + y1) / 2);
		pose.rotate((float) Math.atan2(y1 - y0, x1 - x0));
		Render2D.glow(g, 0, 0, length * 0.62f, thickness, color);
		pose.popMatrix();
	}
}
