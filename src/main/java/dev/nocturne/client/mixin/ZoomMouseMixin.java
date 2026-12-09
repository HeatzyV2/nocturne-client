package dev.nocturne.client.mixin;

import dev.nocturne.client.zoom.ZoomController;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class ZoomMouseMixin {
   @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
   private void nocturne$onZoomScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
      if (ZoomController.getInstance().onMouseScroll(vertical)) {
         ci.cancel();
      }
   }
}
