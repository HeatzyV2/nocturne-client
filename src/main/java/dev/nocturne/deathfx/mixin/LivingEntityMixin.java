package dev.nocturne.deathfx.mixin;

import dev.nocturne.client.cosmos.Executions;
import dev.nocturne.deathfx.render.corpse.DeadPlayerManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Shadow
   public abstract float getHealth();

   @Inject(method = "die", at = @At("HEAD"))
   private void moonDeath$onDeath(DamageSource damageSource, CallbackInfo ci) {
      if ((Object)this instanceof AbstractClientPlayer player && player.level().isClientSide()) {
         DeadPlayerManager.getInstance().onPlayerDeath(player);
      }
   }

   @Inject(method = "handleEntityEvent", at = @At("HEAD"))
   private void moonDeath$onHandleStatus(byte status, CallbackInfo ci) {
      if (status == 3 && (Object)this instanceof AbstractClientPlayer player && player.level().isClientSide()) {
         DeadPlayerManager.getInstance().onPlayerDeath(player);
      }
   }

   /** Cosmos: no puff of smoke on top of an execution. */
   @Inject(method = "makePoofParticles", at = @At("HEAD"), cancellable = true)
   private void nocturne$noPoof(CallbackInfo ci) {
      if (Executions.hides((LivingEntity)(Object)this)) ci.cancel();
   }

   @Inject(method = "onSyncedDataUpdated", at = @At("TAIL"))
   private void moonDeath$onTrackedDataSet(EntityDataAccessor<?> data, CallbackInfo ci) {
      if ((Object)this instanceof AbstractClientPlayer player && player.level().isClientSide() && this.getHealth() <= 0.0F) {
         DeadPlayerManager.getInstance().onPlayerDeath(player);
      }
   }

   @Inject(method = "tickDeath", at = @At("HEAD"))
   private void moonDeath$onUpdatePostDeath(CallbackInfo ci) {
      if ((Object)this instanceof AbstractClientPlayer player && player.level().isClientSide()) {
         DeadPlayerManager.getInstance().onPlayerDeath(player);
      }
   }
}
