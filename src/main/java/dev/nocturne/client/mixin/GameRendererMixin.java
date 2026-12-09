package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Zoom: divides the world field of view (not the hand's) by the current zoom factor. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
	private void nocturne$zoom(Camera camera, float partialTick, boolean useFovSetting, CallbackInfoReturnable<Float> cir) {
		if (!useFovSetting || Hooks.zoom == null) return;
		float factor = Hooks.zoom.fovDivisor(partialTick);
		if (factor != 1f) cir.setReturnValue(cir.getReturnValueF() / factor);
	}

	/** Hurt cam: scales the damage tilt (third Axis.rotationDegrees call in bobHurt; the death roll is untouched). */
	@ModifyArg(method = "bobHurt", at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 2))
	private float nocturne$hurtTilt(float degrees) {
		return Hooks.lowFire == null ? degrees : Hooks.lowFire.hurtTilt(degrees);
	}
}
