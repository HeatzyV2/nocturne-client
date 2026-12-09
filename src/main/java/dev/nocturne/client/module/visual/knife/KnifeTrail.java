package dev.nocturne.client.module.visual.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;

/** A fading ribbon behind the blade tip while the knife moves. */
final class KnifeTrail {
	private record Sample(Vector3f tip, Vector3f root, long at) {
	}

	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne", "textures/knife-trail.png");
	private static final ArrayDeque<Sample> SAMPLES = new ArrayDeque<>();
	private static int tipPart = -1, tipVertex;
	private static KnifeEngine.Mesh[] cached;
	private static long last;

	private KnifeTrail() {
	}

	static void clear() {
		SAMPLES.clear();
		tipPart = -1;
		cached = null;
	}

	static void submit(PoseStack stack, SubmitNodeCollector collector, KnifeEngine.Mesh[] meshes, Matrix4f[] pose, Matrix4f base, Matrix4f hand,
			boolean active, int rgb, float lifeSeconds) {
		long now = System.nanoTime();
		long life = (long) (lifeSeconds * 1e9);
		SAMPLES.removeIf(p -> now - p.at > life);
		if (cached != meshes) {
			clear();
			cached = meshes;
			float far = -1;
			Vector3f grip = hand.getTranslation(new Vector3f());
			for (int part = 0; part < meshes.length; part++) {
				float[] d = meshes[part].data();
				for (int v = 0; v < meshes[part].count(); v++) {
					Vector3f p = pose[part].transformPosition(new Vector3f(d[v * 8], d[v * 8 + 1], d[v * 8 + 2]));
					float dist = p.distanceSquared(grip);
					if (dist > far) {
						far = dist;
						tipPart = part;
						tipVertex = v;
					}
				}
			}
		}
		if (active && tipPart >= 0 && now - last > 5_000_000) {
			last = now;
			float[] d = meshes[tipPart].data();
			int i = tipVertex * 8;
			Vector3f tip = new Matrix4f(base).mul(pose[tipPart]).transformPosition(new Vector3f(d[i], d[i + 1], d[i + 2]));
			Vector3f grip = new Matrix4f(base).mul(hand).getTranslation(new Vector3f());
			SAMPLES.add(new Sample(tip, new Vector3f(grip).lerp(tip, .55f), now));
			while (SAMPLES.size() > 28) SAMPLES.removeFirst();
		}
		if (SAMPLES.size() < 2) return;
		Sample[] points = SAMPLES.toArray(Sample[]::new);
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		collector.submitCustomGeometry(stack, RenderTypes.entityTranslucent(TEXTURE), (transform, v) -> {
			for (int j = 1; j < points.length; j++) {
				Sample a = points[j - 1], c = points[j];
				Vector3f[] ps = {a.root, a.tip, c.tip, c.root};
				for (int k = 0; k < 4; k++) {
					Vector3f p = transform.pose().transformPosition(new Vector3f(ps[k]));
					float fade = (float) Math.max(0, 1 - (now - (k < 2 ? a.at : c.at)) / (double) life);
					v.addVertex(p.x, p.y, p.z).setUv(k == 0 || k == 3 ? 0 : 1, k < 2 ? 0 : 1).setColor(r, g, b, (int) (fade * 140))
							.setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 0, 1);
				}
			}
		});
	}
}
