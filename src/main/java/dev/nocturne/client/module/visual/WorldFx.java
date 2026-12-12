package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.ui.rendering.Render2D;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Shared world-space drawing for the light effects (jump circles, fireflies): additive soft glow quads. */
public final class WorldFx {
	private static final RenderPipeline GLOW_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/world_glow"))
			.withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
			.withFragmentShader(Identifier.withDefaultNamespace("core/position_tex_color"))
			.withSampler("Sampler0")
			.withBlend(BlendFunction.LIGHTNING)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
			.build();
	/** Soft round glow, additive, depth-tested against the world but never writing depth. */
	public static final RenderType GLOW = RenderType.create("nocturne_world_glow",
			RenderSetup.builder(GLOW_PIPELINE).withTexture("Sampler0", Render2D.GLOW).createRenderSetup());

	private static final RenderPipeline LIGHT_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/world_light"))
			.withVertexShader(Identifier.withDefaultNamespace("core/position_color"))
			.withFragmentShader(Identifier.withDefaultNamespace("core/position_color"))
			.withBlend(BlendFunction.LIGHTNING)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
			.build();
	/** Untextured additive light (rings), depth-tested, never writing depth. */
	public static final RenderType LIGHT = RenderType.create("nocturne_world_light", RenderSetup.builder(LIGHT_PIPELINE).createRenderSetup());

	private static final RenderPipeline SOLID_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/cosmetic_mesh"))
			.withVertexShader(Identifier.withDefaultNamespace("core/position_color"))
			.withFragmentShader(Identifier.withDefaultNamespace("core/position_color"))
			.withDepthWrite(true)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
			.build();
	static final RenderType COSMETIC_MESH = RenderType.create("nocturne_cosmetic_mesh", RenderSetup.builder(SOLID_PIPELINE).createRenderSetup());

	/** A soft horizontal ring: transparent at both borders, brightest at {@code peak} (0..1 across its width). */
	public static void ring(VertexConsumer c, Matrix4f m, float x, float y, float z, float radius, float width, int segments,
			int colorA, int colorB) {
		float inner = Math.max(0, radius - width), peak = radius - width * 0.3f;
		for (int i = 0; i < segments; i++) {
			double a0 = Math.PI * 2 * i / segments, a1 = Math.PI * 2 * (i + 1) / segments;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			int col0 = mixAround(colorA, colorB, i / (float) segments), col1 = mixAround(colorA, colorB, (i + 1) / (float) segments);
			int clear0 = col0 & 0x00FFFFFF, clear1 = col1 & 0x00FFFFFF;
			c.addVertex(m, x + c0 * inner, y, z + s0 * inner).setColor(clear0);
			c.addVertex(m, x + c1 * inner, y, z + s1 * inner).setColor(clear1);
			c.addVertex(m, x + c1 * peak, y, z + s1 * peak).setColor(col1);
			c.addVertex(m, x + c0 * peak, y, z + s0 * peak).setColor(col0);
			c.addVertex(m, x + c0 * peak, y, z + s0 * peak).setColor(col0);
			c.addVertex(m, x + c1 * peak, y, z + s1 * peak).setColor(col1);
			c.addVertex(m, x + c1 * radius, y, z + s1 * radius).setColor(clear1);
			c.addVertex(m, x + c0 * radius, y, z + s0 * radius).setColor(clear0);
		}
	}

	/** Goes A to B and back around the ring, so the gradient has no seam. */
	private static int mixAround(int a, int b, float t) {
		float k = 1 - Math.abs(t * 2 - 1);
		return dev.nocturne.client.ui.theme.Colors.mix(a, b, k);
	}

	private WorldFx() {
	}

	/** A camera-facing glow sprite centred on (x, y, z), camera-relative. {@code right}/{@code up} are camera axes. */
	public static void sprite(VertexConsumer c, Matrix4f m, float x, float y, float z, float size, Vector3f right, Vector3f up, int argb) {
		float rx = right.x * size, ry = right.y * size, rz = right.z * size;
		float ux = up.x * size, uy = up.y * size, uz = up.z * size;
		c.addVertex(m, x - rx - ux, y - ry - uy, z - rz - uz).setUv(0, 1).setColor(argb);
		c.addVertex(m, x + rx - ux, y + ry - uy, z + rz - uz).setUv(1, 1).setColor(argb);
		c.addVertex(m, x + rx + ux, y + ry + uy, z + rz + uz).setUv(1, 0).setColor(argb);
		c.addVertex(m, x - rx + ux, y - ry + uy, z - rz + uz).setUv(0, 0).setColor(argb);
	}

	/** A flat horizontal quad textured with the glow, centred on (x, y, z). */
	public static void flat(VertexConsumer c, Matrix4f m, float x, float y, float z, float size, int argb) {
		c.addVertex(m, x - size, y, z - size).setUv(0, 0).setColor(argb);
		c.addVertex(m, x - size, y, z + size).setUv(0, 1).setColor(argb);
		c.addVertex(m, x + size, y, z + size).setUv(1, 1).setColor(argb);
		c.addVertex(m, x + size, y, z - size).setUv(1, 0).setColor(argb);
	}
}
