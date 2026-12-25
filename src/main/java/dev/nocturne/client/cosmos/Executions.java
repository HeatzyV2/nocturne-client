package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.module.visual.WorldFx;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * How someone you killed leaves: swallowed by a black hole, blown up like a star, turned into a constellation, or
 * hit by a meteor. The body is a picture taken at the moment of death, so the show goes on after the server removed
 * the player, and it never covers anyone who is still alive for longer than a second.
 */
public final class Executions {
	private static final class Show {
		EntityRenderState body;
		Finisher kind;
		CosmosWorld world;
		/** The feet, and the middle of the body. */
		Vec3 feet, heart;
		float width, height, yaw, seconds, size;
		boolean small, humanoid, shown, landed, bright;
		long start;
		long seed;
		/** Where the ground is, and where the meteor comes from. */
		double ground;
		Vec3 from;

		float at(long now) {
			return (now - start) / 1e9f / seconds;
		}
	}

	private static final int MAX = 6;
	private static final Vector3f TILT = new Vector3f(0.34f, 0.91f, 0.22f).normalize();
	private static final List<Show> SHOWS = new ArrayList<>();
	/** The dying entities that Minecraft must not draw any more. Compared by identity: a respawned player keeps its id. */
	private static final List<LivingEntity> TAKEN = new ArrayList<>();

	/** Joints of a standing player, in a body 1.8 blocks tall: to the side, up, forward. */
	private static final float[][] JOINTS = {
			{0, 1.72f, 0}, {0, 1.40f, 0}, {-0.36f, 1.36f, 0}, {0.36f, 1.36f, 0}, {-0.46f, 1.02f, 0.05f}, {0.46f, 1.02f, -0.05f},
			{-0.42f, 0.68f, 0.14f}, {0.44f, 0.66f, 0.05f}, {0, 0.76f, 0}, {-0.14f, 0.38f, 0.05f}, {0.14f, 0.38f, -0.05f}, {-0.16f, 0.02f, 0.10f}, {0.17f, 0.02f, -0.12f}};
	private static final int[][] BONES = {{0, 1}, {1, 2}, {1, 3}, {2, 4}, {3, 5}, {4, 6}, {5, 7}, {1, 8}, {8, 9}, {8, 10}, {9, 11}, {10, 12}};

	private Executions() {
	}

	/** Starts the show for a victim that just died; its body disappears from the world. */
	static void start(LivingEntity victim, Finisher kind, CosmosWorld world) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null || TAKEN.contains(victim) && hides(victim)) return;
		boolean crowded = mc.level.players().stream().anyMatch(p -> p != victim && p != mc.player && !p.isSpectator() && p.isAlive() && p.distanceToSqr(victim) < 24 * 24);
		if (play(victim, victim.position(), victim.yBodyRot, kind, world, crowded)) TAKEN.add(victim);
	}

	/** Shows an execution on a copy of yourself, a few steps in front of you. */
	static void preview(Finisher kind, CosmosWorld world, boolean crowded) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return;
		double yaw = Math.toRadians(mc.player.getYRot());
		play(mc.player, mc.player.position().add(-Math.sin(yaw) * 4.5, 0, Math.cos(yaw) * 4.5), mc.player.getYRot() + 180, kind, world, crowded);
	}

	private static boolean play(LivingEntity victim, Vec3 feet, float yaw, Finisher kind, CosmosWorld world, boolean crowded) {
		Minecraft mc = Minecraft.getInstance();
		CosmosWorld matter = matter(kind, world);
		if (!CosmicMatter.usable(matter) || !CosmicMatter.usable(CosmosWorld.LAVA)) return false;
		Show show = new Show();
		try {
			show.body = mc.getEntityRenderDispatcher().extractEntity(victim, 1);
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Could not take the picture of {} for its execution", victim, e);
			return false;
		}
		show.shown = !victim.isInvisible();
		still(show.body, yaw);
		show.humanoid = show.body instanceof HumanoidRenderState;
		show.kind = kind;
		show.world = matter;
		show.feet = feet;
		show.width = victim.getBbWidth();
		show.height = victim.getBbHeight();
		show.heart = feet.add(0, show.height * 0.58, 0);
		show.yaw = yaw;
		show.bright = mc.level.getMaxLocalRawBrightness(victim.blockPosition().above()) > 8;
		show.small = crowded || PerformanceMode.active();
		show.size = Math.clamp(show.height / 1.8f, 0.6f, 2.2f) * (show.small ? 0.75f : 1);
		show.seconds = show.small ? kind.shortSeconds : kind.seconds;
		show.start = System.nanoTime();
		show.seed = show.start;
		HitResult floor = mc.level.clip(new ClipContext(show.heart, feet.add(0, -6, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, victim));
		show.ground = floor.getType() == HitResult.Type.MISS ? feet.y - 6 : floor.getLocation().y;
		// From high above and behind: it crosses the sky in front of you and nothing else.
		Vec3 away = feet.subtract(mc.player.position()).multiply(1, 0, 1);
		away = away.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : away.normalize();
		double height = show.small ? 9 : 22;
		show.from = show.heart.add(away.x * height * 0.45 - away.z * height * 0.28, height, away.z * height * 0.45 + away.x * height * 0.28);
		SHOWS.add(show);
		if (SHOWS.size() > MAX) SHOWS.removeFirst();
		switch (kind) {
			case BLACK_HOLE -> sound(show, SoundEvents.BEACON_DEACTIVATE, 0.9f, 0.55f);
			case SUPERNOVA -> sound(show, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.7f);
			case CONSTELLATION -> sound(show, SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.8f);
			case METEOR -> sound(show, SoundEvents.FIRECHARGE_USE, 0.7f, 0.5f);
		}
		return true;
	}

	/** What the body turns into: the planet's own matter, except where the show itself says otherwise. */
	private static CosmosWorld matter(Finisher kind, CosmosWorld world) {
		return switch (kind) {
			case METEOR -> CosmosWorld.LAVA;
			case CONSTELLATION -> world == CosmosWorld.GALAXY ? world : CosmosWorld.HOLOGRAM;
			default -> world;
		};
	}

	/** Standing, without the red flash, the name, the fire and the shadow. */
	private static void still(EntityRenderState body, float yaw) {
		body.nameTag = null;
		body.shadowPieces.clear();
		body.displayFireAnimation = false;
		body.outlineColor = 0;
		body.leashStates = null;
		if (body instanceof LivingEntityRenderState living) {
			living.deathTime = 0;
			living.hasRedOverlay = false;
			living.yRot = 0;
			living.bodyRot = yaw;
		}
		if (body instanceof AvatarRenderState avatar) avatar.scoreText = null;
	}

	private static void sound(Show show, SoundEvent sound, float volume, float pitch) {
		var level = Minecraft.getInstance().level;
		if (level != null) level.playLocalSound(show.heart.x, show.heart.y, show.heart.z, sound, SoundSource.PLAYERS, volume, pitch, false);
	}

	/** True while the body in the world is replaced by its execution. */
	public static boolean hides(LivingEntity entity) {
		for (LivingEntity taken : TAKEN) if (taken == entity) return entity.isDeadOrDying();
		return false;
	}

	static void tick() {
		if (!TAKEN.isEmpty()) TAKEN.removeIf(e -> e.isRemoved() || !e.isDeadOrDying());
	}

	static void clear() {
		SHOWS.clear();
		TAKEN.clear();
		Lens.close();
	}

	// Drawing

	private static float phase(float t, float from, float to) {
		return Ease.clamp01((t - from) / (to - from));
	}

	/** From the end of the entity submission, camera-relative. */
	static void submit(CameraRenderState camera, SubmitNodeCollector out) {
		if (SHOWS.isEmpty()) return;
		long now = System.nanoTime();
		SHOWS.removeIf(s -> s.at(now) >= 1);
		Camera eye = Minecraft.getInstance().gameRenderer.getMainCamera();
		Vector3f right = new Vector3f(eye.leftVector()).negate(), up = new Vector3f(eye.upVector());
		for (Show show : SHOWS) {
			float t = show.at(now);
			if (t < 0) continue;
			switch (show.kind) {
				case BLACK_HOLE -> blackHole(show, t, camera, out, right, up);
				case SUPERNOVA -> supernova(show, t, camera, out, right, up);
				case CONSTELLATION -> constellation(show, t, camera, out, right, up);
				case METEOR -> meteor(show, t, camera, out, right, up);
			}
		}
	}

	/** From the end of the level: the passes that bend the picture. */
	static void lens(Vec3 camera, Matrix4f view, Matrix4f projection) {
		if (SHOWS.isEmpty()) return;
		if (PerformanceMode.active()) return;
		long now = System.nanoTime();
		List<Lens.Spot> spots = new ArrayList<>();
		for (Show show : SHOWS) {
			float t = show.at(now), seconds = t * show.seconds;
			if (t < 0 || t >= 1) continue;
			if (show.kind == Finisher.BLACK_HOLE) {
				float radius = holeRadius(show, t);
				if (radius > 0.01f) spots.add(new Lens.Spot(show.heart, radius, false, Ease.ease(phase(t, 0, 0.12f)), seconds, 0, TILT, show.world.color, show.world.light));
			} else {
				float from = show.kind == Finisher.SUPERNOVA ? 0.40f : 0.50f;
				float wave = phase(t, from, show.kind == Finisher.SUPERNOVA ? 0.85f : 0.80f);
				if (show.kind == Finisher.CONSTELLATION || wave <= 0 || wave >= 1) continue;
				float run = 1 - (1 - wave) * (1 - wave);
				spots.add(new Lens.Spot(show.heart, (0.3f + 4.2f * run) * show.size, true, (1 - wave) * 0.9f, seconds, (0.14f + 0.35f * run) * show.size, TILT, show.world.color, show.world.light));
			}
		}
		// The farthest first: a nearer one bends what is already bent.
		spots.sort((a, b) -> Double.compare(b.at().distanceToSqr(camera), a.at().distanceToSqr(camera)));
		Lens.render(spots.size() > Lens.MAX ? spots.subList(spots.size() - Lens.MAX, spots.size()) : spots, camera, view, projection);
	}

	private static float holeRadius(Show show, float t) {
		float open = Ease.backOut(phase(t, 0.02f, 0.24f)), close = Ease.ease(phase(t, 0.80f, 0.97f));
		return 0.26f * show.size * open * (1 - close) * (1 + 0.10f * Ease.ease(phase(t, 0.3f, 0.75f)));
	}

	/** Submits the picture of the body around its middle. */
	private static void body(Show show, CameraRenderState camera, SubmitNodeCollector out, float hit, float heat, float left, Consumer<PoseStack> move) {
		if (!show.shown || left <= 0.02f) return;
		PoseStack pose = new PoseStack();
		Vec3 heart = show.heart.subtract(camera.pos);
		pose.translate(heart.x, heart.y, heart.z);
		move.accept(pose);
		pose.translate(0, show.feet.y - show.heart.y, 0);
		int state = CosmicMatter.state(heat, hit, CosmicMatter.BODY, left);
		Minecraft.getInstance().getEntityRenderDispatcher().submit(show.body, camera, 0, 0, 0, pose, new CosmicCollector(out, show.world, CosmicCollector.Part.BODY, state));
	}

	private static void blackHole(Show show, float t, CameraRenderState camera, SubmitNodeCollector out, Vector3f right, Vector3f up) {
		float pull = phase(t, 0.10f, 0.78f), in = pull * pull * pull;
		body(show, camera, out, 1 - phase(t, 0, 0.16f), 0.5f, 1 - 0.55f * phase(t, 0.45f, 0.8f), pose -> {
			// Drawn out into a thread that winds around the hole while it is swallowed.
			float turn = 11 * in, thin = 1 - Ease.ease(pull) * 0.86f, lengthen = 1 + 0.55f * (float) Math.sin(Math.PI * Math.min(1, pull * 1.15f));
			pose.mulPose(new Quaternionf().rotateAxis(turn, TILT));
			pose.mulPose(new Quaternionf().rotateZ(1.25f * Ease.ease(pull)));
			float swallowed = 1 - in;
			pose.scale(thin * swallowed + 0.001f, lengthen * swallowed + 0.001f, thin * swallowed + 0.001f);
		});
		Vec3 c = show.heart.subtract(camera.pos);
		float radius = holeRadius(show, t);
		boolean plain = PerformanceMode.active();
		int hot = show.world.color, cold = show.world.light;
		glow(show, out, q -> {
			Matrix4f m = new Matrix4f();
			// Sparks that spiral in.
			for (int i = 0; i < (show.small ? 18 : 46); i++) {
				float seed = hash(show.seed, i), life = phase(t, 0.02f + 0.45f * seed, 0.40f + 0.45f * seed);
				if (life <= 0 || life >= 1) continue;
				float far = (2.7f * (1 - life * life) + 0.3f) * show.size * (0.7f + 0.6f * hash(show.seed, i + 100));
				double angle = hash(show.seed, i + 200) * Math.PI * 2 + 7 * life * life;
				Vector3f p = onDisc(angle, far).add(0, (hash(show.seed, i + 300) - 0.5f) * 0.5f * (1 - life), 0);
				WorldFx.sprite(q, m, (float) c.x + p.x, (float) c.y + p.y, (float) c.z + p.z, 0.055f * show.size * (1 + life), right, up, Colors.withAlpha(i % 3 == 0 ? cold : hot, 0.9f * Math.min(1, life * 5)));
			}
			// The last flash when it closes.
			float end = phase(t, 0.86f, 1);
			if (end > 0) WorldFx.sprite(q, m, (float) c.x, (float) c.y, (float) c.z, show.size * (0.25f + 1.0f * end), right, up, Colors.withAlpha(cold, 0.85f * (1 - end)));
			if (plain && radius > 0) WorldFx.sprite(q, m, (float) c.x, (float) c.y, (float) c.z, radius * 4, right, up, Colors.withAlpha(hot, 0.6f));
		});
		float ring = phase(t, 0.88f, 1);
		if (ring > 0) shine(show, out, q -> WorldFx.ring(q, new Matrix4f(), (float) c.x, (float) c.y, (float) c.z, (0.2f + 1.9f * ring) * show.size, 0.30f * show.size, 48, Colors.withAlpha(hot, 0.7f * (1 - ring)), Colors.withAlpha(cold, 0.7f * (1 - ring))));
	}

	private static Vector3f onDisc(double angle, float far) {
		Vector3f side = new Vector3f(TILT).cross(0, 0, 1).normalize(), other = new Vector3f(TILT).cross(side);
		return side.mul((float) Math.cos(angle) * far).add(other.mul((float) Math.sin(angle) * far));
	}

	private static void supernova(Show show, float t, CameraRenderState camera, SubmitNodeCollector out, Vector3f right, Vector3f up) {
		final float burst = 0.40f;
		Vec3 c = show.heart.subtract(camera.pos);
		int hot = show.world.color, cold = show.world.light;
		if (t < burst) {
			float in = t / burst, crush = in * in * in * in;
			body(show, camera, out, 1 - phase(t, 0, 0.10f) + phase(t, 0.24f, burst), 0.2f + 0.8f * in, 1, pose -> {
				float shake = 0.05f * in * in;
				pose.translate((hash(show.seed, (int) (t * 90)) - 0.5f) * shake, (hash(show.seed, (int) (t * 90) + 50) - 0.5f) * shake, 0);
				pose.mulPose(new Quaternionf().rotateY(3.2f * crush));
				pose.scale(1 - 0.92f * crush, 1 - 0.95f * crush, 1 - 0.92f * crush);
			});
		} else if (!show.landed) {
			show.landed = true;
			sound(show, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.1f, 0.6f);
			sound(show, SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.7f);
		}
		glow(show, out, q -> {
			Matrix4f m = new Matrix4f();
			float x = (float) c.x, y = (float) c.y, z = (float) c.z;
			if (t < burst) {
				// Light rushing towards the core.
				for (int i = 0; i < (show.small ? 16 : 40); i++) {
					float life = phase(t, 0.24f * hash(show.seed, i), 0.24f * hash(show.seed, i) + 0.16f);
					if (life <= 0 || life >= 1) continue;
					Vector3f p = onSphere(show.seed, i).mul(2.6f * show.size * (1 - life * life));
					WorldFx.sprite(q, m, x + p.x, y + p.y, z + p.z, 0.06f * show.size, right, up, Colors.withAlpha(i % 2 == 0 ? hot : cold, life));
				}
				float core = phase(t, 0.16f, burst);
				WorldFx.sprite(q, m, x, y, z, 0.9f * show.size * core * core, right, up, Colors.withAlpha(Colors.mix(hot, 0xFFFFFFFF, 0.5f), core));
				return;
			}
			float out_ = phase(t, burst, 1), run = 1 - (1 - out_) * (1 - out_) * (1 - out_), fade = 1 - out_;
			// Kept short and coloured: it must not blind anyone.
			WorldFx.sprite(q, m, x, y, z, (0.7f + 1.2f * run) * show.size, right, up, Colors.withAlpha(Colors.mix(hot, 0xFFFFFFFF, 0.6f * fade), 0.9f * fade * fade * fade));
			WorldFx.sprite(q, m, x, y, z, (0.5f + 2.9f * run) * show.size, right, up, Colors.withAlpha(hot, 0.45f * fade * fade));
			for (int i = 0; i < (show.small ? 22 : 64); i++) {
				Vector3f d = onSphere(show.seed, i + 500);
				float speed = (1.5f + 3.2f * hash(show.seed, i + 700)) * show.size;
				int color = Colors.withAlpha(switch (i % 3) {
					case 0 -> hot;
					case 1 -> cold;
					default -> 0xFFFFFFFF;
				}, fade);
				// Three points one behind the other read as a streak.
				for (int k = 0; k < 3; k++) {
					float far = speed * Math.max(0, run - k * 0.045f);
					WorldFx.sprite(q, m, x + d.x * far, y + d.y * far - 0.7f * out_ * out_, z + d.z * far, (0.085f - 0.022f * k) * show.size * (0.4f + fade), right, up, color);
				}
			}
		});
		float wave = phase(t, burst, 0.88f);
		if (wave > 0 && wave < 1) {
			float run = 1 - (1 - wave) * (1 - wave), radius = (0.3f + 4.6f * run) * show.size, fade = 1 - wave;
			shine(show, out, q -> {
				Matrix4f m = new Matrix4f();
				WorldFx.ring(q, m, (float) c.x, (float) c.y, (float) c.z, radius, 0.75f * show.size * (0.4f + run), 72, Colors.withAlpha(hot, 0.5f * fade), Colors.withAlpha(cold, 0.5f * fade));
				WorldFx.ring(q, m, (float) c.x, (float) (show.ground + 0.04 - camera.pos.y), (float) c.z, radius * 0.92f, 0.9f * show.size * (0.4f + run), 72, Colors.withAlpha(cold, 0.28f * fade), Colors.withAlpha(hot, 0.28f * fade));
			});
		}
	}

	/** Points of the figure, relative to the feet. */
	private static Vector3f joint(Show show, int i) {
		Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(-show.yaw));
		if (show.humanoid) {
			float k = show.height / 1.8f;
			return turn.transform(new Vector3f(JOINTS[i][0] * k, JOINTS[i][1] * k, JOINTS[i][2] * k));
		}
		// Anything else: a closed figure around its body.
		double angle = i * Math.PI * 2 / JOINTS.length;
		float w = show.width * (0.42f + 0.16f * hash(show.seed, i));
		return turn.transform(new Vector3f((float) Math.cos(angle) * w, show.height * (0.5f + 0.46f * (float) Math.sin(angle)), (hash(show.seed, i + 40) - 0.5f) * show.width * 0.6f));
	}

	private static void constellation(Show show, float t, CameraRenderState camera, SubmitNodeCollector out, Vector3f right, Vector3f up) {
		// Freezes, comes apart into points, then the figure drawn by the stars rises into the sky.
		float left = 1 - phase(t, 0.10f, 0.42f);
		body(show, camera, out, 1 - phase(t, 0, 0.10f), 0.4f, left, pose -> {
		});
		float rise = phase(t, 0.44f, 1), climb = rise * rise * rise * (show.small ? 6 : 16);
		float fade = 1 - phase(t, 0.84f, 1), spread = 1 + 0.35f * rise;
		int hot = show.world.color, cold = Colors.mix(show.world.light, 0xFFFFFFFF, 0.55f);
		Vec3 feet = show.feet.subtract(camera.pos);
		Quaternionf spin = new Quaternionf().rotateY(1.5f * rise * rise);
		int[][] bones = show.humanoid ? BONES : ring();
		Vector3f[] at = new Vector3f[JOINTS.length];
		float[] lit = new float[JOINTS.length];
		for (int i = 0; i < at.length; i++) {
			at[i] = spin.transform(joint(show, i)).mul(spread, 1, spread).add((float) feet.x, (float) feet.y + climb, (float) feet.z);
			lit[i] = Ease.backOut(phase(t, 0.06f + 0.020f * i, 0.16f + 0.020f * i));
		}
		glow(show, out, q -> {
			Matrix4f m = new Matrix4f();
			for (int i = 0; i < at.length; i++) {
				if (lit[i] <= 0) continue;
				float size = (i == 0 ? 0.24f : 0.15f) * show.size * lit[i] * (0.9f + 0.1f * (float) Math.sin(t * 40 + i));
				WorldFx.sprite(q, m, at[i].x, at[i].y, at[i].z, size * 1.9f, right, up, Colors.withAlpha(hot, 0.75f * fade));
				WorldFx.sprite(q, m, at[i].x, at[i].y, at[i].z, size, right, up, Colors.withAlpha(cold, fade));
				// What it leaves behind while it rises.
				for (int k = 1; k < 7 && climb > 0.1f; k++) {
					float back = Math.min(climb, k * 0.16f * (1 + climb * 0.35f));
					WorldFx.sprite(q, m, at[i].x, at[i].y - back, at[i].z, size * (0.7f - 0.08f * k), right, up, Colors.withAlpha(hot, 0.5f * fade * (1 - k / 7f)));
				}
			}
			// The grains of the body float up with it.
			for (int i = 0; i < (show.small ? 20 : 60); i++) {
				float s = hash(show.seed, i), life = phase(t, 0.12f + 0.28f * s, 0.50f + 0.40f * s);
				if (life <= 0 || life >= 1) continue;
				Vector3f d = onSphere(show.seed, i + 900);
				WorldFx.sprite(q, m, (float) feet.x + d.x * show.width * (0.5f + life * 0.5f), (float) feet.y + show.height * hash(show.seed, i + 60) + 1.4f * life * life,
						(float) feet.z + d.z * show.width * (0.5f + life * 0.5f), 0.035f * show.size, right, up, Colors.withAlpha(cold, 1 - life));
			}
		});
		shine(show, out, q -> {
			for (int[] bone : bones) {
				float grow = Math.min(phase(t, 0.10f + 0.020f * bone[0], 0.24f + 0.020f * bone[0]), Ease.clamp01(lit[bone[1]]));
				if (grow <= 0) continue;
				Vector3f a = at[bone[0]], b = new Vector3f(a).lerp(at[bone[1]], grow);
				line(q, a, b, 0.026f * show.size, Colors.withAlpha(hot, 0.42f * fade));
				line(q, a, b, 0.009f * show.size, Colors.withAlpha(cold, 0.95f * fade));
			}
		});
	}

	private static int[][] ring() {
		int[][] bones = new int[JOINTS.length][];
		for (int i = 0; i < bones.length; i++) bones[i] = new int[]{i, (i + 1) % bones.length};
		return bones;
	}

	/** A line of light that always faces the camera. */
	static void line(VertexConsumer c, Vector3f a, Vector3f b, float half, int color) {
		Vector3f side = new Vector3f(b).sub(a).cross(new Vector3f(a).add(b));
		if (side.lengthSquared() < 1e-10f) return;
		side.normalize(half);
		int clear = color & 0xFFFFFF;
		// Bright in the middle, nothing at the sides.
		for (int s = -1; s <= 1; s += 2) {
			c.addVertex(a.x, a.y, a.z).setColor(color);
			c.addVertex(b.x, b.y, b.z).setColor(color);
			c.addVertex(b.x + side.x * s, b.y + side.y * s, b.z + side.z * s).setColor(clear);
			c.addVertex(a.x + side.x * s, a.y + side.y * s, a.z + side.z * s).setColor(clear);
		}
	}

	private static void meteor(Show show, float t, CameraRenderState camera, SubmitNodeCollector out, Vector3f right, Vector3f up) {
		final float impact = 0.50f;
		Vec3 c = show.heart.subtract(camera.pos);
		float x = (float) c.x, y = (float) c.y, z = (float) c.z;
		int hot = 0xFFFF6A2A, cold = 0xFFFFC850;
		float floor = (float) (show.ground - camera.pos.y);
		float after = phase(t, impact, 1);
		// The victim heats up, and breaks when the rock lands.
		body(show, camera, out, 1 - phase(t, 0, 0.12f), phase(t, 0.05f, impact), 1 - phase(t, impact, impact + 0.10f), pose -> pose.scale(1 + 0.4f * after, 1 - 0.7f * Math.min(1, after * 6), 1 + 0.4f * after));
		if (t < impact) {
			float fall = t / impact, way = fall * fall * (0.35f + 0.65f * fall);
			Vec3 at = show.from.lerp(show.heart, way).subtract(camera.pos);
			Vec3 back = show.from.subtract(show.heart).normalize();
			float size = 0.62f * show.size;
			rock(out, at, size, 0.75f, new Quaternionf().rotateAxis(9 * fall, 0.6f, 0.3f, 0.74f), show.seed);
			glow(show, out, q -> {
				Matrix4f m = new Matrix4f();
				float seen = Math.min(1, fall * 6);
				for (int k = 0; k < (show.small ? 12 : 26); k++) {
					float far = k * 0.34f * show.size * (0.4f + 0.6f * fall), wide = size * (1.9f - k * (show.small ? 0.13f : 0.062f));
					if (wide <= 0) break;
					float jitter = 0.16f * k * 0.12f;
					WorldFx.sprite(q, m, (float) (at.x + back.x * far) + (hash(show.seed, k + (int) (t * 60)) - 0.5f) * jitter, (float) (at.y + back.y * far), (float) (at.z + back.z * far) + (hash(show.seed, k + 40 + (int) (t * 60)) - 0.5f) * jitter,
							wide, right, up, Colors.withAlpha(Colors.mix(cold, hot, Math.min(1, k / 8f)), 0.55f * seen * (1 - k / 27f)));
				}
				// The ground lights up where it is about to land.
				WorldFx.flat(q, m, x, floor + 0.03f, z, 2.2f * show.size * fall, Colors.withAlpha(hot, 0.7f * fall * fall));
			});
			return;
		}
		if (!show.landed) {
			show.landed = true;
			sound(show, SoundEvents.GENERIC_EXPLODE.value(), 0.55f, 1.25f);
		}
		float run = 1 - (1 - after) * (1 - after) * (1 - after), fade = 1 - after;
		for (int i = 0; i < (show.small ? 8 : 18); i++) {
			Vector3f d = onSphere(show.seed, i + 30);
			float speed = (2.2f + 3.4f * hash(show.seed, i + 70)) * show.size, seconds = after * (1 - impact) * show.seconds;
			float py = Math.max(floor + 0.08f, y + (Math.abs(d.y) * speed + 2.2f) * seconds - 9 * seconds * seconds);
			rock(out, new Vec3(x + d.x * speed * seconds, py, z + d.z * speed * seconds), 0.17f * show.size * (0.5f + hash(show.seed, i + 90)) * Math.min(1, fade * 3), 0.85f * fade,
					new Quaternionf().rotateAxis(8 * seconds * (1 + hash(show.seed, i)), d.x, d.y, d.z), show.seed + i);
		}
		glow(show, out, q -> {
			Matrix4f m = new Matrix4f();
			WorldFx.sprite(q, m, x, y - 0.3f, z, (1.0f + 1.6f * run) * show.size, right, up, Colors.withAlpha(cold, 0.9f * fade * fade * fade));
			WorldFx.flat(q, m, x, floor + 0.03f, z, (2.4f + 0.8f * run) * show.size, Colors.withAlpha(hot, 0.75f * fade));
			for (int i = 0; i < (show.small ? 20 : 54); i++) {
				Vector3f d = onSphere(show.seed, i + 400);
				float far = (1.0f + 3.4f * hash(show.seed, i + 600)) * run * show.size;
				WorldFx.sprite(q, m, x + d.x * far, Math.max(floor + 0.05f, y + Math.abs(d.y) * far * 0.9f - 1.6f * after * after), z + d.z * far, 0.06f * show.size * (0.4f + fade), right, up, Colors.withAlpha(i % 2 == 0 ? hot : cold, fade));
			}
		});
		shine(show, out, q -> {
			Matrix4f m = new Matrix4f();
			WorldFx.ring(q, m, x, floor + 0.05f, z, (0.4f + 4.4f * run) * show.size, 0.8f * show.size * (0.4f + run), 64, Colors.withAlpha(cold, 0.7f * fade), Colors.withAlpha(hot, 0.7f * fade));
			// Cracks of lava in the ground, cooling down.
			for (int i = 0; i < 9; i++) {
				double angle = i * Math.PI * 2 / 9 + hash(show.seed, i) * 0.5;
				Vector3f from = new Vector3f(x, floor + 0.04f, z);
				for (int k = 1; k <= 4; k++) {
					angle += (hash(show.seed, i * 7 + k) - 0.5) * 0.9;
					Vector3f to = new Vector3f(from).add((float) Math.cos(angle) * 0.42f * show.size * Math.min(1, run * 1.6f), 0, (float) Math.sin(angle) * 0.42f * show.size * Math.min(1, run * 1.6f));
					line(q, from, to, 0.05f * show.size * (1 - k * 0.18f), Colors.withAlpha(k < 3 ? cold : hot, 0.9f * fade));
					from = to;
				}
			}
		});
	}

	/** A lump of cracked black rock: a cube pushed out into a rough ball. */
	private static void rock(SubmitNodeCollector out, Vec3 at, float size, float heat, Quaternionf turn, long seed) {
		if (size <= 0.01f) return;
		int state = CosmicMatter.state(heat, 0.2f, CosmicMatter.ITEM, 1);
		float grain = 1800 * Math.clamp(size * 1.6f, 0.3f, 1);
		out.submitCustomGeometry(new PoseStack(), CosmicMatter.type(CosmosWorld.LAVA, CosmicMatter.WHITE, false), (last, c) -> {
			final int cuts = 4;
			for (int face = 0; face < 6; face++) {
				for (int i = 0; i < cuts; i++) {
					for (int j = 0; j < cuts; j++) {
						for (int k = 0; k < 4; k++) {
							int a = i + (k == 1 || k == 2 ? 1 : 0), b = j + (k >= 2 ? 1 : 0);
							float u = a * 2f / cuts - 1, v = b * 2f / cuts - 1;
							Vector3f p = switch (face) {
								case 0 -> new Vector3f(1, u, v);
								case 1 -> new Vector3f(-1, u, v);
								case 2 -> new Vector3f(u, 1, v);
								case 3 -> new Vector3f(u, -1, v);
								case 4 -> new Vector3f(u, v, 1);
								default -> new Vector3f(u, v, -1);
							};
							Vector3f normal = p.normalize(new Vector3f());
							float bump = 0.80f + 0.32f * hash(seed, Math.round(p.x * 2) * 31 + Math.round(p.y * 2) * 57 + Math.round(p.z * 2) * 91);
							turn.transform(p.set(normal).mul(size * bump));
							turn.transform(normal);
							c.addVertex((float) at.x + p.x, (float) at.y + p.y, (float) at.z + p.z).setColor(state).setUv(0.5f, 0.5f)
									.setUv1(Math.round((u + 1 + face * 2) * grain), Math.round((v + 1) * grain)).setLight(0xF000F0).setNormal(normal.x, normal.y, normal.z);
						}
					}
				}
			}
		});
	}

	/** Soft round lights. Added to the scene in the dark; laid over it in full light, where adding only makes white. */
	private static void glow(Show show, SubmitNodeCollector out, Consumer<VertexConsumer> draw) {
		out.submitCustomGeometry(new PoseStack(), show.bright ? CosmicMatter.DAY_GLOW : WorldFx.GLOW, (last, c) -> draw.accept(c));
	}

	/** Lines and rings, the same way. */
	private static void shine(Show show, SubmitNodeCollector out, Consumer<VertexConsumer> draw) {
		out.submitCustomGeometry(new PoseStack(), show.bright ? CosmicMatter.DAY_LIGHT : WorldFx.LIGHT, (last, c) -> draw.accept(c));
	}

	private static float hash(long seed, int i) {
		long h = seed * 31 + i * 0x9E3779B97F4A7C15L;
		h = (h ^ h >>> 32) * 0xD6E8FEB86659FD93L;
		return (h >>> 40) / (float) (1 << 24);
	}

	private static Vector3f onSphere(long seed, int i) {
		double y = hash(seed, i * 2 + 1) * 2 - 1, angle = hash(seed, i * 2 + 2) * Math.PI * 2, r = Math.sqrt(1 - y * y);
		return new Vector3f((float) (Math.cos(angle) * r), (float) y, (float) (Math.sin(angle) * r));
	}
}
