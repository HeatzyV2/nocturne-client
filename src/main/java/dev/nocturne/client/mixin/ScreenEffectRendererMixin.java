package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Low Fire: moves the two first-person fire sprites down and fades them. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@Inject(method = "renderFire", at = @At("HEAD"), cancellable = true)
	private static void nocturne$noFire(CallbackInfo ci) {
		if (Hooks.lowFire != null && Hooks.lowFire.hidesFire()) ci.cancel();
	}

	@Inject(method = "renderWater", at = @At("HEAD"), cancellable = true)
	private static void nocturne$noWaterOverlay(CallbackInfo ci) {
		if (Hooks.clearWater != null && Hooks.clearWater.isEnabled() && Hooks.clearWater.hideOverlay.value()) ci.cancel();
	}

	@ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
	private static float nocturne$fireY(float y) {
		return Hooks.lowFire == null ? y : Hooks.lowFire.fireY(y);
	}

	@ModifyConstant(method = "renderFire", constant = @Constant(floatValue = 0.9F))
	private static float nocturne$fireAlpha(float alpha) {
		return Hooks.lowFire == null ? alpha : Hooks.lowFire.fireAlpha(alpha);
	}
}
