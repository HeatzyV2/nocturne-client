package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Fullbright: raises the lightmap's night-vision factor (4th value written to the LightmapInfo uniform). This is
 * exactly the brightening the game applies for the Night Vision effect, so it is compatible with the vanilla
 * renderer and nothing has to be restored: when the module is off the vanilla value passes through unchanged.
 */
@Mixin(LightTexture.class)
public abstract class LightTextureMixin {
	@ModifyArg(method = "updateLightTexture", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/buffers/Std140Builder;putFloat(F)Lcom/mojang/blaze3d/buffers/Std140Builder;", ordinal = 3))
	private float nocturne$fullbright(float nightVision) {
		return Hooks.fullbright == null ? nightVision : Math.max(nightVision, Hooks.fullbright.strength());
	}
}
