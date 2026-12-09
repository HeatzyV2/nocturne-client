package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Low Fire: moves the two first-person fire sprites down and fades them. */
@Mixin(ScreenEffectRenderer.class)
public abstract class ScreenEffectRendererMixin {
	@ModifyArg(method = "renderFire", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"), index = 1)
	private static float nocturne$fireY(float y) {
		return Hooks.lowFire == null ? y : Hooks.lowFire.fireY(y);
	}

	@ModifyConstant(method = "renderFire", constant = @Constant(floatValue = 0.9F))
	private static float nocturne$fireAlpha(float alpha) {
		return Hooks.lowFire == null ? alpha : Hooks.lowFire.fireAlpha(alpha);
	}
}
