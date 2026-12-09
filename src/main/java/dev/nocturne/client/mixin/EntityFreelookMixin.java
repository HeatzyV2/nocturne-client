package dev.nocturne.client.mixin;

import dev.nocturne.client.freelook.FreelookController;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityFreelookMixin {
   @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
   private void nocturne$interceptFreelookLook(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && (Object)this == mc.player && FreelookController.getInstance().isActive()) {
         FreelookController.getInstance().addLookDelta(cursorDeltaX, cursorDeltaY);
         ci.cancel();
      }
   }
}
