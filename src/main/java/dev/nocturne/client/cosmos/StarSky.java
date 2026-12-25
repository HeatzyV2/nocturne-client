package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.util.UUID;

/** Your constellation in the real sky, in the south-west: about sixty quads, drawn at night. */
final class StarSky {
	private static final float YAW = 52, PITCH = 40, WIDTH = 25, DISTANCE = 100;

	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/cosmos_star"))
			.withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/cosmos_sky"))
			.withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/cosmos_star"))
			.withBlend(BlendFunction.LIGHTNING)
			.withDepthWrite(false)
			.withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS)
			.build();

	private static UUID owner;
	private static Constellation.Shape shape;
	private static boolean broken;

	private StarSky() {
	}

	/** {@code visible}: 1 in a clear night, 0 by day. */
	static void render(CosmosWorld world, float visible) {
		if (broken || visible < 0.02f) return;
		try {
			if (!RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid()) {
				broken = true;
				return;
			}
			UUID me = Minecraft.getInstance().getUser().getProfileId();
			if (!me.equals(owner)) {
				owner = me;
				shape = Constellation.shape(me);
			}
			Constellation own = Constellation.get();
			int lit = own.lit();
			Vector3f centre = GiantSky.direction(YAW, PITCH), right = new Vector3f(centre).cross(0, 1, 0).normalize(), up = new Vector3f(right).cross(centre);
			float spread = (float) Math.tan(Math.toRadians(WIDTH));
			Vector3f[] at = new Vector3f[Constellation.COUNT];
			for (int i = 0; i < at.length; i++) at[i] = new Vector3f(centre).fma(shape.x()[i] * spread, right).fma(shape.y()[i] * spread, up).normalize(DISTANCE);
			double t = System.nanoTime() / 1e9;
			GiantSky.pass(PIPELINE, Minecraft.getInstance().getMainRenderTarget(), true, new Matrix4f(RenderSystem.getModelViewMatrix()), new Vector4f(1, 1, 1, visible), v -> {
				for (int i = 1; i < at.length; i++) {
					int from = shape.from()[i];
					if ((lit >> i & 1) == 1 && (lit >> from & 1) == 1) line(v, at[from], at[i], 0.34f, Colors.withAlpha(world.light, 0.55f + 0.45f * Math.max(own.flare(i), own.flare(from))));
				}
				for (int i = 0; i < at.length; i++) {
					boolean on = (lit >> i & 1) == 1;
					float twinkle = 0.82f + 0.18f * (float) Math.sin(t * (1.1 + 0.13 * i) + i * 2.4);
					// The ones still to light are there, faint.
					float size = on ? (3.0f + 1.3f * i / at.length) * (1 + 2.5f * own.flare(i)) : 1.1f;
					star(v, at[i], size, Colors.withAlpha(on ? Colors.mix(world.light, 0xFFFFFFFF, 0.35f) : 0xFFB8C4E8, on ? twinkle : 0.42f * twinkle));
				}
			}, p -> {
			});
		} catch (RuntimeException e) {
			broken = true;
			Nocturne.LOG.error("The constellation failed; it stays off until the next start", e);
		}
	}

	private static void star(BufferBuilder v, Vector3f at, float half, int color) {
		Vector3f right = new Vector3f(at).cross(0, 1, 0).normalize(half), up = new Vector3f(right).cross(at).normalize(half);
		v.addVertex(at.x - right.x - up.x, at.y - right.y - up.y, at.z - right.z - up.z).setUv(-1, -1).setColor(color);
		v.addVertex(at.x + right.x - up.x, at.y + right.y - up.y, at.z + right.z - up.z).setUv(1, -1).setColor(color);
		v.addVertex(at.x + right.x + up.x, at.y + right.y + up.y, at.z + right.z + up.z).setUv(1, 1).setColor(color);
		v.addVertex(at.x - right.x + up.x, at.y - right.y + up.y, at.z - right.z + up.z).setUv(-1, 1).setColor(color);
	}

	private static void line(BufferBuilder v, Vector3f a, Vector3f b, float half, int color) {
		Vector3f side = new Vector3f(a).cross(b).normalize(half);
		v.addVertex(a.x - side.x, a.y - side.y, a.z - side.z).setUv(2, -1).setColor(color);
		v.addVertex(b.x - side.x, b.y - side.y, b.z - side.z).setUv(3, -1).setColor(color);
		v.addVertex(b.x + side.x, b.y + side.y, b.z + side.z).setUv(3, 1).setColor(color);
		v.addVertex(a.x + side.x, a.y + side.y, a.z + side.z).setUv(2, 1).setColor(color);
	}
}
