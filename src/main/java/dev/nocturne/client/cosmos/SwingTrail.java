package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** The thin ribbon a weapon leaves behind its tip while it swings. One per hand on screen. */
final class SwingTrail {
	private static final float LIFE = 0.20f;
	private static final int MAX = 40;

	private record Sample(Vector3f root, Vector3f tip, long at) {
	}

	private static final Map<Integer, ArrayDeque<Sample>> TRAILS = new HashMap<>();

	private SwingTrail() {
	}

	/**
	 * {@code pose}: the item in the hand, relative to the camera. In first person the ribbon is kept relative to the
	 * view, so that turning does not tear it; around other players it stays where the blade passed.
	 */
	static void draw(int entity, boolean firstPerson, boolean swinging, PoseStack.Pose pose, OrderedSubmitNodeCollector out, CosmosWorld world) {
		long now = System.nanoTime();
		ArrayDeque<Sample> samples = TRAILS.computeIfAbsent(firstPerson ? -entity - 1 : entity, k -> new ArrayDeque<>());
		samples.removeIf(s -> now - s.at > LIFE * 1e9);
		var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
		Quaternionf turn = new Quaternionf(camera.rotation());
		Vector3f eye = firstPerson ? new Vector3f() : camera.position().toVector3f();
		if (swinging) {
			Matrix4f m = pose.pose();
			Vector3f root = m.transformPosition(new Vector3f(0.50f, 0.50f, 0.5f)), tip = m.transformPosition(new Vector3f(0.97f, 0.97f, 0.5f));
			if (firstPerson) {
				Quaternionf back = turn.conjugate(new Quaternionf());
				back.transform(root);
				back.transform(tip);
			} else {
				root.add(eye);
				tip.add(eye);
			}
			Sample last = samples.peekLast();
			if (last == null || last.tip.distanceSquared(tip) > 1e-5f) samples.addLast(new Sample(root, tip, now));
			while (samples.size() > MAX) samples.removeFirst();
		}
		if (samples.size() < 3) return;
		Sample[] points = samples.toArray(Sample[]::new);
		int color = world.color;
		float band = world.ordinal();
		out.submitCustomGeometry(new PoseStack(), CosmicMatter.TRAIL, (last, c) -> {
			for (int i = 1; i < points.length; i++) {
				Sample a = points[i - 1], b = points[i];
				float ua = 1 - (now - a.at) / (LIFE * 1e9f), ub = 1 - (now - b.at) / (LIFE * 1e9f);
				Vector3f[] corners = {a.root, a.tip, b.tip, b.root};
				for (int k = 0; k < 4; k++) {
					Vector3f p = new Vector3f(corners[k]);
					if (firstPerson) turn.transform(p);
					else p.sub(eye);
					c.addVertex(p.x, p.y, p.z).setUv(k < 2 ? ua : ub, band + (k == 1 || k == 2 ? 0.999f : 0.001f)).setColor(color);
				}
			}
		});
	}

	/** Forgets the hands that are no longer on screen. */
	static void tidy() {
		long now = System.nanoTime();
		for (Iterator<ArrayDeque<Sample>> it = TRAILS.values().iterator(); it.hasNext(); ) {
			Sample last = it.next().peekLast();
			if (last == null || now - last.at > 1_000_000_000L) it.remove();
		}
	}
}
