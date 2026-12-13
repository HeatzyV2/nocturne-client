package dev.nocturne.client.emote.dance;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.jspecify.annotations.Nullable;

/**
 * A dance emote (ported from 67Client): its animation, tempo, length and music.
 * {@code walkable} dances keep playing while the player moves or jumps.
 */
public record Dance(Animation animation, float bpm, long durationMs, boolean walkable, @Nullable SoundEvent music) {
	public enum Animation {
		FAREX_PULL_MY_PEARL, TWERKING, SHUFFLE, WIZOX_BAN, LUSH_LIFE, HOPPIN_DIH, PASSINHO_DO_JAMAL, TAKE_THE_L, ORANGE_JUSTICE, JERKING_OFF
	}

	public static Dance of(Animation animation, float bpm, long durationMs, boolean walkable, @Nullable String music) {
		return new Dance(animation, bpm, durationMs, walkable,
				music == null ? null : SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "emote." + music)));
	}
}
