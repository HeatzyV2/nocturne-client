package dev.nocturne.client.mixin;

import dev.nocturne.client.freelook.FreelookController;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Camera.class)
public abstract class CameraFreelookMixin {
   @Shadow
   protected abstract void setRotation(float var1, float var2);

   @Redirect(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"))
   private void nocturne$applyFreelookRotation(
      Camera instance, float yaw, float pitch, Level area, Entity focusedEntity, boolean thirdPerson, boolean inverseView, float tickProgress
   ) {
      FreelookController fl = FreelookController.getInstance();
      if (fl.isActive()) {
         this.setRotation(fl.getCameraYaw(), fl.getCameraPitch());
      } else {
         this.setRotation(yaw, pitch);
      }
   }
}
