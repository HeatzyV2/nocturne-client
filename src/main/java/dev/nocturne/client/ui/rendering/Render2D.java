package dev.nocturne.client.ui.rendering;

import dev.nocturne.client.ui.theme.Colors;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;

/**
 * 2D primitives for Nocturne's interface, built on Minecraft's GUI render state.
 *
 * <p><b>Pixel grid.</b> Straight edges are snapped to physical screen pixels through the current pose, so a
 * rectangle's edges are always crisp and a hairline is always exactly one pixel, at any GUI scale, interface scale
 * or window size. Snapping only applies when the pose has no rotation.</p>
 *
 * <p><b>Curves.</b> Discs, rings and rounded corners are drawn by {@link #SDF_PIPELINE}, whose fragment shader
 * computes coverage from the exact distance to the edge. That gives one pixel of anti-aliasing at any size,
 * where a minified texture without mipmaps would alias. Corner radii are rounded to whole pixels so corners meet
 * the straight edges without seams.</p>
 */
public final class Render2D {
	public static final Identifier GLOW = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/glow.png");
	/** The original logo; {@link #logo} draws the pre-scaled copy closest to the size on screen. */
	public static final Identifier LOGO = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/logo.png");
	static final Identifier WHITE = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/white.png");
	private static final int[] LOGO_SIZES = {16, 24, 32, 48, 64, 96, 128, 192, 256};
	private static final Identifier[] LOGOS = new Identifier[LOGO_SIZES.length];

	/** Analytic anti-aliased circles (see {@code assets/nocturne/shaders/core/sdf_shape.fsh}). */
	public static final RenderPipeline SDF_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/sdf_shape"))
			.withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/sdf_shape"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/sdf_shape"))
			.build();

	private static final int TEX = 256;

	static {
		for (int i = 0; i < LOGO_SIZES.length; i++) {
			LOGOS[i] = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/logo_" + LOGO_SIZES[i] + ".png");
		}
	}

	/** Opacity applied to everything drawn through Render2D and Text (screen and page transitions). */
	private static float alpha = 1f;

	private Render2D() {
	}

	// ------------------------------------------------------------------ opacity

	/** Multiplies the current opacity by {@code factor}; returns the previous value for {@link #setAlpha}. */
	public static float pushAlpha(float factor) {
		float previous = alpha;
		alpha *= Math.max(0f, Math.min(1f, factor));
		return previous;
	}

	public static void setAlpha(float value) {
		alpha = value;
	}

	/** Applies the current opacity to an ARGB colour. */
	public static int fade(int color) {
		if (alpha >= 1f) return color;
		int a = Math.round((color >>> 24) * alpha);
		return (a << 24) | (color & 0xFFFFFF);
	}

	// ------------------------------------------------------------------ pixel grid

	private static double guiScale() {
		return Minecraft.getInstance().getWindow().getGuiScale();
	}

	private static boolean axisAligned(Matrix3x2f m) {
		return m.m01() == 0f && m.m10() == 0f && m.m00() != 0f && m.m11() != 0f;
	}

	/** Physical pixels per local unit horizontally under the current pose. */
	public static float pixelsPerUnit(GuiGraphics g) {
		return (float) (Math.abs(g.pose().m00()) * guiScale());
	}

	/** One physical pixel, in local units. */
	public static float pixel(GuiGraphics g) {
		float ppu = pixelsPerUnit(g);
		return ppu > 0 ? 1f / ppu : 1f;
	}

	/** Moves a local x coordinate onto the nearest physical pixel boundary. */
	public static float snapX(GuiGraphics g, float x) {
		Matrix3x2f m = g.pose();
		if (!axisAligned(m)) return x;
		double s = guiScale();
		double phys = (m.m00() * x + m.m20()) * s;
		return (float) ((Math.round(phys) / s - m.m20()) / m.m00());
	}

	/** Moves a local y coordinate onto the nearest physical pixel boundary. */
	public static float snapY(GuiGraphics g, float y) {
		Matrix3x2f m = g.pose();
		if (!axisAligned(m)) return y;
		double s = guiScale();
		double phys = (m.m11() * y + m.m21()) * s;
		return (float) ((Math.round(phys) / s - m.m21()) / m.m11());
	}

	/** Rounds a length to whole physical pixels (at least one pixel when {@code length > 0}). */
	private static float snapLength(GuiGraphics g, float length) {
		if (length <= 0) return 0;
		float ppu = pixelsPerUnit(g);
		if (ppu <= 0) return length;
		return Math.max(1, Math.round(length * ppu)) / ppu;
	}

	// ------------------------------------------------------------------ rectangles

	private static void fillRaw(GuiGraphics g, float x, float y, float w, float h, int color) {
		if (w <= 0 || h <= 0) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(w, h);
		g.fill(0, 0, 1, 1, fade(color));
		pose.popMatrix();
	}

	public static void rect(GuiGraphics g, float x, float y, float w, float h, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		float x0 = snapX(g, x), y0 = snapY(g, y);
		float x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		float px = pixel(g);
		if (x1 - x0 < px * 0.5f) x1 = x0 + px;
		if (y1 - y0 < px * 0.5f) y1 = y0 + px;
		fillRaw(g, x0, y0, x1 - x0, y1 - y0, color);
	}

	/** Vertical gradient, top colour to bottom colour. */
	public static void gradientV(GuiGraphics g, float x, float y, float w, float h, int top, int bottom) {
		if (w <= 0 || h <= 0) return;
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x0, y0);
		pose.scale((x1 - x0) / 64f, (y1 - y0) / 64f);
		g.fillGradient(0, 0, 64, 64, fade(top), fade(bottom));
		pose.popMatrix();
	}

	/** Horizontal gradient, left colour to right colour. */
	public static void gradientH(GuiGraphics g, float x, float y, float w, float h, int left, int right) {
		if (w <= 0 || h <= 0) return;
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x0, y1);
		pose.rotate((float) (-Math.PI / 2));
		pose.scale((y1 - y0) / 64f, (x1 - x0) / 64f);
		g.fillGradient(0, 0, 64, 64, fade(left), fade(right));
		pose.popMatrix();
	}

	public static void roundRect(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
		roundRect(g, x, y, w, h, radius, radius, radius, radius, color);
	}

	/** A rounded rectangle with only the left corners rounded. */
	public static void roundRectLeft(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
		roundRect(g, x, y, w, h, radius, 0, radius, 0, color);
	}

	/** Rounded rectangle with a radius per corner (top-left, top-right, bottom-left, bottom-right). */
	public static void roundRect(GuiGraphics g, float x, float y, float w, float h, float tl, float tr, float bl, float br, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		float sw = x1 - x0, sh = y1 - y0;
		if (sw <= 0 || sh <= 0) return;
		float max = Math.min(sw, sh) / 2f;
		float rTL = radius(g, tl, max), rTR = radius(g, tr, max), rBL = radius(g, bl, max), rBR = radius(g, br, max);
		if (rTL + rTR + rBL + rBR == 0) {
			fillRaw(g, x0, y0, sw, sh, color);
			return;
		}
		Quads q = Quads.shapes(g, 11);
		if (rTL > 0) q.corner(x0, y0, rTL, 0, 0, 0, color);
		if (rTR > 0) q.corner(x1 - rTR, y0, rTR, 1, 0, 0, color);
		if (rBL > 0) q.corner(x0, y1 - rBL, rBL, 0, 1, 0, color);
		if (rBR > 0) q.corner(x1 - rBR, y1 - rBR, rBR, 1, 1, 0, color);
		// Three bands: top (between the top corners), middle, bottom (between the bottom corners).
		float top = Math.max(rTL, rTR), bottom = Math.max(rBL, rBR);
		q.fill(x0 + rTL, y0, sw - rTL - rTR, top, color);
		if (rTL < top) q.fill(x0, y0 + rTL, rTL, top - rTL, color);
		if (rTR < top) q.fill(x1 - rTR, y0 + rTR, rTR, top - rTR, color);
		q.fill(x0, y0 + top, sw, sh - top - bottom, color);
		q.fill(x0 + rBL, y1 - bottom, sw - rBL - rBR, bottom, color);
		if (rBL < bottom) q.fill(x0, y1 - bottom, rBL, bottom - rBL, color);
		if (rBR < bottom) q.fill(x1 - rBR, y1 - bottom, rBR, bottom - rBR, color);
		q.submit();
	}

	private static float radius(GuiGraphics g, float r, float max) {
		if (r <= 0) return 0;
		float ppu = pixelsPerUnit(g);
		float snapped = ppu > 0 ? Math.round(Math.min(r, max) * ppu) / ppu : Math.min(r, max);
		return Math.min(snapped, max);
	}

	/**
	 * A rounded rectangle with a border. The fill must be opaque for the border to read correctly: the border is
	 * drawn underneath and covered by the inset fill. {@code borderWidth} is rounded to whole pixels (minimum one).
	 */
	public static void roundRectBordered(GuiGraphics g, float x, float y, float w, float h, float radius, int fill, int border, float borderWidth) {
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		float b = snapLength(g, borderWidth);
		roundRect(g, x0, y0, x1 - x0, y1 - y0, radius, border);
		roundRect(g, x0 + b, y0 + b, x1 - x0 - 2 * b, y1 - y0 - 2 * b, Math.max(0, radius - b), fill);
	}

	/** Frosted-glass card: translucent surface, a lit top edge and a faint white rim. */
	public static void glassCard(GuiGraphics g, float x, float y, float w, float h, float radius) {
		roundRect(g, x, y, w, h, radius, dev.nocturne.client.ui.theme.Colors.withAlpha(dev.nocturne.client.ui.theme.Theme.SURFACE, 0.72f));
		hline(g, x + radius, y, w - radius * 2, 0x10FFFFFF);
		roundOutline(g, x, y, w, h, radius, 0x14FFFFFF);
	}

	/** Section rule: a hairline lit by the accent on the left, fading out to the right. */
	public static void sectionRule(GuiGraphics g, float x, float y, float w) {
		gradientH(g, x, y, w, 1, dev.nocturne.client.ui.theme.Colors.withAlpha(dev.nocturne.client.ui.theme.Theme.accent(), 0.40f), 0x0AFFFFFF);
	}

	/** A one-pixel border around a rounded rectangle, with a transparent interior. */
	public static void roundOutline(GuiGraphics g, float x, float y, float w, float h, float radius, int color) {
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		float sw = x1 - x0, sh = y1 - y0;
		float r = radius(g, radius, Math.min(sw, sh) / 2f);
		float px = pixel(g);
		if (r <= 0) {
			outline(g, x0, y0, sw, sh, px, color);
			return;
		}
		int k = ringParam(r, px);
		Quads q = Quads.shapes(g, 8);
		q.corner(x0, y0, r, 0, 0, k, color);
		q.corner(x1 - r, y0, r, 1, 0, k, color);
		q.corner(x0, y1 - r, r, 0, 1, k, color);
		q.corner(x1 - r, y1 - r, r, 1, 1, k, color);
		q.fill(x0 + r, y0, sw - 2 * r, px, color);
		q.fill(x0 + r, y1 - px, sw - 2 * r, px, color);
		q.fill(x0, y0 + r, px, sh - 2 * r, color);
		q.fill(x1 - px, y0 + r, px, sh - 2 * r, color);
		q.submit();
	}

	// ------------------------------------------------------------------ circles

	/** Inner radius of a ring as the shader's integer parameter (thousandths of the outer radius). */
	private static int ringParam(float radius, float thickness) {
		if (radius <= 0) return 0;
		return Math.max(0, Math.min(999, Math.round((1f - thickness / radius) * 1000f)));
	}

	public static void circle(GuiGraphics g, float cx, float cy, float radius, int color) {
		disc(g, cx, cy, radius, 0, color);
	}

	/** A ring whose stroke is an eighth of its radius (at least one pixel). */
	public static void ring(GuiGraphics g, float cx, float cy, float radius, int color) {
		ring(g, cx, cy, radius, Math.max(pixel(g), radius * 0.125f), color);
	}

	public static void ring(GuiGraphics g, float cx, float cy, float radius, float thickness, int color) {
		int k = ringParam(radius, thickness);
		disc(g, cx, cy, radius, k == 0 ? 1 : k, color);
	}

	private static void disc(GuiGraphics g, float cx, float cy, float radius, int k, int color) {
		if (radius <= 0 || (color >>> 24) == 0) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(cx - radius, cy - radius);
		pose.scale(radius * 2, radius * 2);
		g.blit(SDF_PIPELINE, WHITE, 0, 0, 0f, 2f * k, 1, 1, 2, 2, 2, 2, fade(color));
		pose.popMatrix();
	}

	private static final RenderPipeline PLANET_PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/planet"))
			.withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/sdf_shape"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/planet"))
			.build();

	/** A turning planet and its air. {@code look} is described in {@code planet.fsh}; {@code turn}: 65536 = one day. */
	public static void planet(GuiGraphics g, float cx, float cy, float radius, int seed, int look, int turn) {
		if (radius <= 0) return;
		// The gas giant and the hologram need room for their rings; planet.fsh has the same numbers.
		int kind = look & 15;
		float half = radius * (kind == 7 || kind == 10 ? 2f : 1.25f);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(cx - half, cy - half);
		pose.scale(half * 2, half * 2);
		g.blit(PLANET_PIPELINE, WHITE, 0, 0, 2f * seed, 2f * look, 1, 1, 2, 2, 2, 2, fade(0xFF000000 | (turn & 0xFFFF) << 8));
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ images

	/** Soft radial light, for the rare place a light source is the subject (never as decoration). */
	public static void glow(GuiGraphics g, float cx, float cy, float radius, int color) {
		textured(g, GLOW, cx - radius, cy - radius, radius * 2, radius * 2, color);
	}

	/** Elliptical soft light (nebulae, aurora ribbons, fog). */
	public static void glow(GuiGraphics g, float cx, float cy, float rx, float ry, int color) {
		textured(g, GLOW, cx - rx, cy - ry, rx * 2, ry * 2, color);
	}

	/** Draws the logo from the pre-scaled copy nearest above its on-screen size, on whole pixels. */
	public static void logo(GuiGraphics g, float x, float y, float size, int color) {
		float x0 = snapX(g, x), y0 = snapY(g, y);
		float s = snapLength(g, size);
		float physical = s * pixelsPerUnit(g);
		Identifier texture = LOGO;
		for (int i = 0; i < LOGO_SIZES.length; i++) {
			if (LOGO_SIZES[i] >= physical - 0.5f) {
				texture = LOGOS[i];
				break;
			}
		}
		textured(g, texture, x0, y0, s, s, color);
	}

	public static void image(GuiGraphics g, Identifier texture, float x, float y, float w, float h, int color) {
		if (texture == LOGO && Math.abs(w - h) < 0.01f) {
			logo(g, x, y, w, color);
			return;
		}
		textured(g, texture, x, y, w, h, color);
	}

	/** What still water shows of a picture standing above it; without a {@code texture}, of a plain sheet of {@code color}. */
	public static void reflection(GuiGraphics g, Identifier texture, float x, float y, float w, float h, int color) {
		int strips = 40;
		float depth = h * 0.62f, time = System.nanoTime() / 1_000_000L % 3_600_000L / 1000f;
		Quads quads = Quads.picture(g, texture == null ? WHITE : texture, strips);
		for (int i = 0; i < strips; i++) {
			float t = i / (float) strips, end = (i + 1) / (float) strips;
			float shift = (float) (Math.sin(time * 1.7 + t * 21) + 0.6 * Math.sin(time * 2.6 - t * 47)) * w * 0.012f * (0.3f + t);
			float v = 1 - t * 0.8f, v1 = 1 - end * 0.8f;
			quads.add(x + shift, y + depth * t, w, depth / strips, 0, v, 1, v1, Colors.fade(color, (1 - t) * (1 - t)));
		}
		quads.submit();
	}

	private static void textured(GuiGraphics g, Identifier texture, float x, float y, float w, float h, int color) {
		if (w <= 0 || h <= 0) return;
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		pose.scale(w / TEX, h / TEX);
		g.blit(RenderPipelines.GUI_TEXTURED, texture, 0, 0, 0f, 0f, TEX, TEX, TEX, TEX, TEX, TEX, fade(color));
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ lines

	/** One-pixel horizontal line. */
	public static void hline(GuiGraphics g, float x, float y, float w, int color) {
		float x0 = snapX(g, x), x1 = snapX(g, x + w), y0 = snapY(g, y);
		fillRaw(g, x0, y0, x1 - x0, pixel(g), color);
	}

	/** One-pixel vertical line. */
	public static void vline(GuiGraphics g, float x, float y, float h, int color) {
		float x0 = snapX(g, x), y0 = snapY(g, y), y1 = snapY(g, y + h);
		fillRaw(g, x0, y0, pixel(g), y1 - y0, color);
	}

	/** Rectangular outline of thickness {@code t} (rounded to whole pixels). */
	public static void outline(GuiGraphics g, float x, float y, float w, float h, float t, int color) {
		float x0 = snapX(g, x), y0 = snapY(g, y), x1 = snapX(g, x + w), y1 = snapY(g, y + h);
		float s = snapLength(g, t);
		fillRaw(g, x0, y0, x1 - x0, s, color);
		fillRaw(g, x0, y1 - s, x1 - x0, s, color);
		fillRaw(g, x0, y0 + s, s, y1 - y0 - 2 * s, color);
		fillRaw(g, x1 - s, y0 + s, s, y1 - y0 - 2 * s, color);
	}

	/** Keyboard focus indicator: a crisp ring two pixels outside a rounded control. */
	public static void focusRing(GuiGraphics g, float x, float y, float w, float h, float radius, int accent) {
		float gap = 2 * pixel(g);
		int ring = (0xB3 << 24) | (accent & 0xFFFFFF);
		roundOutline(g, x - gap, y - gap, w + 2 * gap, h + 2 * gap, radius + gap, ring);
		roundOutline(g, x - gap - pixel(g), y - gap - pixel(g), w + 2 * gap + 2 * pixel(g), h + 2 * gap + 2 * pixel(g), radius + gap + pixel(g), (0x40 << 24) | (accent & 0xFFFFFF));
	}

	// ------------------------------------------------------------------ clipping

	/** Scissor in the current pose's coordinates. */
	public static void clip(GuiGraphics g, float x, float y, float w, float h) {
		g.enableScissor((int) Math.floor(x), (int) Math.floor(y), (int) Math.ceil(x + w), (int) Math.ceil(y + h));
	}

	public static void unclip(GuiGraphics g) {
		g.disableScissor();
	}
}
