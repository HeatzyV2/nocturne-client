package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Crystal Pulse: a ripple on crystal explosions, optionally in place of the vanilla cloud and debris. */
@Mixin(ClientPacketListener.class)
public abstract class CrystalExplosionMixin {
	private static final String ADD_PARTICLE = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V";
	private static final String TRACK_EFFECTS = "Lnet/minecraft/client/multiplayer/ClientLevel;trackExplosionEffects(Lnet/minecraft/world/phys/Vec3;FILnet/minecraft/util/random/WeightedList;)V";

	@Inject(method = "handleExplosion", at = @At(value = "INVOKE", target = ADD_PARTICLE))
	private void nocturne$crystalImpact(ClientboundExplodePacket packet, CallbackInfo ci, @Share("crystalClean") LocalBooleanRef clean) {
		if (Hooks.crystalPulse == null || !Hooks.crystalPulse.isEnabled()) return;
		clean.set(Hooks.crystalPulse.cleansExplosion(Hooks.crystalPulse.onExplosion(packet.center())));
	}

	@WrapWithCondition(method = "handleExplosion", at = @At(value = "INVOKE", target = ADD_PARTICLE))
	private boolean nocturne$cleanCrystalCloud(ClientLevel level, ParticleOptions particle, double x, double y, double z,
			double vx, double vy, double vz, @Share("crystalClean") LocalBooleanRef clean) {
		return !clean.get();
	}

	@WrapWithCondition(method = "handleExplosion", at = @At(value = "INVOKE", target = TRACK_EFFECTS))
	private boolean nocturne$cleanCrystalDebris(ClientLevel level, Vec3 center, float radius, int blocks,
			WeightedList<ExplosionParticleInfo> particles, @Share("crystalClean") LocalBooleanRef clean) {
		return !clean.get();
	}
}
