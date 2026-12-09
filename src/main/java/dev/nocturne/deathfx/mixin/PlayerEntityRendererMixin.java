package dev.nocturne.deathfx.mixin;

import dev.nocturne.deathfx.render.corpse.DeadPlayerManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = AvatarRenderer.class, priority = 1100)
public abstract class PlayerEntityRendererMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/Avatar;D)Z", at = @At("HEAD"), cancellable = true)
   private void moonDeath$hideLabelWhenDead(Avatar player, double squaredDistanceToCamera, CallbackInfoReturnable<Boolean> cir) {
      if (player instanceof AbstractClientPlayer clientPlayer && DeadPlayerManager.getInstance().shouldSuppressVanillaPlayer(clientPlayer)) {
         cir.setReturnValue(false);
      }
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
      at = @At("TAIL")
   )
   private void moonDeath$suppressVanillaDeadRender(Avatar player, AvatarRenderState state, float tickDelta, CallbackInfo ci) {
      if (player instanceof AbstractClientPlayer clientPlayer && DeadPlayerManager.getInstance().shouldSuppressVanillaPlayer(clientPlayer)) {
         state.isInvisible = true;
         state.isInvisibleToPlayer = true;
         state.isSpectator = true;
         state.displayFireAnimation = false;
         state.nameTag = null;
         state.scoreText = null;
         state.leashStates = null;
         state.scale = 0.0F;
         state.ageScale = 0.0F;
         state.outlineColor = 0;
         state.shadowRadius = 0.0F;
         state.shadowPieces.clear();
      }
   }
}
