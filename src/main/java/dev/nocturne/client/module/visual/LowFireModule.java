package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/**
 * Lowers and fades the on-screen fire overlay and scales the camera tilt when taking damage
 * (see ScreenEffectRendererMixin and GameRendererMixin). Purely cosmetic: nothing about the game state changes.
 */
public final class LowFireModule extends Module {
	private final dev.nocturne.client.module.setting.BoolSetting hideFire = settings.bool("hide_fire", false);
	private final NumberSetting fireHeight = settings.number("fire_height", 0.35, 0.0, 0.6, 0.05);
	private final NumberSetting fireOpacity = settings.number("fire_opacity", 0.6, 0.1, 1.0, 0.05);
	private final NumberSetting hurtCam = settings.number("hurt_cam", 0.0, 0.0, 1.0, 0.05);

	public LowFireModule() {
		super("low_fire", ModuleCategory.VISUAL, Icons.FLAME, false);
	}

	public boolean hidesFire() {
		return isEnabled() && hideFire.value();
	}

	/** Vertical offset of the fire sprites (vanilla is -0.3). */
	public float fireY(float vanilla) {
		return isEnabled() ? vanilla - fireHeight.floatValue() : vanilla;
	}

	public float fireAlpha(float vanilla) {
		return isEnabled() ? vanilla * fireOpacity.floatValue() : vanilla;
	}

	/** Multiplier of the damage tilt, on top of the vanilla accessibility option. */
	public float hurtTilt(float vanilla) {
		return isEnabled() ? vanilla * hurtCam.floatValue() : vanilla;
	}
}
