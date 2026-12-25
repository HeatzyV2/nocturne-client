package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.ui.rendering.Render2D;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * The planet of the menu in the real sky, filling half of the northern horizon, with two moons around it and a
 * second planet that rises in the south at night.
 *
 * <p>The planet shader is far too heavy to run on half the screen every frame. The planet is drawn into a texture
 * instead, a few rows per frame, and the sky only shows that texture: the cost per frame stays the same small amount
 * whatever the screen. The light version draws the planet once, and nothing else.</p>
 */
public final class GiantSky {
	/** One turn of the planet, and the time between two pictures of it. */
	private static final double DAY_SECONDS = 1800, PICTURE_SECONDS = 1;
	private static final float RADIUS = 27, DISTANCE = 100;

	private static final RenderPipeline GLOBE = RenderPipeline.builder()
			.withLocation(id("pipeline/cosmos_globe"))
			.withVertexShader(id("core/cosmos_globe"))
			.withFragmentShader(id("core/planet"))
			.withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
			.withSampler("Sampler0")
			// Written premultiplied, so that the filtered edges have no dark line.
			.withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ZERO, SourceFactor.ONE, DestFactor.ZERO))
			.withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
			.build();
	private static final RenderPipeline SKY = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(id("pipeline/cosmos_sky"))
			.withVertexShader(id("core/cosmos_sky"))
			.withFragmentShader(id("core/cosmos_sky"))
			.withSampler("Sampler0")
			.withSampler("Sampler1")
			.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
			.build();

	/** A picture of a planet, drawn a few rows at a time. */
	private static final class Picture {
		TextureTarget target;
		int row, turn;

		boolean ready() {
			return target != null && row >= target.height;
		}

		void begin(int size, double seconds) {
			if (target == null || target.width != size) {
				close();
				target = new TextureTarget("Nocturne planet", size, size, false);
			}
			RenderSystem.getDevice().createCommandEncoder().clearColorTexture(target.getColorTexture(), 0);
			row = 0;
			turn = (int) (seconds / DAY_SECONDS % 1 * 65536);
		}

		/** Draws up to {@code rows} more rows of the planet. */
		void draw(int kind, int seed, int rows) {
			if (target == null || ready()) return;
			int from = row, count = Math.min(rows, target.height - from);
			row += count;
			int color = 0xFF000000 | (turn & 0xFFFF) << 8;
			pass(GLOBE, target, false, new Matrix4f(), new Vector4f(1), c -> {
				c.addVertex(-1, -1, 0).setUv(seed, kind + 1).setColor(color);
				c.addVertex(1, -1, 0).setUv(seed + 1, kind + 1).setColor(color);
				c.addVertex(1, 1, 0).setUv(seed + 1, kind).setColor(color);
				c.addVertex(-1, 1, 0).setUv(seed, kind).setColor(color);
			}, p -> {
				p.enableScissor(0, from, target.width, count);
				AbstractTexture white = Minecraft.getInstance().getTextureManager().getTexture(id("textures/gui/white.png"));
				p.bindTexture("Sampler0", white.getTextureView(), white.getSampler());
			});
		}

		void close() {
			if (target != null) target.destroyBuffers();
			target = null;
			row = 0;
		}
	}

	private static Picture now = new Picture(), next = new Picture(), coming = new Picture();
	/** The planet of the night and the two moons: too small or too brief for their rotation to be seen. */
	private static final Picture[] SMALL = {new Picture(), new Picture(), new Picture()};
	private static CosmosWorld shown;
	private static boolean shownLight, broken;
	private static double pictureAt, shownAt, last, start;
	private static int count;

	private GiantSky() {
	}

	private static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath("nocturne", path);
	}

	/** Which planet rises at night: another world than the chosen one. */
	static CosmosWorld companion(CosmosWorld world) {
		return world == CosmosWorld.LAVA ? CosmosWorld.CRYSTAL : CosmosWorld.LAVA;
	}

	private static CosmosWorld moon(CosmosWorld world, int index) {
		CosmosWorld[] all = {CosmosWorld.OBSIDIAN, CosmosWorld.CRYSTAL, CosmosWorld.LAVA};
		int at = 0;
		for (CosmosWorld candidate : all) if (candidate != world && at++ == index) return candidate;
		return all[0];
	}

	/**
	 * Called in the sky pass, after the sun, the moon and the stars and before the world. {@code night}: 1 at midnight,
	 * -1 at noon; {@code day}: how bright the sky behind is, 0 to 1; {@code clear}: 0 in heavy rain.
	 */
	public static void render(CosmosWorld world, float size, boolean light, float night, float day, float clear) {
		if (broken) return;
		light |= PerformanceMode.active();
		try {
			if (!RenderSystem.getDevice().precompilePipeline(GLOBE).isValid() || !RenderSystem.getDevice().precompilePipeline(SKY).isValid()) {
				Nocturne.LOG.warn("The planet shaders did not compile on this graphics card: no giant sky");
				broken = true;
				return;
			}
			double seconds = System.nanoTime() / 1e9;
			paint(world, light, seconds);
			if (!now.ready()) return;
			float arrival = (float) Math.clamp((seconds - shownAt) / 1.5, 0, 1);
			float alpha = arrival * arrival * (3 - 2 * arrival) * (0.30f + 0.70f * clear);
			float blend = next.ready() ? (float) Math.clamp((seconds - pictureAt) / PICTURE_SECONDS, 0, 1) : 0;
			Vector4f look = new Vector4f(blend, day, 1, alpha);

			Vector3f giant = direction(180, 17);
			float radius = RADIUS * size;
			if (light) {
				quad(giant, radius, world.extent(), 0, now, now, look);
				return;
			}
			if (night > 0 && SMALL[0].ready()) {
				CosmosWorld other = companion(world);
				quad(direction(-38, 34 * night - 3), 9 * size, other.extent(), 0, SMALL[0], SMALL[0], new Vector4f(0, day, 1, alpha));
			}
			Vector3f right = new Vector3f(giant).cross(0, 1, 0).normalize(), up = new Vector3f(right).cross(giant);
			for (int pass = 0; pass < 2; pass++) {
				for (int i = 0; i < 2; i++) {
					if (!SMALL[1 + i].ready()) continue;
					// Two orbits in perspective: a moon goes behind the planet, then crosses in front of it.
					double angle = seconds / (i == 0 ? 210 : 330) * Math.PI * 2 + i * 2.4;
					float across = (float) Math.cos(angle) * (i == 0 ? 1.55f : 2.1f), depth = (float) Math.sin(angle);
					if (depth > 0 != (pass == 0)) continue;
					float spread = (float) Math.tan(Math.toRadians(radius));
					Vector3f at = new Vector3f(giant).fma(across * spread, right)
							.fma((across * 0.30f + depth * (i == 0 ? 0.20f : -0.28f) + 0.12f) * spread, up).normalize();
					quad(at, (i == 0 ? 2.6f : 1.7f) * size * (1 - 0.18f * depth), 1.25f, 0, SMALL[1 + i], SMALL[1 + i], new Vector4f(0, day, 1, alpha));
				}
				if (pass == 0) quad(giant, radius, world.extent(), 0, now, next.ready() ? next : now, look);
			}
		} catch (RuntimeException e) {
			broken = true;
			Nocturne.LOG.error("The giant sky failed; it stays off until the next start", e);
		}
	}

	/** From compass degrees (0 south, 180 north, as in F3) and height above the horizon. */
	static Vector3f direction(float yaw, float pitch) {
		double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
		return new Vector3f((float) (-Math.sin(y) * Math.cos(p)), (float) Math.sin(p), (float) (Math.cos(y) * Math.cos(p)));
	}

	/** Spreads the drawing of the planets over the frames. */
	private static void paint(CosmosWorld world, boolean light, double seconds) {
		if (world != shown || light != shownLight) {
			close();
			shown = world;
			shownLight = light;
			last = seconds;
		}
		int size = light ? 1024 : 2048;
		double elapsed = Math.clamp(seconds - last, 0, 0.1);
		last = seconds;
		int rows = Math.max(4, (int) Math.ceil(size * elapsed / PICTURE_SECONDS * 1.15));
		if (!now.ready()) {
			if (now.target == null) {
				start = seconds;
				count = 0;
				now.begin(size, start);
			}
			now.draw(world.kind, 11, rows * 2);
			if (now.ready()) {
				shownAt = pictureAt = seconds;
			}
			return;
		}
		if (light) return;
		for (int i = 0; i < SMALL.length; i++) {
			if (SMALL[i].ready()) continue;
			CosmosWorld small = i == 0 ? companion(world) : moon(world, i - 1);
			if (SMALL[i].target == null) SMALL[i].begin(i == 0 ? 768 : 256, 400 + 300 * i);
			SMALL[i].draw(small.kind, 17 + i, 24);
			return;
		}
		if (coming.target == null) coming.begin(size, start + ++count * PICTURE_SECONDS);
		if (coming.ready() && seconds - pictureAt >= PICTURE_SECONDS) {
			Picture old = next.ready() ? now : next;
			if (next.ready()) now = next;
			next = coming;
			coming = old;
			pictureAt = seconds;
			coming.begin(size, start + ++count * PICTURE_SECONDS);
		}
		coming.draw(world.kind, 11, rows);
	}

	/** Frees the textures: the sky is off, or another planet was chosen. */
	public static void close() {
		now.close();
		next.close();
		coming.close();
		for (Picture picture : SMALL) picture.close();
		shown = null;
	}

	private static void quad(Vector3f direction, float degrees, float extent, float roll, Picture a, Picture b, Vector4f look) {
		Vector3f right = new Vector3f(direction).cross(0, 1, 0).normalize(), up = new Vector3f(right).cross(direction);
		float half = (float) Math.tan(Math.toRadians(degrees)) * extent * DISTANCE;
		Vector3f c = new Vector3f(direction).mul(DISTANCE);
		right.mul(half);
		up.mul(half);
		pass(SKY, Minecraft.getInstance().getMainRenderTarget(), true, new Matrix4f(RenderSystem.getModelViewMatrix()), look, v -> {
			v.addVertex(c.x - right.x - up.x, c.y - right.y - up.y, c.z - right.z - up.z).setUv(0, 0).setColor(-1);
			v.addVertex(c.x + right.x - up.x, c.y + right.y - up.y, c.z + right.z - up.z).setUv(1, 0).setColor(-1);
			v.addVertex(c.x + right.x + up.x, c.y + right.y + up.y, c.z + right.z + up.z).setUv(1, 1).setColor(-1);
			v.addVertex(c.x - right.x + up.x, c.y - right.y + up.y, c.z - right.z + up.z).setUv(0, 1).setColor(-1);
		}, p -> {
			var sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
			p.bindTexture("Sampler0", a.target.getColorTextureView(), sampler);
			p.bindTexture("Sampler1", b.target.getColorTextureView(), sampler);
		});
	}

	/** One draw of a few quads, outside of Minecraft's own batches. */
	static void pass(RenderPipeline pipeline, RenderTarget target, boolean depth, Matrix4f modelView, Vector4f color, Consumer<BufferBuilder> quads, Consumer<RenderPass> setup) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, pipeline.getVertexFormat());
		quads.accept(builder);
		try (MeshData mesh = builder.build()) {
			if (mesh == null) return;
			GpuBuffer vertices = pipeline.getVertexFormat().uploadImmediateVertexBuffer(mesh.vertexBuffer());
			RenderSystem.AutoStorageIndexBuffer sequence = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
			int count = mesh.drawState().indexCount();
			GpuBuffer indices = sequence.getBuffer(count);
			GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, color, new Vector3f(), new Matrix4f());
			try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Nocturne cosmos", target.getColorTextureView(),
					OptionalInt.empty(), depth ? target.getDepthTextureView() : null, OptionalDouble.empty())) {
				pass.setPipeline(pipeline);
				RenderSystem.bindDefaultUniforms(pass);
				pass.setUniform("DynamicTransforms", transforms);
				setup.accept(pass);
				pass.setVertexBuffer(0, vertices);
				pass.setIndexBuffer(indices, sequence.type());
				pass.drawIndexed(0, 0, count, 1);
			}
		}
	}
}
