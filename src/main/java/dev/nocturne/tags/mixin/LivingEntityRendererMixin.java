package dev.nocturne.tags.mixin;

import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.sync.HierarchySyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
   @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
   private void allowSelfNameTagInThirdPerson(LivingEntity entity, double squaredDistanceToCamera, CallbackInfoReturnable<Boolean> cir) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && entity == client.player) {
         NocturneTagsConfig config = NocturneTagsConfig.getInstance();
         if (config.isEnabled() && config.isForceSelfThirdPersonNameTag()) {
            if (client.options.getCameraType().isFirstPerson()) {
               cir.setReturnValue(false);
            } else if (!entity.isVehicle() && !HierarchySyncManager.getInstance().hasCustomServerPlaqueAbove(entity)) {
               boolean notInvisible = !entity.isInvisibleTo(client.player);
               cir.setReturnValue(notInvisible && squaredDistanceToCamera < 4096.0);
            } else {
               cir.setReturnValue(false);
            }
         }
      }
   }
}
