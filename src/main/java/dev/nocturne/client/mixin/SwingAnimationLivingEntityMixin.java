package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animations module, Rotate motion: a swing in progress is not restarted by the next click. */
@Mixin(LivingEntity.class)
public abstract class SwingAnimationLivingEntityMixin {
	@Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"), cancellable = true)
	private void nocturne$finishRotateSwing(InteractionHand hand, boolean broadcast, CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (Minecraft.getInstance().player == self && self.swinging
				&& Hooks.animations != null && Hooks.animations.isEnabled() && Hooks.animations.isRotateMotion()) {
			ci.cancel();
		}
	}
}
