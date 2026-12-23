package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.OptionalInt;

/**
 * Reflections: flat ground reflects the scene like wet stone or polished floor. A full-screen pass over the
 * finished world (before the hand is drawn) ray-marches the depth buffer, see {@code shaders/core/reflections.fsh}.
 * Only what is on screen can be reflected; rays leaving the screen fade to the fog colour.
 */
public final class ReflectionsModule extends Module {
	private static final int UNIFORM_BYTES = 64 * 3 + 16 * 4;
	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/reflections"))
			.withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/reflections"))
			.withSampler("SceneSampler")
			.withSampler("DepthSampler")
			.withUniform("NocturneReflections", UniformType.UNIFORM_BUFFER)
			.build();

	private final NumberSetting strength = settings.number("strength", 0.55, 0.1, 1.0, 0.05);
	private final NumberSetting ripples = settings.number("ripples", 0.5, 0.0, 1.0, 0.05);
	private final NumberSetting distance = settings.number("distance", 64, 16, 160, 8);

	private final ByteBuffer data = ByteBuffer.allocateDirect(UNIFORM_BYTES).order(ByteOrder.nativeOrder());
	private TextureTarget swap;
	private GpuBuffer uniforms;
	private long retryAt;
	private final long start = System.nanoTime();

	public ReflectionsModule() {
		super("reflections", ModuleCategory.VISUAL, Icons.DROPLETS, false);
	}

	@Override
	protected void onDisable() {
		close();
	}

	/** Called at the end of LevelRenderer.renderLevel with its view (rotation) and projection matrices. */
	public void render(Camera camera, Matrix4f view, Matrix4f projection, Vector4f fogColor) {
		if (!isEnabled() || PerformanceMode.active() || System.nanoTime() < retryAt) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		try {
			RenderTarget target = mc.getMainRenderTarget();
			if (target.getDepthTextureView() == null || target.width <= 0 || target.height <= 0) return;
			if (!RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid()) {
				Nocturne.LOG.warn("Reflections shader did not compile; module disabled");
				setEnabled(false);
				return;
			}
			if (swap == null || swap.width != target.width || swap.height != target.height) {
				close();
				swap = new TextureTarget("Nocturne reflections", target.width, target.height, false);
				uniforms = RenderSystem.getDevice().createBuffer(() -> "Nocturne reflections uniforms",
						GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, UNIFORM_BYTES);
			}
			Matrix4f invView = new Matrix4f(view).invert();
			Vector3f up = view.transformDirection(new Vector3f(0, 1, 0)).normalize();
			Vec3 pos = camera.position();
			float time = (float) ((System.nanoTime() - start) / 1e9 % 3600.0);
			float rain = mc.level.getRainLevel(1.0f);

			data.clear();
			projection.get(0, data);
			new Matrix4f(projection).invert().get(64, data);
			invView.get(128, data);
			data.position(192);
			data.putFloat(up.x).putFloat(up.y).putFloat(up.z).putFloat(0);
			data.putFloat(target.width).putFloat(target.height).putFloat(strength.floatValue()).putFloat(time);
			data.putFloat((float) (pos.x % 512.0)).putFloat((float) (pos.y % 512.0)).putFloat((float) (pos.z % 512.0))
					.putFloat(ripples.floatValue() * (1 + rain * 1.5f));
			data.putFloat(fogColor.x).putFloat(fogColor.y).putFloat(fogColor.z).putFloat(distance.floatValue());
			data.flip();

			CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
			encoder.writeToBuffer(uniforms.slice(), data);
			try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne reflections", swap.getColorTextureView(), OptionalInt.empty())) {
				pass.setPipeline(PIPELINE);
				pass.setUniform("NocturneReflections", uniforms);
				pass.bindTexture("SceneSampler", target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
				pass.bindTexture("DepthSampler", target.getDepthTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
				pass.draw(0, 3);
			}
			encoder.copyTextureToTexture(swap.getColorTexture(), target.getColorTexture(), 0, 0, 0, 0, 0, target.width, target.height);
		} catch (RuntimeException e) {
			close();
			retryAt = System.nanoTime() + 5_000_000_000L;
			Nocturne.LOG.error("Reflections pass failed; retrying in 5 s", e);
		}
	}

	private void close() {
		if (swap != null) {
			swap.destroyBuffers();
			swap = null;
		}
		if (uniforms != null) {
			uniforms.close();
			uniforms = null;
		}
	}
}
