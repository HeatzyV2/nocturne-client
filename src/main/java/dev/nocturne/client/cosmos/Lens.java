package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.nocturne.client.core.Nocturne;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.OptionalInt;

/** The full-screen pass that bends the picture around a black hole or a shock wave ({@code cosmos_lens.fsh}). */
final class Lens {
	static final int MAX = 4;
	private static final int BYTES = 64 * 2 + 16 * (5 * MAX + 1);
	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/cosmos_lens"))
			.withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/cosmos_lens"))
			.withSampler("SceneSampler")
			.withSampler("DepthSampler")
			.withUniform("NocturneLens", UniformType.UNIFORM_BUFFER)
			.build();

	/** {@code wave}: a shock wave, otherwise a black hole. {@code thickness}: of the wave, in blocks. */
	record Spot(Vec3 at, float radius, boolean wave, float strength, float seconds, float thickness, Vector3f axis, int hot, int cold) {
	}

	private static final ByteBuffer DATA = ByteBuffer.allocateDirect(BYTES).order(ByteOrder.nativeOrder());
	private static TextureTarget swap;
	private static GpuBuffer uniforms;
	private static boolean broken;

	private Lens() {
	}

	/** Compiled ahead of the first kill. */
	static boolean usable() {
		if (!broken && !RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid()) {
			broken = true;
			Nocturne.LOG.warn("The lens shader did not compile on this graphics card: executions go without it");
		}
		return !broken;
	}

	static void render(List<Spot> spots, Vec3 camera, Matrix4f view, Matrix4f projection) {
		if (spots.isEmpty() || !usable()) return;
		RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
		if (target.getDepthTextureView() == null || target.width <= 0 || target.height <= 0) return;
		try {
			if (swap == null || swap.width != target.width || swap.height != target.height) {
				close();
				swap = new TextureTarget("Nocturne cosmos lens", target.width, target.height, false);
				uniforms = RenderSystem.getDevice().createBuffer(() -> "Nocturne cosmos lens uniforms", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, BYTES);
			}
			int count = Math.min(MAX, spots.size());
			DATA.clear();
			projection.get(0, DATA);
			new Matrix4f(projection).invert().get(64, DATA);
			for (int i = 0; i < count; i++) {
				Spot s = spots.get(i);
				Vector3f at = view.transformPosition(s.at.subtract(camera).toVector3f());
				Vector3f axis = view.transformDirection(new Vector3f(s.axis)).normalize();
				put(0, i, at.x, at.y, at.z, s.radius);
				put(1, i, s.wave ? 1 : 0, s.strength, s.seconds, s.thickness);
				put(2, i, axis.x, axis.y, axis.z, 0);
				put(3, i, (s.hot >> 16 & 255) / 255f, (s.hot >> 8 & 255) / 255f, (s.hot & 255) / 255f, 1);
				put(4, i, (s.cold >> 16 & 255) / 255f, (s.cold >> 8 & 255) / 255f, (s.cold & 255) / 255f, 1);
			}
			put(5, 0, count, 0, 0, 0);
			DATA.position(0).limit(BYTES);
			CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
			encoder.writeToBuffer(uniforms.slice(), DATA);
			try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne cosmos lens", swap.getColorTextureView(), OptionalInt.empty())) {
				pass.setPipeline(PIPELINE);
				pass.setUniform("NocturneLens", uniforms);
				pass.bindTexture("SceneSampler", target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
				pass.bindTexture("DepthSampler", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				pass.draw(0, 3);
			}
			encoder.copyTextureToTexture(swap.getColorTexture(), target.getColorTexture(), 0, 0, 0, 0, 0, target.width, target.height);
		} catch (RuntimeException e) {
			close();
			broken = true;
			Nocturne.LOG.error("The lens pass failed; executions go without it until the next start", e);
		}
	}

	private static void put(int block, int index, float x, float y, float z, float w) {
		int at = 128 + (block * MAX + index) * 16;
		DATA.putFloat(at, x).putFloat(at + 4, y).putFloat(at + 8, z).putFloat(at + 12, w);
	}

	static void close() {
		if (swap != null) swap.destroyBuffers();
		if (uniforms != null) uniforms.close();
		swap = null;
		uniforms = null;
	}
}
