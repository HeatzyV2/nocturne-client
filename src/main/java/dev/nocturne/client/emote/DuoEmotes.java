package dev.nocturne.client.emote;

import com.google.gson.JsonObject;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.emote.dance.Dances;
import dev.nocturne.client.fx.SpriteParticle;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.utility.ChatBubblesModule;
import dev.nocturne.client.online.Blocks;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Two-player emotes. One player invites, the other accepts, then the Nocturne service tells everyone
 * nearby to start. Players are only drawn face to face: nobody really moves, so the server sees nothing.
 */
public final class DuoEmotes {
	private static final double RANGE = 5, ACCEPT_RANGE = 8;
	private static final long INVITE_MS = 12_000, ASK_COOLDOWN_MS = 5_000;
	private static final float HANDSHAKE = 10;
	private static final int[] CHECK_HITS = {12, 24, 36};
	private static final int[] WALTZ = {12, -1, 16, 19, -1, 16, 17, -1, 21, 19, -1, -1, 14, -1, 17, 21, -1, 17, 19, -1, 16, 12, -1, -1};
	private static final int[] WALTZ_BASS = {0, 5, 2, 7};
	private static final String[] SIGNS = {"nocturne.duo.rock", "nocturne.duo.paper", "nocturne.duo.scissors"};
	private static final Random RANDOM = new Random();

	/** One emote being played by two players; {@code roll} (0-8) decides rock-paper-scissors the same way for everyone. */
	private static final class Session {
		final UUID inviter, accepter;
		final EmoteType type;
		final int roll;
		final long start = System.currentTimeMillis();
		int lastTick = -1;

		Session(UUID inviter, UUID accepter, EmoteType type, int roll) {
			this.inviter = inviter;
			this.accepter = accepter;
			this.type = type;
			this.roll = roll;
		}

		float time() {
			return (System.currentTimeMillis() - start) / 50f;
		}

		UUID other(UUID id) {
			return id.equals(inviter) ? accepter : inviter;
		}
	}

	private static final Map<UUID, Session> SESSIONS = new HashMap<>();
	private static UUID askFrom;
	private static EmoteType askType;
	private static long askAt, sentAt;

	private DuoEmotes() {
	}

	/** Length in ticks. */
	private static int span(EmoteType type) {
		return switch (type) {
			case HIGH_FIVE -> 110;
			case FIST_BUMP -> 132;
			case DUO_DANCE -> 200;
			case DUO_HUG -> 160;
			case PIGGYBACK -> 260;
			default -> 170;
		};
	}

	private static double distance(EmoteType type) {
		return switch (type) {
			case HIGH_FIVE -> 0.94;
			case FIST_BUMP -> 1.0;
			case DUO_DANCE -> 1.12;
			case DUO_HUG -> 0.52;
			default -> 1.35;
		};
	}

	/** 1 when the first sign beats the second, -1 when it loses, 0 for a draw (0 rock, 1 paper, 2 scissors). */
	static int winner(int a, int b) {
		int d = Math.floorMod(a - b, 3);
		return d == 2 ? -1 : d;
	}

	public static boolean playing(UUID player) {
		return SESSIONS.containsKey(player);
	}

	// ------------------------------------------------------------------ invitations

	/** Invites the nearest player. */
	public static void invite(EmoteType type) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		long now = System.currentTimeMillis();
		if (now - sentAt < ASK_COOLDOWN_MS) {
			tell(type, "nocturne.duo.wait");
			return;
		}
		Player nearest = null;
		for (AbstractClientPlayer p : mc.level.players()) {
			if (p == mc.player || p.isInvisible() || p.isSpectator() || Blocks.blocked(p.getUUID()) || p.distanceTo(mc.player) > RANGE) continue;
			if (nearest == null || p.distanceToSqr(mc.player) < nearest.distanceToSqr(mc.player)) nearest = p;
		}
		if (nearest == null) {
			tell(type, "nocturne.duo.nobody");
			return;
		}
		sentAt = now;
		String name = nearest.getName().getString();
		EmoteManager.getInstance().sendDuo(type, nearest.getUUID(), "invite", r -> {
			if (r.status() == 404) tell(type, "nocturne.duo.unavailable");
			else if (!r.ok()) tell(type, "nocturne.duo.failed");
			else tell(type, r.json() instanceof JsonObject o && o.has("delivered") && o.get("delivered").getAsInt() > 0 ? "nocturne.duo.sent" : "nocturne.duo.no_nocturne", name);
		});
	}

	/** The accept key was pressed. */
	public static void accept() {
		Minecraft mc = Minecraft.getInstance();
		UUID from = askFrom;
		if (from == null || mc.player == null || System.currentTimeMillis() - askAt > INVITE_MS) return;
		askFrom = null;
		EmoteType type = askType;
		Player inviter = mc.level.getPlayerByUUID(from);
		if (inviter == null || inviter.distanceTo(mc.player) > ACCEPT_RANGE) {
			tell(type, "nocturne.duo.too_far");
			return;
		}
		EmoteManager.getInstance().sendDuo(type, from, "accept", r -> {
			if (!r.ok()) tell(type, r.status() == 404 ? "nocturne.duo.expired" : "nocturne.duo.failed");
		});
	}

	/** An event from the Nocturne service (client thread). */
	static void receive(String kind, UUID inviter, String name, EmoteType type, UUID target, int roll) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !type.duo() || Blocks.blocked(inviter)) return;
		if (kind.equals("invite")) {
			if (!target.equals(mc.player.getUUID()) || !Hooks.emotes.duoRequests()) return;
			long now = System.currentTimeMillis();
			if (inviter.equals(askFrom) && now - askAt < ASK_COOLDOWN_MS) return;
			askFrom = inviter;
			askType = type;
			askAt = now;
			tell(type, "nocturne.duo.invited", name, Hooks.emotes.duoKeyName());
		} else if (kind.equals("start")) {
			start(inviter, target, type, roll);
		}
	}

	/** Starts at the same moment on every screen (also used by the self-test). */
	public static void start(UUID inviter, UUID accepter, EmoteType type, int roll) {
		stop(inviter);
		stop(accepter);
		EmoteManager emotes = EmoteManager.getInstance();
		emotes.endQuietly(inviter);
		emotes.endQuietly(accepter);
		Session s = new Session(inviter, accepter, type, roll);
		SESSIONS.put(inviter, s);
		SESSIONS.put(accepter, s);
		if (local(s)) Dances.thirdPerson(true);
	}

	static void stop(UUID player) {
		Session s = SESSIONS.get(player);
		if (s == null) return;
		SESSIONS.remove(s.inviter);
		SESSIONS.remove(s.accepter);
		if (local(s)) Dances.thirdPerson(false);
	}

	static void clear() {
		SESSIONS.clear();
		askFrom = null;
	}

	private static boolean local(Session s) {
		var me = Minecraft.getInstance().player;
		return me != null && (me.getUUID().equals(s.inviter) || me.getUUID().equals(s.accepter));
	}

	private static void tell(EmoteType type, String key, Object... args) {
		Nocturne.get().notifications().push(Lang.t(EnumSetting.labelKey(type)), Lang.t(key, args), Icons.USERS, Theme.accent());
	}

	// ------------------------------------------------------------------ each tick: end, sounds, particles

	static void tick(Minecraft mc) {
		if (SESSIONS.isEmpty()) return;
		for (Session s : new HashSet<>(SESSIONS.values())) {
			float time = s.time();
			if (time >= span(s.type)) {
				stop(s.inviter);
				continue;
			}
			if (local(s) && cancelled(mc, s)) {
				stop(s.inviter);
				EmoteManager.getInstance().setLocalEmote(EmoteType.NONE); // tells the others
				continue;
			}
			Player a = mc.level.getPlayerByUUID(s.inviter), b = mc.level.getPlayerByUUID(s.accepter);
			int now = (int) time;
			for (int t = Math.max(s.lastTick + 1, now - 4); t <= now; t++) if (a != null && b != null) effects(mc.level, s, a, b, t);
			s.lastTick = now;
		}
	}

	private static boolean cancelled(Minecraft mc, Session s) {
		var o = mc.options;
		boolean moved = o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown();
		// Whoever carries the other one may walk around.
		boolean carrier = s.type == EmoteType.PIGGYBACK && mc.player.getUUID().equals(s.inviter);
		return moved && !carrier || o.keyShift.isDown() || o.keyAttack.isDown() || mc.player.hurtTime > 0 || mc.player.isPassenger() || !mc.player.isAlive();
	}

	private static void effects(ClientLevel level, Session s, Player a, Player b, int t) {
		double x = (a.getX() + b.getX()) / 2, y = a.getY(), z = (a.getZ() + b.getZ()) / 2;
		switch (s.type) {
			case HIGH_FIVE -> {
				if (t == 16) {
					sound(level, x, y, z, "entity.player.attack.strong", 1, 1.5f);
					sound(level, x, y, z, "block.wool.hit", 1, 1.7f);
					sparkles(level, x, y + 1.45, z, 22, 1, 0.85f, 0.4f);
				} else if (t == 26) {
					sound(level, x, y, z, "entity.player.levelup", 0.35f, 1.6f);
				}
			}
			case FIST_BUMP -> {
				for (int hit : CHECK_HITS) {
					if (t != hit) continue;
					sound(level, x, y, z, "block.wool.hit", 1, 0.9f + hit * 0.012f);
					sparkles(level, x, y + 1.3, z, 6, 1, 1, 1);
				}
				if (t == 44) {
					sound(level, x, y, z, "entity.firework_rocket.blast", 0.5f, 1.5f);
					sparkles(level, x, y + 1.4, z, 26, 0.6f, 0.75f, 1);
				}
			}
			case DUO_HUG -> {
				if (t == 14) sound(level, x, y, z, "block.wool.place", 0.8f, 0.9f);
				if (t > 14 && t < 84 && t % 6 == 0) heart(level, x, y + rnd(1.2, 2.1), z, 0.5, 0.1f, 0.35f, 0.5f);
				if (t == 30 || t == 34 || t == 60 || t == 64) sound(level, x, y, z, "block.note_block.basedrum", t % 30 == 0 ? 0.6f : 0.4f, 0.8f);
			}
			case DUO_DANCE -> {
				if (t < 9 || t >= 132) return;
				if ((t - 9) % 3 == 0) {
					int beat = (t - 9) / 3, note = WALTZ[beat % WALTZ.length];
					if (note >= 0) sound(level, x, y, z, "block.note_block.harp", 0.5f, (float) Math.pow(2, (note - 12) / 12.0));
					if (beat % 3 == 0) sound(level, x, y, z, "block.note_block.bass", 0.45f, (float) Math.pow(2, (WALTZ_BASS[beat / 6 % 4] - 6) / 12.0));
				}
				if (t % 5 == 0) heart(level, x, y + rnd(0.6, 2), z, 0.6, 0.09f, 0.4f, 0.6f);
			}
			case PIGGYBACK -> {
				if (t == 10) sound(level, x, y, z, "entity.player.levelup", 0.3f, 1.8f);
			}
			case ROCK_PAPER_SCISSORS -> {
				if (t == 16 || t == 28 || t == 40) sound(level, x, y, z, "block.wool.hit", 0.9f, 0.8f + t * 0.01f);
				if (t == 48 || t == 72) {
					int first = s.roll / 3, second = s.roll % 3, result = winner(first, second);
					ChatBubblesModule.say(a, Lang.t(t == 48 ? SIGNS[first] : outcome(result)), t == 48 ? 1300 : 2200);
					ChatBubblesModule.say(b, Lang.t(t == 48 ? SIGNS[second] : outcome(-result)), t == 48 ? 1300 : 2200);
					sound(level, x, y, z, t == 48 ? "block.note_block.bell" : "entity.player.levelup", 0.5f, 1.4f);
				}
			}
			default -> {
			}
		}
	}

	private static String outcome(int result) {
		return result > 0 ? "nocturne.duo.won" : result < 0 ? "nocturne.duo.lost" : "nocturne.duo.draw";
	}

	private static void sound(ClientLevel level, double x, double y, double z, String id, float volume, float pitch) {
		level.playLocalSound(x, y + 1, z, SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), SoundSource.PLAYERS, volume, pitch, false);
	}

	private static void heart(ClientLevel level, double x, double y, double z, double spread, float size, float g, float b) {
		SpriteParticle p = new SpriteParticle(level, x + rnd(-spread, spread), y, z + rnd(-spread, spread), "heart", 4, 28, 1, g, b);
		p.setSize(size);
		p.setVel(0, 0.03, 0);
		p.sway = 0.02;
		Minecraft.getInstance().particleEngine.add(p);
	}

	private static void sparkles(ClientLevel level, double x, double y, double z, int count, float r, float g, float b) {
		for (int i = 0; i < count; i++) {
			double angle = rnd(0, Math.PI * 2), speed = rnd(0.04, 0.12);
			SpriteParticle p = new SpriteParticle(level, x, y, z, "sparkle", 8, 14 + RANDOM.nextInt(8), r, g, b);
			p.frameByLife = true;
			p.setSize(0.06f + RANDOM.nextFloat() * 0.03f);
			p.setVel(Math.cos(angle) * speed, rnd(-0.02, 0.1), Math.sin(angle) * speed);
			p.drag = 0.88;
			Minecraft.getInstance().particleEngine.add(p);
		}
	}

	private static double rnd(double min, double max) {
		return min + RANDOM.nextDouble() * (max - min);
	}

	// ------------------------------------------------------------------ rendering

	/** Brings both players face to face (or one on the other's back) in what is drawn, never in the world. */
	public static void place(Player self, AvatarRenderState state, float partial) {
		Session s = SESSIONS.get(self.getUUID());
		Player other = s == null ? null : self.level().getPlayerByUUID(s.other(self.getUUID()));
		if (other == null) return;
		float t = s.time();
		float blend = ease(t / HANDSHAKE) * ease((span(s.type) - t) / HANDSHAKE);
		Vec3 to = other.getPosition(partial);
		if (s.type == EmoteType.PIGGYBACK) {
			if (self.getUUID().equals(s.inviter)) return; // the carrier stays where they are
			float yaw = Mth.rotLerp(partial, other.yBodyRotO, other.yBodyRot);
			double rad = Math.toRadians(yaw);
			state.x += (to.x + Math.sin(rad) * 0.36 - state.x) * blend;
			state.y += (to.y + 0.45 - state.y) * blend;
			state.z += (to.z - Math.cos(rad) * 0.36 - state.z) * blend;
			state.bodyRot += Mth.wrapDegrees(yaw - state.bodyRot) * Math.min(1, blend * 1.5f);
			return;
		}
		double dx = to.x - state.x, dz = to.z - state.z, length = Math.sqrt(dx * dx + dz * dz);
		if (length > 12) return;
		double midX = state.x + dx / 2, midZ = state.z + dz / 2;
		if (length < 0.05) {
			dx = self.getUUID().equals(s.inviter) ? 1 : -1;
			dz = 0;
			length = 1;
		}
		dx /= length;
		dz /= length;
		double orbit = s.type == EmoteType.DUO_DANCE ? Math.PI * 4 * ease((t - 12) / (span(s.type) - 26f)) : 0;
		double cos = Math.cos(orbit), sin = Math.sin(orbit);
		double ox = dx * cos - dz * sin, oz = dx * sin + dz * cos, half = distance(s.type) / 2;
		state.x += (midX - ox * half - state.x) * blend;
		state.z += (midZ - oz * half - state.z) * blend;
		state.bodyRot += Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-ox, oz)) - state.bodyRot) * Math.min(1, blend * 1.5f);
		state.yRot *= 1 - blend;
		state.xRot *= 1 - blend;
		if (s.type == EmoteType.HIGH_FIVE && t > 24 && t < 44) state.y += 0.14 * Math.abs(Math.sin((t - 24) * Math.PI / 10));
		if (s.type == EmoteType.DUO_DANCE) state.y += 0.05 * Math.abs(Math.sin(t * 0.52)) * blend;
	}

	/** Poses the model of a player in a two-player emote. */
	public static void apply(HumanoidModel<?> m, AvatarRenderState state) {
		if (SESSIONS.isEmpty()) return;
		var level = Minecraft.getInstance().level;
		if (level == null || !(level.getEntity(state.id) instanceof Player player)) return;
		Session s = SESSIONS.get(player.getUUID());
		if (s == null) return;
		float t = s.time(), k = Math.min(smoother(t / 7), smoother((span(s.type) - t) / 7));
		if (k <= 0) return;
		switch (s.type) {
			case HIGH_FIVE -> {
				float hit = t < 10 ? 0 : t < 16 ? ease((t - 10) / 6) : t < 21 ? 1 : 1 - ease((t - 21) / 5);
				float cheer = ease((t - 22) / 6) * ease((46 - t) / 5);
				float arm = Mth.lerp(hit, -2.7f * (t < 10 ? ease(t / 8) : 1), -1.95f);
				set(m.rightArm, Mth.lerp(cheer, arm, -2.9f), meet(arm) * hit * (1 - cheer), 0.25f * cheer, k);
				set(m.leftArm, Mth.lerp(cheer, 0.15f, -2.9f), 0, -0.25f * cheer, k);
				set(m.head, -0.12f * cheer, 0, 0, k);
			}
			case FIST_BUMP -> {
				float hit = 0;
				for (int at : CHECK_HITS) hit = Math.max(hit, ease(1 - Math.abs(t - at) / 6));
				float end = ease((t - 42) / 8) * ease((68 - t) / 6);
				float arm = Mth.lerp(hit, -0.95f, -1.5f);
				set(m.rightArm, Mth.lerp(end, arm, -2.3f), meet(arm) * hit * (1 - end), 0.75f * end, k);
				set(m.leftArm, -0.5f * end, 0, -0.35f * end, k);
				set(m.head, 0.12f * hit - 0.1f * end, 0, 0, k);
			}
			case DUO_DANCE -> {
				float step = Mth.sin(t * 0.52f), sway = 0.12f * Mth.sin(t * 0.26f);
				set(m.rightArm, -1.25f + sway, 0, 0.04f, k);
				set(m.leftArm, -1.25f - sway, 0, -0.04f, k);
				set(m.rightLeg, 0.38f * step, 0, 0.04f, k);
				set(m.leftLeg, -0.38f * step, 0, -0.04f, k);
				set(m.head, 0.04f, 0, 0.1f * Mth.sin(t * 0.26f), k);
			}
			case DUO_HUG -> {
				float in = ease((t - 6) / 12);
				float pat = t > 34 && t < 70 ? 0.12f * Math.abs(Mth.sin((t - 34) * 0.44f)) : 0;
				set(m.rightArm, Mth.lerp(in, -1.2f, -1.72f) + pat, Mth.lerp(in, 0.35f, -0.3f), 0, k);
				set(m.leftArm, Mth.lerp(in, -1.2f, -1.02f), Mth.lerp(in, -0.35f, 0.3f), 0, k);
				set(m.head, 0.12f * in, 0, 0.16f * in, k);
			}
			case PIGGYBACK -> {
				if (player.getUUID().equals(s.inviter)) {
					set(m.rightArm, 0.5f, 0, 0.22f, k);
					set(m.leftArm, 0.5f, 0, -0.22f, k);
				} else {
					float swing = 0.08f * Mth.sin(t * 0.3f);
					set(m.rightArm, -1.25f, -0.28f, 0, k);
					set(m.leftArm, -1.25f, 0.28f, 0, k);
					set(m.rightLeg, -1.15f + swing, 0.42f, 0.1f, k);
					set(m.leftLeg, -1.15f - swing, -0.42f, -0.1f, k);
					set(m.head, 0, 0, 0.1f * Mth.sin(t * 0.15f), k);
				}
			}
			default -> {
				boolean shaking = t < 46;
				float arm = shaking ? -1 + 0.55f * (float) Math.abs(Math.sin((t - 10) * Math.PI / 12)) * ease((t - 8) / 4) : Mth.lerp(ease((t - 46) / 4), -1, -1.5f);
				set(m.rightArm, arm, shaking ? -0.35f : 0, 0, k);
				set(m.leftArm, shaking ? -0.85f : Mth.lerp(ease((t - 46) / 6), -0.85f, 0), shaking ? 0.55f : 0, 0, k);
				set(m.head, shaking ? 0.22f : 0, 0, 0, k);
			}
		}
		m.body.yRot = Mth.lerp(k, m.body.yRot, 0);
		// Breathing, so nobody freezes like a statue between two gestures.
		float slow = Mth.sin(t * 0.13f), late = Mth.sin(t * 0.13f + 1.1f);
		m.head.xRot += 0.035f * late * k;
		m.head.yRot += 0.07f * Mth.sin(t * 0.071f) * Mth.sin(t * 0.029f + 0.7f) * k;
		m.rightArm.zRot += (0.035f + 0.025f * slow) * k;
		m.leftArm.zRot -= (0.035f + 0.025f * slow) * k;
		m.body.xRot += 0.015f * slow * k;
	}

	/** Turns the arm inwards so both hands touch in the middle. */
	private static float meet(float arm) {
		float s = Mth.sin(arm);
		return s > -0.51f ? -1.4f : (float) Math.asin(0.5f / s);
	}

	private static void set(ModelPart part, float x, float y, float z, float k) {
		part.xRot = Mth.lerp(k, part.xRot, x);
		part.yRot = Mth.lerp(k, part.yRot, y);
		part.zRot = Mth.lerp(k, part.zRot, z);
	}

	private static float ease(float v) {
		return dev.nocturne.client.fx.Ease.ease(v);
	}

	private static float smoother(float v) {
		v = Math.clamp(v, 0, 1);
		return v * v * v * (v * (v * 6 - 15) + 10);
	}
}
