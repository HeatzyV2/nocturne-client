package dev.nocturne.client.ui.components;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Subtle interface feedback using the game's own UI click (respects the user's volume settings). */
public final class UiSounds {
	private UiSounds() {
	}

	/** A soft crystal note, for moving through the main menu. */
	public static void note(float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch, 0.35f));
	}

	public static void click() {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, 0.18f));
	}
}
