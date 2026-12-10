package dev.nocturne.client.module.visual.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.mixin.ModelPartCubesAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/**
 * The Lumen CS knife engine: CS2 source meshes animated by their original clips (draw, inspect, slashes, stab), held
 * by the player's real arm. Driven by {@link CsKnivesModule}; every frame the hand pass calls {@link #render}.
 */
final class KnifeEngine {
	record Mesh(int count, float[] data) {
	}

	private final CsKnivesModule module;
	private CsKnifeAsset asset;
	private Mesh[] meshes;
	private CsKnife loaded;
	private boolean failed;

	private KnifePlayback playback = new KnifePlayback();
	private long lastSerial = -1, transition;
	private Matrix4f[] pose, previousPose;
	private Matrix4f arm = new Matrix4f(), previousArm = new Matrix4f(), leftArm = new Matrix4f(), previousLeft = new Matrix4f();
	private boolean wasEligible, inspectHeld;
	private int inspectVariant, drawVariant, lastSlot = -1;

	KnifeEngine(CsKnivesModule module) {
		this.module = module;
	}

	// ---------------------------------------------------------------- loading

	private boolean ensure() {
		CsKnife knife = module.knife.value();
		if (knife == loaded) return asset != null && !failed;
		close();
		loaded = knife;
		try {
			asset = CsKnifeAsset.load(knife.asset);
			meshes = new Mesh[asset.parts.size()];
			for (int i = 0; i < meshes.length; i++) {
				CsKnifeAsset.Part part = asset.parts.get(i);
				ByteBuffer b = part.vertices().duplicate().order(ByteOrder.nativeOrder());
				float[] data = new float[part.count() * 8];
				for (int v = 0; v < part.count(); v++) {
					int offset = v * 8;
					for (int k = 0; k < 5; k++) data[offset + k] = b.getFloat();
					b.getInt();
					for (int k = 0; k < 3; k++) data[offset + 5 + k] = b.get() / 127f;
					b.get();
				}
				meshes[i] = new Mesh(part.count(), data);
			}
		} catch (Exception e) {
			failed = true;
			asset = null;
			meshes = null;
		}
		return asset != null;
	}

	void close() {
		KnifeTrail.clear();
		KnifeAudio.stop();
		asset = null;
		meshes = null;
		loaded = null;
		failed = false;
		wasEligible = false;
		pose = null;
		previousPose = null;
		lastSerial = -1;
		arm.identity();
		leftArm.identity();
		inspectHeld = false;
		playback = new KnifePlayback();
	}

	// ---------------------------------------------------------------- input

	private double speed() {
		return module.speed();
	}

	private double[] durations() {
		double[] d = new double[asset.clips.length];
		for (int i = 0; i < d.length; i++) d[i] = asset.clips[i].duration / speed();
		return d;
	}

	private int[] inspections() {
		return new int[]{1, asset.find("inspect2"), asset.find("inspect3")};
	}

	/** Starts the next inspection variant. */
	boolean inspect() {
		if (!module.eligible() || !ensure()) return false;
		int[] variants = inspections();
		int count = 1;
		while (count < variants.length && variants[count] >= 0) count++;
		playback.play(variants[Math.floorMod(inspectVariant++, count)], System.nanoTime());
		return true;
	}

	/** The inspect key went down (true) or up (false). Holding it keeps the butterfly flipping. */
	void inspectKey(boolean down) {
		if (!down) {
			inspectHeld = false;
			return;
		}
		if (Minecraft.getInstance().screen == null && inspect()) inspectHeld = true;
	}

	/** Left click slashes (alternating), right click stabs. */
	void attack(boolean heavy) {
		if (!module.eligible() || !ensure()) return;
		playback.attack(heavy, System.nanoTime(), durations());
		if (!module.sounds()) return;
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
				SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "cs.ui_swing")), 1, module.volume() * .55f));
	}

	/** Called every client tick: forgets the draw when the knife is put away and stops sounds out of game. */
	void tick() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null || !mc.isWindowActive()) inspectHeld = false;
		if (!module.eligible()) {
			if (wasEligible) KnifeAudio.stop();
			wasEligible = false;
			inspectHeld = false;
		}
	}

	// ---------------------------------------------------------------- rendering

	private Matrix4f base() {
		float side = Minecraft.getInstance().player.getMainArm() == HumanoidArm.LEFT ? -1 : 1;
		float y = loaded == CsKnife.BOWIE ? -.055f : -.045f;
		float z = loaded == CsKnife.BOWIE ? -.16f : loaded == CsKnife.KARAMBIT ? -.10f : -.13f;
		Matrix4f base = new Matrix4f().translation(.015f * side, y, z).scale(side, 1, 1);
		float scale = module.size();
		if (Math.abs(scale - 1) < 1e-3f) return base;
		// Grow around the hand, not around the camera: scaled around a point next to the eye the knife would get
		// bigger and farther away by the same amount and look exactly the same on screen.
		Vector3f hand = new Matrix4f(base).mul(arm).getTranslation(new Vector3f());
		return new Matrix4f().translation(hand).scale(scale).translate(-hand.x, -hand.y, -hand.z).mul(base);
	}

	private static Matrix4f blend(Matrix4f a, Matrix4f b, float p) {
		Vector3f pos = a.getTranslation(new Vector3f()).lerp(b.getTranslation(new Vector3f()), p);
		Vector3f scale = a.getScale(new Vector3f()).lerp(b.getScale(new Vector3f()), p);
		Quaternionf q = a.getUnnormalizedRotation(new Quaternionf()).slerp(b.getUnnormalizedRotation(new Quaternionf()), p);
		return new Matrix4f().translationRotateScale(pos, q, scale);
	}

	private void holdInspection(long now, double[] d) {
		int mode = playback.mode();
		if (!inspectHeld || loaded != CsKnife.BUTTERFLY || !asset.clips[mode].name.startsWith("inspect")) return;
		CsKnifeAsset.Clip c = asset.clips[mode];
		playback.skipInspectionHold(now, c.holdStart / speed(), c.holdEnd / speed());
		int[] variants = inspections();
		int index = 0;
		while (index < variants.length - 1 && variants[index] != mode) index++;
		int next = variants[(index + 1) % variants.length];
		if (next < 0) next = 1;
		playback.loopIfFinished(next, now, d);
	}

	/** Advances the clips and samples this frame's pose. Returns false when the knife cannot be drawn. */
	private boolean prepare(AbstractClientPlayer player) {
		if (!ensure()) return false;
		long now = System.nanoTime();
		int slot = player.getInventory().getSelectedSlot();
		if (!wasEligible || slot != lastSlot) {
			wasEligible = true;
			lastSlot = slot;
			int other = asset.find("deploy2");
			playback.play(other >= 0 && (drawVariant++ & 1) == 1 ? other : 2, now);
		}
		double[] d = durations();
		holdInspection(now, d);
		playback.advance(now, d);
		int mode = playback.mode();
		if (lastSerial != playback.serial()) {
			previousPose = pose;
			previousArm = new Matrix4f(arm);
			previousLeft = new Matrix4f(leftArm);
			transition = now;
			lastSerial = playback.serial();
		}
		CsKnifeAsset.Clip clip = asset.clips[mode];
		double t = playback.seconds(now, d, speed());
		KnifeAudio.frame(loaded, clip.name, playback.serial(), t, module.sounds(), module.volume());
		float mix = (float) Math.clamp((now - transition) / 80_000_000.0, 0, 1);
		mix = mix * mix * (3 - 2 * mix);
		boolean blending = previousPose != null && previousPose.length == meshes.length && mix < 1;
		leftArm = clip.leftArmMatrix(t);
		if (blending) leftArm = blend(previousLeft, leftArm, mix);
		arm = clip.handMatrix(t);
		if (blending) arm = blend(previousArm, arm, mix);
		Matrix4f[] next = new Matrix4f[meshes.length];
		for (int i = 0; i < next.length; i++) {
			next[i] = clip.matrix(i, t);
			if (blending) next[i] = blend(previousPose[i], next[i], mix);
		}
		pose = next;
		return true;
	}

	private boolean supportHand() {
		return asset != null && asset.clips[playback.mode()].hasLeftArm();
	}

	/** Places the vanilla arm model so that its fist sits where the clip puts the hand. */
	private static Matrix4f nativeArm(AvatarRenderer<AbstractClientPlayer> renderer, Matrix4f matrix, boolean left) {
		ModelPart part = left ? renderer.getModel().leftArm : renderer.getModel().rightArm;
		PartPose initial = part.getInitialPose();
		List<ModelPart.Cube> cubes = ((ModelPartCubesAccessor) (Object) part).nocturne$cubes();
		if (cubes.isEmpty()) return matrix;
		ModelPart.Cube cube = cubes.getFirst();
		Vector3f grip = NativeHandGrip.anchor(initial.x(), initial.y(), initial.z(), cube.minX, cube.maxX, cube.maxY, cube.minZ, cube.maxZ, left);
		return matrix.scale(.32f, .58f, .32f).translate(-grip.x, -grip.y, -grip.z);
	}

	/**
	 * Draws the arm(s) and the knife for the main hand, in place of vanilla's arm and item. Returns false (nothing
	 * drawn) when the knife is unavailable, so vanilla draws the sword instead.
	 */
	boolean render(AbstractClientPlayer player, PoseStack poses, SubmitNodeCollector collector, int light) {
		if (!prepare(player)) return false;
		Minecraft mc = Minecraft.getInstance();
		AvatarRenderer<AbstractClientPlayer> renderer = mc.getEntityRenderDispatcher().getPlayerRenderer(player);
		Identifier skin = player.getSkin().body().texturePath();
		boolean rightHanded = player.getMainArm() == HumanoidArm.RIGHT;
		Matrix4f base = base();
		Matrix4f mainArm = nativeArm(renderer, new Matrix4f(base).mul(arm), !rightHanded);
		Matrix4f otherArm = supportHand() && player.getOffhandItem().isEmpty()
				? nativeArm(renderer, new Matrix4f(base).mul(leftArm), rightHanded) : null;

		if (!player.isInvisible()) {
			poses.pushPose();
			poses.mulPose(mainArm);
			if (rightHanded) renderer.renderRightHand(poses, collector, light, skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
			else renderer.renderLeftHand(poses, collector, light, skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
			poses.popPose();
			if (otherArm != null) {
				poses.pushPose();
				poses.mulPose(otherArm);
				if (rightHanded) renderer.renderLeftHand(poses, collector, light, skin, player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
				else renderer.renderRightHand(poses, collector, light, skin, player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
				poses.popPose();
			}
		}

		if (module.trail()) {
			KnifeTrail.submit(poses, collector, meshes, pose, base, arm, playback.mode() != 0, module.trailColor(), module.trailLife());
		} else {
			KnifeTrail.clear();
		}

		RenderType type = RenderTypes.entityCutoutNoCull(Identifier.fromNamespaceAndPath("nocturne", module.skin.value().texture(loaded)));
		for (int part = 0; part < meshes.length; part++) {
			if (loaded == CsKnife.SHADOW_DAGGERS && part == 0 && !player.getOffhandItem().isEmpty()) continue;
			final Mesh mesh = meshes[part];
			poses.pushPose();
			poses.mulPose(new Matrix4f(base).mul(pose[part]));
			collector.submitCustomGeometry(poses, type, (transform, vertices) -> {
				float[] d = mesh.data;
				Vector3f point = new Vector3f(), normal = new Vector3f();
				// triangles sent as quads (the last corner repeated), which is what the entity pipeline draws
				for (int q = 0; q < mesh.count / 3 * 4; q++) {
					int v = (q / 4) * 3 + Math.min(q % 4, 2);
					int i = v * 8;
					transform.pose().transformPosition(d[i], d[i + 1], d[i + 2], point);
					transform.transformNormal(d[i + 5], d[i + 6], d[i + 7], normal);
					vertices.addVertex(point.x, point.y, point.z).setUv(d[i + 3], d[i + 4]).setColor(255, 255, 255, 255)
							.setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(normal.x, normal.y, normal.z);
				}
			});
			poses.popPose();
		}
		return true;
	}
}
