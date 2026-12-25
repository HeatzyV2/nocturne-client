package dev.nocturne.client.ui.rendering;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;

import java.util.Arrays;

/**
 * Several textured rectangles submitted as one GUI element, drawn in the order they were added. Minecraft sorts every
 * element into a layer, so a few big elements cost far less than hundreds of small ones.
 */
final class Quads implements GuiElementRenderState {
	/** Per rectangle: x0, y0, x1, y1, u0, v0, u1, v1. */
	private static final int STRIDE = 8;

	private final GuiGraphics g;
	private final RenderPipeline pipeline;
	private final TextureSetup texture;
	private final Matrix3x2f pose;
	private final ScreenRectangle scissor;
	private float[] data;
	private int[] colors;
	private int count;
	private float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
	private ScreenRectangle bounds;

	private Quads(GuiGraphics g, RenderPipeline pipeline, Identifier texture, int capacity) {
		AbstractTexture t = Minecraft.getInstance().getTextureManager().getTexture(texture);
		this.g = g;
		this.pipeline = pipeline;
		this.texture = TextureSetup.singleTexture(t.getTextureView(), t.getSampler());
		this.pose = new Matrix3x2f(g.pose());
		this.scissor = g.scissorStack.peek();
		this.data = new float[capacity * STRIDE];
		this.colors = new int[capacity];
	}

	/** Discs, rings, rounded corners and plain rectangles. */
	static Quads shapes(GuiGraphics g, int capacity) {
		return new Quads(g, Render2D.SDF_PIPELINE, Render2D.WHITE, capacity);
	}

	/** Soft lights. */
	static Quads glows(GuiGraphics g, int capacity) {
		return new Quads(g, RenderPipelines.GUI_TEXTURED, Render2D.GLOW, capacity);
	}

	/** Pieces of a picture. */
	static Quads picture(GuiGraphics g, Identifier texture, int capacity) {
		return new Quads(g, RenderPipelines.GUI_TEXTURED, texture, capacity);
	}

	void add(float x, float y, float w, float h, float u0, float v0, float u1, float v1, int color) {
		color = Render2D.fade(color);
		if (w <= 0 || h <= 0 || (color >>> 24) == 0) return;
		if (count == colors.length) {
			colors = Arrays.copyOf(colors, count * 2);
			data = Arrays.copyOf(data, count * 2 * STRIDE);
		}
		int i = count * STRIDE;
		data[i] = x;
		data[i + 1] = y;
		data[i + 2] = x + w;
		data[i + 3] = y + h;
		data[i + 4] = u0;
		data[i + 5] = v0;
		data[i + 6] = u1;
		data[i + 7] = v1;
		colors[count++] = color;
		left = Math.min(left, x);
		top = Math.min(top, y);
		right = Math.max(right, x + w);
		bottom = Math.max(bottom, y + h);
	}

	/** An ellipse of the glow texture, or a disc with {@link #shapes}. */
	void round(float cx, float cy, float rx, float ry, int color) {
		add(cx - rx, cy - ry, rx * 2, ry * 2, 0, 0, 1, 1, color);
	}

	/** A quarter of a disc ({@code k} = 0) or ring; {@code qx, qy} select the quadrant (0 = left/top). */
	void corner(float x, float y, float r, int qx, int qy, int k, int color) {
		float u = qx * 0.5f, v = k + qy * 0.5f;
		add(x, y, r, r, u, v, u + 0.5f, v + 0.5f, color);
	}

	/** A plain rectangle: every pixel samples the centre of a disc, which the shader fills completely. */
	void fill(float x, float y, float w, float h, int color) {
		add(x, y, w, h, 0.5f, 0.5f, 0.5f, 0.5f, color);
	}

	void submit() {
		if (count == 0) return;
		int x = (int) Math.floor(left), y = (int) Math.floor(top);
		ScreenRectangle area = new ScreenRectangle(x, y, (int) Math.ceil(right) - x, (int) Math.ceil(bottom) - y).transformMaxBounds(pose);
		bounds = scissor != null ? scissor.intersection(area) : area;
		g.guiRenderState.submitGuiElement(this);
	}

	@Override
	public void buildVertices(VertexConsumer out) {
		for (int q = 0; q < count; q++) {
			int i = q * STRIDE, color = colors[q];
			out.addVertexWith2DPose(pose, data[i], data[i + 1]).setUv(data[i + 4], data[i + 5]).setColor(color);
			out.addVertexWith2DPose(pose, data[i], data[i + 3]).setUv(data[i + 4], data[i + 7]).setColor(color);
			out.addVertexWith2DPose(pose, data[i + 2], data[i + 3]).setUv(data[i + 6], data[i + 7]).setColor(color);
			out.addVertexWith2DPose(pose, data[i + 2], data[i + 1]).setUv(data[i + 6], data[i + 5]).setColor(color);
		}
	}

	@Override
	public RenderPipeline pipeline() {
		return pipeline;
	}

	@Override
	public TextureSetup textureSetup() {
		return texture;
	}

	@Override
	public ScreenRectangle scissorArea() {
		return scissor;
	}

	@Override
	public ScreenRectangle bounds() {
		return bounds;
	}
}
