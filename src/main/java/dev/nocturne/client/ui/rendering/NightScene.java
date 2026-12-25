package dev.nocturne.client.ui.rendering;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.screen.Voyage;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

/**
 * Nocturne's night landscape, drawn instead of the vanilla panorama outside a world. One shader pass
 * ({@code night_scene.fsh}) paints the sky, the mountains, the lake and the forest; fireflies, meteors and the moon go
 * on top. Every screen shares the same camera, so moving from one to the next never cuts the scene. Colours follow the
 * theme and the Appearance "ambient" settings. Expects to cover the whole screen.
 */
public final class NightScene {
	private static final int FIREFLY_COUNT = 46;
	private static final float[][] FLIES = new float[FIREFLY_COUNT][4];
	private static final long START = System.nanoTime();

	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(id("pipeline/night_scene"))
			.withVertexShader(id("core/night_scene"))
			.withFragmentShader(id("core/night_scene"))
			.withoutBlend()
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withVertexFormat(DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
			.build();
	static final RenderPipeline MOON_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
			.withLocation(id("pipeline/moon"))
			.withVertexShader(id("core/sdf_shape"))
			.withFragmentShader(id("core/moon"))
			.build();

	/** Camera shared by every screen: position around the landscape (1 = a full turn) and hue shift of the lights. */
	private static float pan, hue;
	/** Where the moon was last drawn, in screen heights: screens without a moon of their own ease it back to rest. */
	private static final Anim MOON_X = new Anim(0, 4), MOON_Y = new Anim(0.17f, 5), MOON_R = new Anim(0.055f, 5);
	/** Zoom left over from the last dive of the main menu, and when it started to settle. */
	private static float landingZoom;
	private static long landedAt;
	private static Boolean supported;

	static {
		long seed = 0x6E6F637475726E65L;
		for (float[] f : FLIES) {
			f[0] = rand(seed = next(seed));
			f[1] = rand(seed = next(seed));
			f[2] = 0.4f + rand(seed = next(seed));
			f[3] = rand(seed = next(seed)) * 6.2832f;
		}
	}

	private NightScene() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("nocturne", path);
	}

	private static long next(long s) {
		return s * 6364136223846793005L + 1442695040888963407L;
	}

	private static float rand(long s) {
		return (s >>> 40) / (float) (1L << 24);
	}

	public static float pan() {
		return pan;
	}

	/** Eases the moon back above the centre; returns how far it still is, in screen heights. */
	public static float drift() {
		return MOON_X.update(0f);
	}

	/** Hue shift that gives the lights the hue of {@code color}. */
	public static float hueTo(int color) {
		float d = Colors.toHsv(color)[0] - Colors.toHsv(base(true))[0];
		return d - (float) Math.floor(d + 0.5f);
	}

	/** Turns the camera: {@code turn} full turns around the landscape, with the lights' hue shifted by {@code shift}. */
	public static void look(float turn, float shift) {
		pan = turn;
		hue = shift;
	}

	/** The next screen opens with the camera still moving forward from {@code zoom}. */
	public static void land(float zoom) {
		landingZoom = zoom;
		landedAt = System.nanoTime();
	}

	/** Remembers where a screen drew the moon itself ({@code y} and {@code r} in screen heights). */
	public static void moonAt(float y, float r) {
		MOON_Y.snap(y);
		MOON_R.snap(r);
	}

	/**
	 * The landscape behind an ordinary screen.
	 *
	 * @param px, py pointer offset from the centre, as fractions of the size (-0.5..0.5), for parallax
	 */
	public static void draw(GuiGraphics g, float w, float h, float px, float py) {
		draw(g, w, h, px, py, 0f, 0f, 0.17f, 0.055f);
	}

	/** Same, settling with the camera at {@code zoom} and the moon at the given place (in screen heights, x from the centre). */
	public static void draw(GuiGraphics g, float w, float h, float px, float py, float zoom, float moonX, float moonY, float moonR) {
		float left = Math.max(0f, 1f - (System.nanoTime() - landedAt) / 700_000_000f);
		float x = MOON_X.update(moonX), y = MOON_Y.update(moonY), r = MOON_R.update(moonR);
		draw(g, w, h, px, py, zoom + (landingZoom - zoom) * left * left * left, x, y);
		moon(g, w / 2f + (x - px * 0.015f) * h, (y - py * 0.01f) * h, r * h, 1f, 0, 1f);
	}

	/** The landscape without its moon: only the light it sheds from there. */
	public static void draw(GuiGraphics g, float w, float h, float px, float py, float zoom, float moonX, float moonY) {
		Appearance ap = Nocturne.get().appearance();
		boolean full = !PerformanceMode.active();
		float strength = ap.ambient.value() ? Math.min(2f, ap.ambientIntensity.floatValue() * ap.ambientOpacity.floatValue()) : 0f;
		float seconds = (System.nanoTime() - START) / 1_000_000_000f;
		float time = ap.ambientAnimation.value() ? seconds : 0f;
		int a = light(false), b = light(true);
		float s = h / 400f;

		if (supported()) {
			g.guiRenderState.submitGuiElement(new Pass(new Matrix3x2f(g.pose()), w, h, time,
					Colors.withAlpha(a, strength / 2f), b & 0xFFFFFF,
					Math.round((full ? 1 : -1) * ap.ambientRadius.floatValue() * 1000), Math.round(moonY * 10000),
					(short) (int) Math.floor((pan + px * 0.012 - Math.floor(pan + px * 0.012)) * 65536), Math.round(zoom * 10000), moonX / 2f));
		} else {
			Render2D.gradientV(g, 0, 0, w, h, Colors.mix(Theme.OBSIDIAN, 0xFF000000, 0.55f), Colors.mix(Theme.OBSIDIAN, a, 0.22f));
		}
		drawShootingStar(g, w, h, s, seconds);
		if (full) drawFireflies(g, w, h, px, s, seconds, b);
		Voyage.leaving(g, w, h, moonX, moonY);
	}

	/** One of the two colours of the lights, shifted by the current mood. */
	public static int light(boolean second) {
		int c = base(second);
		if (hue == 0) return c;
		float[] hsv = Colors.toHsv(c);
		return Colors.fromHsv(hsv[0] + hue, hsv[1], hsv[2], 0xFF);
	}

	private static int base(boolean second) {
		Appearance ap = Nocturne.get().appearance();
		return switch (ap.ambientMode.value()) {
			case CUSTOM -> second ? Colors.mix(ap.ambientPrimary.argb(), 0xFFFFFFFF, 0.35f) : ap.ambientPrimary.argb();
			case TWO_COLOR -> second ? ap.ambientSecondary.argb() : ap.ambientPrimary.argb();
			default -> second ? Theme.accent2() : Theme.accent();
		};
	}

	private static boolean supported() {
		if (supported == null) {
			supported = RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid();
			if (!supported) Nocturne.LOG.warn("The night landscape shader does not work on this graphics card; showing a plain sky");
		}
		return supported;
	}

	/**
	 * A globe lit as a moon.
	 *
	 * @param lit how much of it is lit: 0 = new moon, 1 = full moon
	 * @param seed which moon (its craters); even ones are lit from the right, odd ones from the left
	 */
	public static void moon(GuiGraphics g, float cx, float cy, float r, float lit, int seed, float alpha) {
		if (r <= 0 || alpha <= 0) return;
		int tint = light(false);
		Render2D.glow(g, cx, cy, r * 3.4f, Colors.withAlpha(Colors.mix(tint, 0xFFFFFFFF, 0.5f), 0.26f * lit * alpha));
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(cx - r, cy - r);
		pose.scale(r * 2, r * 2);
		g.blit(MOON_PIPELINE, Render2D.WHITE, 0, 0, 2f * seed, 2f * Math.round(lit * 1000), 1, 1, 2, 2, 2, 2,
				Render2D.fade(Colors.withAlpha(tint, alpha)));
		pose.popMatrix();
	}

	/** The full-screen quad; the vertex attributes carry the parameters (see {@code night_scene.vsh}). */
	private record Pass(Matrix3x2f pose, float w, float h, float time, int color, int second, int radius, int moonY, int pan, int zoom, float moonX)
			implements GuiElementRenderState {
		@Override
		public void buildVertices(VertexConsumer out) {
			vertex(out, 0, 0);
			vertex(out, 0, h);
			vertex(out, w, h);
			vertex(out, w, 0);
		}

		private void vertex(VertexConsumer out, float x, float y) {
			out.addVertexWith2DPose(pose, x, y).setColor(color).setUv(time, second).setUv1(radius, moonY).setUv2(pan, zoom).setNormal(moonX, 0, 0);
		}

		@Override
		public RenderPipeline pipeline() {
			return PIPELINE;
		}

		@Override
		public TextureSetup textureSetup() {
			return TextureSetup.noTexture();
		}

		@Override
		public ScreenRectangle scissorArea() {
			return null;
		}

		@Override
		public ScreenRectangle bounds() {
			return new ScreenRectangle(0, 0, (int) Math.ceil(w), (int) Math.ceil(h)).transformMaxBounds(pose);
		}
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
		float tail = Math.min(head, len);
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(sx + dx * head, sy + dy * head);
		pose.rotate((float) Math.atan2(-dy, -dx));
		int white = Colors.withAlpha(0xFFFFFFFF, fade * 0.85f);
		Render2D.gradientH(g, 0, -0.5f * s, tail, 1f * s, white, 0x00FFFFFF);
		Render2D.gradientH(g, 0, -1.2f * s, tail * 0.45f, 2.4f * s, Colors.withAlpha(0xFFFFFFFF, fade * 0.25f), 0x00FFFFFF);
		pose.popMatrix();
		Render2D.glow(g, sx + dx * head, sy + dy * head, 9 * s, Colors.withAlpha(0xFFFFFFFF, fade * 0.5f));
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
