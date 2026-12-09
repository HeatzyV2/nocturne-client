package dev.nocturne.client.mixin;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.zoom.ZoomController;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class CustomFovGameRendererMixin {
   @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
   private void nocturne$overrideCustomFov(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
      if (changingFov) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         float fov = (Float)cir.getReturnValue();
         if (cfg.isCustomFovEnabled()) {
            float customFov = cfg.getCustomFovValue();
            if (cfg.isCustomFovDisableDynamic()) {
               fov = Mth.clamp(customFov, 15.0F, 175.0F);
            } else {
               Minecraft mc = Minecraft.getInstance();
               float vanillaBase = mc != null && mc.options != null ? Math.max(30.0F, mc.options.fov().get().floatValue()) : 70.0F;
               float dynamicRatio = fov / vanillaBase;
               fov = Mth.clamp(customFov * dynamicRatio, 15.0F, 175.0F);
            }
         }

         float zoomed = ZoomController.getInstance().applyFov(fov);
         if (Math.abs(zoomed - (Float)cir.getReturnValue()) > 0.001F) {
            cir.setReturnValue(zoomed);
         }
      }
   }
}
