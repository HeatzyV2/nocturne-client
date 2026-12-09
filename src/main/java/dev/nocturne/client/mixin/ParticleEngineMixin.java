package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Particle Customization: filters particle types and thins out particles locally. Purely visual. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
	private void nocturne$filterType(ParticleOptions options, double x, double y, double z, double dx, double dy, double dz,
									 CallbackInfoReturnable<Particle> cir) {
		if (Hooks.particles != null && Hooks.particles.isHidden(options)) cir.setReturnValue(null);
	}

	@Inject(method = "add", at = @At("HEAD"), cancellable = true)
	private void nocturne$density(Particle particle, CallbackInfo ci) {
		if (Hooks.particles != null && Hooks.particles.shouldDrop()) ci.cancel();
	}
}
