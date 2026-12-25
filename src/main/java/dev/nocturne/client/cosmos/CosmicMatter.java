package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.mixin.RenderSetupAccessor;
import dev.nocturne.client.mixin.RenderTypeAccessor;
import dev.nocturne.client.mixin.TextureBindingAccessor;
import dev.nocturne.client.ui.rendering.Render2D;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** The matter of each planet, drawn on the silhouette of any texture (see {@code cosmos_matter.fsh}). */
public final class CosmicMatter {
	/** Bits of the blue channel. */
	static final int ITEM = 1, KEEP_GRIP = 2, SWORD = 4, BODY = 8;
	static final Identifier WHITE = id("textures/gui/white.png");

	private record Key(CosmosWorld world, Identifier texture, boolean layered) {
	}

	private static final Map<CosmosWorld, RenderPipeline> PIPELINES = new EnumMap<>(CosmosWorld.class);
	private static final Map<CosmosWorld, Boolean> USABLE = new EnumMap<>(CosmosWorld.class);
	private static final Map<Key, RenderType> TYPES = new HashMap<>();
	private static final RenderPipeline TRAIL_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(id("pipeline/cosmos_trail"))
			.withVertexShader(Identifier.withDefaultNamespace("core/position_tex_color"))
			.withFragmentShader(id("core/cosmos_trail"))
			.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
			.build();
	static final RenderType TRAIL = RenderType.create("nocturne_cosmos_trail", RenderSetup.builder(TRAIL_PIPELINE).createRenderSetup());

	/** The lights of an execution in full daylight. */
	static final RenderType DAY_GLOW = RenderType.create("nocturne_cosmos_day_glow", RenderSetup.builder(day("glow", "core/position_tex_color").withSampler("Sampler0")
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).build()).withTexture("Sampler0", Render2D.GLOW).createRenderSetup());
	static final RenderType DAY_LIGHT = RenderType.create("nocturne_cosmos_day_light", RenderSetup.builder(day("light", "core/position_color")
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).build()).createRenderSetup());

	private static RenderPipeline.Builder day(String name, String shader) {
		return RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET).withLocation(id("pipeline/cosmos_day_" + name))
				.withVertexShader(Identifier.withDefaultNamespace(shader)).withFragmentShader(Identifier.withDefaultNamespace(shader))
				.withBlend(BlendFunction.TRANSLUCENT).withDepthWrite(false).withCull(false);
	}

	static {
		for (CosmosWorld world : CosmosWorld.values()) {
			PIPELINES.put(world, RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
					.withLocation(id("pipeline/cosmos_matter_" + world.id()))
					.withVertexShader(id("core/cosmos_matter"))
					.withFragmentShader(id("core/cosmos_matter"))
					.withShaderDefine("WORLD", world.ordinal())
					.withSampler("Sampler0")
					.withSampler("Sampler2")
					.withCull(false)
					.withVertexFormat(DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS)
					.build());
		}
	}

	private CosmicMatter() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("nocturne", path);
	}

	/** Compiles the shader ahead of the first kill or swing; false when this graphics card refuses it. */
	public static boolean usable(CosmosWorld world) {
		Boolean known = USABLE.get(world);
		if (known == null) {
			known = RenderSystem.getDevice().precompilePipeline(PIPELINES.get(world)).isValid() && RenderSystem.getDevice().precompilePipeline(TRAIL_PIPELINE).isValid();
			if (!known) Nocturne.LOG.warn("The {} matter did not compile on this graphics card: items stay as they are", world.id());
			USABLE.put(world, known);
		}
		return known;
	}

	static RenderType type(CosmosWorld world, Identifier texture, boolean layered) {
		return TYPES.computeIfAbsent(new Key(world, texture, layered), k -> RenderType.create("nocturne_cosmos_" + k.world.id(),
				RenderSetup.builder(PIPELINES.get(k.world)).withTexture("Sampler0", k.texture).useLightmap()
						.setLayeringTransform(k.layered ? LayeringTransform.VIEW_OFFSET_Z_LAYERING : LayeringTransform.NO_LAYERING).createRenderSetup()));
	}

	/** The same silhouette in the matter of a planet; null for what is not a plain textured model (glints, text). */
	static RenderType like(CosmosWorld world, RenderType original) {
		if (original.format() != DefaultVertexFormat.NEW_ENTITY) return null;
		RenderSetupAccessor setup = (RenderSetupAccessor) (Object) ((RenderTypeAccessor) original).nocturne$setup();
		return setup.nocturne$textures().get("Sampler0") instanceof TextureBindingAccessor texture
				? type(world, texture.nocturne$location(), setup.nocturne$layering() != LayeringTransform.NO_LAYERING) : null;
	}

	/** What the shader is told, in the colour of the vertices: heat, last hit, flags and what is left, 0 to 1. */
	static int state(float heat, float hit, int flags, float left) {
		return Math.round(Math.clamp(left, 0, 1) * 255) << 24 | Math.round(Math.clamp(heat, 0, 1) * 255) << 16 | Math.round(Math.clamp(hit, 0, 1) * 255) << 8 | flags;
	}
}
