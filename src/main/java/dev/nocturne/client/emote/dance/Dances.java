package dev.nocturne.client.emote.dance;

import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/**
 * Glue between Nocturne's synced emotes and the 67Client dances: local music, automatic third person, the end of a
 * dance, cancelling it on action, the confetti finale, and the pose applied to every dancing player's model.
 */
public final class Dances {
	private static final EmoteConfetti CONFETTI = new EmoteConfetti();
	private static DanceSound music;
	private static CameraType cameraBefore;
	private static boolean confettiFired;

	private Dances() {
	}

	/** Draws the paper confetti; called once at startup. */
	public static void register() {
		net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.END_MAIN.register(context -> {
			if (CONFETTI.pieces().isEmpty() || context.matrices() == null) return;
			if (context.consumers() instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers) {
				EmoteConfettiRenderer.render(buffers, context.matrices(), context.worldState().cameraRenderState.pos, CONFETTI);
			}
		});
	}

	/** Called whenever the local emote changes. */
	public static void onLocalEmote(EmoteType now) {
		Minecraft mc = Minecraft.getInstance();
		if (music != null) mc.getSoundManager().stop(music);
		music = null;
		confettiFired = false;
		Dance dance = now.dance();
		if (dance == null) {
			thirdPerson(false);
			return;
		}
		if (dance.animation() == Dance.Animation.ORANGE_JUSTICE) OrangeJusticeAnimation.prepare();
		thirdPerson(true);
		if (dance.music() != null) {
			music = new DanceSound(dance.music(), 0.75F);
			mc.getSoundManager().play(music);
		}
	}

	/** Shows you from behind during an emote, then gives your camera back. */
	public static void thirdPerson(boolean on) {
		var options = Minecraft.getInstance().options;
		if (on) {
			if (cameraBefore == null && options.getCameraType() != CameraType.THIRD_PERSON_BACK) {
				cameraBefore = options.getCameraType();
				options.setCameraType(CameraType.THIRD_PERSON_BACK);
			}
			return;
		}
		if (cameraBefore != null && options.getCameraType() == CameraType.THIRD_PERSON_BACK) options.setCameraType(cameraBefore);
		cameraBefore = null;
	}

	/** Ends the local dance when it is over or when the player acts. */
	public static void tick(Minecraft mc, EmoteManager emotes) {
		CONFETTI.tick(mc);
		if (mc.player == null) return;
		EmoteType type = emotes.getLocalEmote();
		Dance dance = type.dance();
		EmoteManager.PlayerEmoteState st = emotes.getState(mc.player.getUUID());
		if (dance == null || st == null) return;
		long elapsed = System.currentTimeMillis() - st.startedAtMs;
		if (dance.animation() == Dance.Animation.JERKING_OFF && !confettiFired && elapsed >= 11_200L) {
			CONFETTI.burst(mc);
			confettiFired = true;
		}
		var o = mc.options;
		boolean moved = o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown() || o.keyJump.isDown();
		boolean acted = o.keyAttack.isDown() || o.keyUse.isDown() || mc.player.hurtTime > 0 || mc.player.isPassenger() || !mc.player.isAlive();
		if (elapsed >= dance.durationMs() || acted || moved && !dance.walkable()) emotes.setLocalEmote(EmoteType.NONE);
	}

	/** Whether a remote dance has run its full length. */
	public static boolean finished(EmoteManager.PlayerEmoteState st, long now) {
		Dance dance = st.type.dance();
		return dance != null && now - st.startedAtMs >= dance.durationMs();
	}

	/** Poses any player that is dancing. */
	public static void apply(HumanoidModel<?> model, AvatarRenderState state) {
		EmoteManager.PlayerEmoteState st = EmoteManager.getInstance().getStateByEntityId(state.id);
		Dance dance = st == null ? null : st.type.dance();
		if (dance == null) return;
		float elapsed = (System.currentTimeMillis() - st.startedAtMs) / 1000.0F;
		float remaining = dance.durationMs() / 1000.0F - elapsed;
		boolean reference = dance.animation() == Dance.Animation.LUSH_LIFE || dance.animation() == Dance.Animation.TWERKING;
		float entry = dance.animation() == Dance.Animation.HOPPIN_DIH ? 0.08F : reference ? 0.1F : 0.24F;
		float fadeIn = smooth(Math.clamp(elapsed / entry, 0.0F, 1.0F));
		float fadeOut = smooth(Math.clamp(remaining / (reference ? 0.08F : 0.34F), 0.0F, 1.0F));
		EmoteAnimator.apply(model, dance.animation(), elapsed, dance.bpm(), Math.min(fadeIn, fadeOut));
	}

	/** The paper-confetti dance has empty hands. */
	public static boolean hidesHeldItems(int entityId) {
		return EmoteManager.getInstance().getEmoteByEntityId(entityId) == EmoteType.JERKING_OFF;
	}

	private static float smooth(float v) {
		return v * v * (3.0F - 2.0F * v);
	}
}
