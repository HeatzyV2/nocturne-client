package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	/** updateBuffer arguments 3 to 6: environment start/end, render distance start/end. */
	@ModifyArgs(method = "setupFog", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/FogRenderer;updateBuffer(Ljava/nio/ByteBuffer;ILorg/joml/Vector4f;FFFFFF)V"))
	private void nocturne$fog(Args args, Camera camera, int distance, DeltaTracker delta, float darken, ClientLevel level) {
		FogType fluid = camera.getFluidInCamera();
		float scale = 1.0F;
		if (fluid == FogType.WATER && Hooks.clearWater != null && Hooks.clearWater.isEnabled()) {
			scale = Hooks.clearWater.visibility.floatValue();
		} else if (fluid == FogType.NONE && Hooks.noFog != null && Hooks.noFog.isEnabled() && !(camera.entity() instanceof LivingEntity living
				&& (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS)))) {
			float amount = Hooks.noFog.amount.floatValue();
			scale = amount <= 0.0F ? 1.0E6F : 1.0F / amount;
		}
		if (scale != 1.0F) for (int i = 3; i <= 6; i++) args.set(i, args.<Float>get(i) * scale);
	}
}
