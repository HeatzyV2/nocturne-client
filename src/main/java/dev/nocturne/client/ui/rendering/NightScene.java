package dev.nocturne.client.ui.rendering;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Nocturne's procedural night landscape, drawn instead of the vanilla panorama outside a world: sky gradient,
 * drifting nebulae, an aurora, three layers of stars, a moon, layered mountain ridges in haze, and fireflies.
 * Colours follow the theme and the Appearance "ambient" settings. Works in any coordinate space.
 */
public final class NightScene {
	private static final int STAR_COUNT = 240;
	private static final int FIREFLY_COUNT = 46;
	private static final float[][] STARS = new float[STAR_COUNT][4];
	private static final float[][] FLIES = new float[FIREFLY_COUNT][4];
	private static final long START = System.nanoTime();

	static {
		long seed = 0x6E6F637475726E65L;
		for (float[] s : STARS) {
			s[0] = rand(seed = next(seed));
			s[1] = (float) Math.pow(rand(seed = next(seed)), 1.35);
			s[2] = rand(seed = next(seed));
			s[3] = rand(seed = next(seed)) * 6.2832f;
		}
		for (float[] f : FLIES) {
			f[0] = rand(seed = next(seed));
			f[1] = rand(seed = next(seed));
			f[2] = 0.4f + rand(seed = next(seed));
			f[3] = rand(seed = next(seed)) * 6.2832f;
		}
	}

	private NightScene() {
	}

	private static long next(long s) {
		return s * 6364136223846793005L + 1442695040888963407L;
	}

	private static float rand(long s) {
		return (s >>> 40) / (float) (1L << 24);
	}

	/**
	 * @param px, py pointer offset from the centre, as fractions of the size (-0.5..0.5), for parallax
	 */
	public static void draw(GuiGraphics g, float w, float h, float px, float py) {
		Appearance ap = Nocturne.get().appearance();
		boolean ambient = ap.ambient.value();
		float intensity = ambient ? ap.ambientIntensity.floatValue() : 0f;
		float opacity = ap.ambientOpacity.floatValue();
		float radius = ap.ambientRadius.floatValue();
		float time = (System.nanoTime() - START) / 1_000_000_000f;
		float drift = ap.ambientAnimation.value() ? time : 0f;
		int c1, c2;
		switch (ap.ambientMode.value()) {
			case CUSTOM -> { c1 = ap.ambientPrimary.argb(); c2 = Colors.mix(c1, 0xFFFFFFFF, 0.35f); }
			case TWO_COLOR -> { c1 = ap.ambientPrimary.argb(); c2 = ap.ambientSecondary.argb(); }
			default -> { c1 = Theme.accent(); c2 = Theme.accent2(); }
		}
		float s = h / 400f;

		// Sky: near-black zenith to a theme-tinted horizon.
		int zenith = Colors.mix(Theme.OBSIDIAN, 0xFF000000, 0.55f);
		int horizon = Colors.mix(Colors.mix(Theme.OBSIDIAN, c1, 0.22f), 0xFF000000, 0.15f);
		Render2D.gradientV(g, 0, 0, w, h * 0.62f, zenith, horizon);
		Render2D.rect(g, 0, h * 0.62f, w, h * 0.38f + 1, horizon);

		// The big soft lights cover the screen many times over: too much for a weak graphics card.
		boolean lights = !dev.nocturne.client.core.PerformanceMode.active();

		// Nebulae: very large, slow, soft.
		float neb = 0.16f * intensity * opacity;
		if (lights) {
			Render2D.glow(g, w * (0.30f + 0.04f * (float) Math.sin(drift * 0.031)), h * 0.24f, w * 0.42f * radius, h * 0.34f * radius, Colors.withAlpha(c1, neb));
			Render2D.glow(g, w * (0.72f + 0.05f * (float) Math.cos(drift * 0.023)), h * 0.36f, w * 0.36f * radius, h * 0.28f * radius, Colors.withAlpha(c2, neb * 0.9f));
			Render2D.glow(g, w * 0.52f, h * (0.10f + 0.02f * (float) Math.sin(drift * 0.05)), w * 0.30f * radius, h * 0.18f * radius, Colors.withAlpha(Colors.mix(c1, c2, 0.5f), neb * 0.7f));
		}

		drawStars(g, w, h, px, py, s, time);
		drawShootingStar(g, w, h, s, time);
		drawMoon(g, w, h, px, py, s, c2);
		if (lights && intensity > 0) drawAurora(g, w, h, px, s, drift, c1, c2, intensity * opacity, radius);

		// Ridges, far to near, with haze between them.
		int far = Colors.mix(horizon, Colors.mix(Theme.OBSIDIAN, c1, 0.30f), 0.55f);
		int mid = Colors.mix(Theme.OBSIDIAN, c1, 0.12f);
		int near = Colors.mix(Theme.OBSIDIAN, 0xFF000000, 0.55f);
		ridge(g, w, h, px * 10 * s, 0.60f, 0.10f, 1.7f, 11, far);
		Render2D.glow(g, w * 0.5f, h * 0.70f, w * 0.75f, h * 0.10f, Colors.withAlpha(c1, 0.10f * Math.max(0.4f, intensity)));
		ridge(g, w, h, px * 22 * s, 0.70f, 0.085f, 2.6f, 23, mid);
		Render2D.glow(g, w * 0.4f, h * 0.80f, w * 0.8f, h * 0.08f, Colors.withAlpha(c2, 0.07f * Math.max(0.4f, intensity)));
		if (lights) drawFireflies(g, w, h, px, s, time, c2);
		ridge(g, w, h, px * 40 * s, 0.82f, 0.07f, 3.8f, 37, near);

		// Vignette.
		Render2D.gradientV(g, 0, 0, w, h * 0.18f, Colors.withAlpha(0xFF000000, 0.45f), 0);
		Render2D.gradientV(g, 0, h * 0.86f, w, h * 0.14f + 1, 0, Colors.withAlpha(0xFF000000, 0.55f));
		Render2D.gradientH(g, 0, 0, w * 0.12f, h, Colors.withAlpha(0xFF000000, 0.35f), 0);
		Render2D.gradientH(g, w * 0.88f, 0, w * 0.12f + 1, h, 0, Colors.withAlpha(0xFF000000, 0.35f));
	}

	private static void drawStars(GuiGraphics g, float w, float h, float px, float py, float s, float t) {
		Quads discs = Quads.shapes(g, STAR_COUNT), glows = Quads.glows(g, 32);
		for (float[] st : STARS) {
			float depth = st[2];
			float x = st[0] * w - px * 18 * s * depth;
			float y = st[1] * h * 0.70f - py * 10 * s * depth;
			float tw = 0.55f + 0.45f * (float) Math.sin(t * (0.7 + depth * 1.6) + st[3]);
			float r = (0.30f + depth * depth * 0.85f) * s;
			int color = depth > 0.85f ? Colors.mix(0xFFFFFFFF, Theme.accent2(), 0.25f) : 0xFFFFFFFF;
			discs.round(x, y, r, r, Colors.withAlpha(color, (0.25f + 0.6f * tw) * (0.35f + 0.65f * depth)));
			if (depth > 0.93f) glows.round(x, y, r * 7, r * 7, Colors.withAlpha(color, 0.18f * tw));
		}
		discs.submit();
		glows.submit();
	}

	/** One meteor every few seconds, at a deterministic place for each period. */
	private static void drawShootingStar(GuiGraphics g, float w, float h, float s, float t) {
		float period = 7.5f;
		int n = (int) (t / period);
		float local = (t - n * period) / 1.1f;
		if (local > 1f) return;
		long seed = next(next(0x51A7L + n * 7919L));
		float sx = w * (0.25f + 0.6f * rand(seed));
		float sy = h * (0.05f + 0.2f * rand(next(seed)));
		float len = 120 * s;
		float dx = -0.86f, dy = 0.5f;
		float head = local * len * 2.2f;
		float fade = local < 0.15f ? local / 0.15f : 1f - (local - 0.15f) / 0.85f;
		Quads trail = Quads.shapes(g, 24);
		for (int i = 0; i < 24; i++) {
			float k = i / 24f;
			float d = head - k * len;
			if (d < 0) continue;
			trail.round(sx + dx * d, sy + dy * d, (1.1f - k * 0.9f) * s, (1.1f - k * 0.9f) * s, Colors.withAlpha(0xFFFFFFFF, fade * (1 - k) * 0.85f));
		}
		trail.submit();
		Render2D.glow(g, sx + dx * head, sy + dy * head, 9 * s, Colors.withAlpha(0xFFFFFFFF, fade * 0.5f));
	}

	private static void drawMoon(GuiGraphics g, float w, float h, float px, float py, float s, int tint) {
		float cx = w * 0.47f - px * 6 * s, cy = h * 0.17f - py * 4 * s;
		float r = 22 * s;
		Render2D.glow(g, cx, cy, r * 9, Colors.withAlpha(Colors.mix(0xFFFFFFFF, tint, 0.4f), 0.10f));
		Render2D.glow(g, cx, cy, r * 3.2f, Colors.withAlpha(0xFFFFFFFF, 0.16f));
		Render2D.circle(g, cx, cy, r, 0xFFEDEBF6);
		// Shading and maria.
		Render2D.glow(g, cx + r * 0.45f, cy + r * 0.35f, r * 1.1f, Colors.withAlpha(0xFF7D7A99, 0.55f));
		Render2D.circle(g, cx - r * 0.32f, cy - r * 0.18f, r * 0.26f, 0x22545070);
		Render2D.circle(g, cx + r * 0.18f, cy + r * 0.30f, r * 0.18f, 0x22545070);
		Render2D.circle(g, cx + r * 0.36f, cy - r * 0.34f, r * 0.12f, 0x1E545070);
		Render2D.circle(g, cx - r * 0.10f, cy + r * 0.52f, r * 0.10f, 0x1A545070);
	}

	private static void drawAurora(GuiGraphics g, float w, float h, float px, float s, float t, int c1, int c2, float strength, float radius) {
		int steps = 70;
		Quads glows = Quads.glows(g, 4 * (steps + 1));
		for (int band = 0; band < 2; band++) {
			float base = h * (band == 0 ? 0.30f : 0.40f);
			float amp = h * (band == 0 ? 0.07f : 0.05f);
			float alpha = strength * (band == 0 ? 0.26f : 0.16f);
			for (int i = 0; i <= steps; i++) {
				float k = i / (float) steps;
				float x = k * w * 1.1f - w * 0.05f - px * 14 * s;
				float y = base + (float) Math.sin(k * 5.2 + t * 0.22 + band * 1.7) * amp
						+ (float) Math.sin(k * 11.0 - t * 0.15 + band) * amp * 0.35f;
				float curtain = 0.6f + 0.4f * (float) Math.sin(k * 23.0 + t * 0.6 + band * 2.1);
				int color = Colors.mix(c1, c2, (float) (0.5 + 0.5 * Math.sin(k * 3.1 + t * 0.1 + band)));
				float rx = w / steps * 2.4f;
				float ry = h * 0.11f * radius * curtain;
				// The curtain hangs upwards from its bright lower edge.
				glows.round(x, y - ry * 0.55f, rx, ry, Colors.withAlpha(color, alpha * curtain));
				glows.round(x, y, rx * 0.8f, ry * 0.25f, Colors.withAlpha(Colors.mix(color, 0xFFFFFFFF, 0.3f), alpha * 0.9f * curtain));
			}
		}
		glows.submit();
	}

	/** One baked ridge silhouette: a white alpha mask, tinted when drawn. */
	private record RidgeMask(Identifier id, float w, float h, float ppu) {
	}

	private static final Map<Integer, RidgeMask> RIDGES = new HashMap<>();

	/**
	 * A ridge line from summed sines, filled downwards. The crest is baked once into a mask texture (per size and
	 * pixel density): drawing it as hundreds of thin columns every frame cost most of the menu's frame time.
	 */
	private static void ridge(GuiGraphics g, float w, float h, float shift, float base, float amp, float freq, int seed, int color) {
		float ppu = Render2D.pixelsPerUnit(g);
		// The largest parallax shift any caller uses (40 * s * 0.5), plus a pixel.
		float margin = h / 400f * 20f + 1f;
		shift = Math.max(-margin, Math.min(margin, shift));
		float top = h * (base - amp) - 1f, bottom = h * (base + amp);
		RidgeMask mask = RIDGES.get(seed);
		if (mask == null || mask.w() != w || mask.h() != h || mask.ppu() != ppu) {
			mask = bakeRidge(w, h, ppu, margin, top, bottom, base, amp, freq, seed);
			if (mask == null) return;
			RIDGES.put(seed, mask);
		}
		Render2D.image(g, mask.id(), -margin - shift, top, w + 2 * margin, bottom - top, color);
		Render2D.rect(g, 0, bottom, w, h - bottom + 1, color);
	}

	private static RidgeMask bakeRidge(float w, float h, float ppu, float margin, float top, float bottom, float base, float amp, float freq, int seed) {
		if (ppu <= 0 || w <= 0 || h <= 0) return null;
		int pw = Math.min(8192, (int) Math.ceil((w + 2 * margin) * ppu));
		int ph = Math.min(4096, (int) Math.ceil((bottom - top) * ppu));
		if (pw <= 0 || ph <= 0) return null;
		float p1 = seed * 0.37f, p2 = seed * 1.13f, p3 = seed * 2.71f;
		NativeImage image = new NativeImage(pw, ph, true);
		for (int x = 0; x < pw; x++) {
			float u = (-margin + (x + 0.5f) * (w + 2 * margin) / pw) / w;
			double v = Math.sin(u * freq * 3.1 + p1) * 0.55
					+ Math.sin(u * freq * 7.3 + p2) * 0.28
					+ Math.abs(Math.sin(u * freq * 15.7 + p3)) * 0.17;
			float crest = (h * base - (float) v * h * amp - top) * ph / (bottom - top);
			for (int y = 0; y < ph; y++) {
				float coverage = Math.max(0f, Math.min(1f, y + 1 - crest)); // one pixel of anti-aliasing on the crest
				image.setPixel(x, y, Math.round(coverage * 255) << 24 | 0xFFFFFF);
			}
		}
		Identifier id = Identifier.fromNamespaceAndPath("nocturne", "dynamic/ridge_" + seed);
		// Registering under the same id closes the previous mask.
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
		return new RidgeMask(id, w, h, ppu);
	}

	private static void drawFireflies(GuiGraphics g, float w, float h, float px, float s, float t, int tint) {
		Quads glows = Quads.glows(g, FIREFLY_COUNT), discs = Quads.shapes(g, FIREFLY_COUNT);
		for (float[] f : FLIES) {
			float speed = f[2] * 0.012f;
			float life = (f[1] + t * speed) % 1f;
			float x = f[0] * w + (float) Math.sin(t * 0.6 * f[2] + f[3]) * 14 * s - px * 30 * s;
			float y = h * (0.98f - life * 0.42f);
			float flicker = 0.5f + 0.5f * (float) Math.sin(t * 2.3 * f[2] + f[3] * 3);
			float fade = Math.min(1f, Math.min(life * 5f, (1f - life) * 4f));
			float a = flicker * fade;
			int color = Colors.mix(tint, 0xFFFFF4C2, 0.55f);
			glows.round(x, y, 7 * s, 7 * s, Colors.withAlpha(color, 0.35f * a));
			discs.round(x, y, 0.75f * s, 0.75f * s, Colors.withAlpha(0xFFFFFFFF, 0.9f * a));
		}
		glows.submit();
		discs.submit();
	}
}
