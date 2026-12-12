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
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      float original = cir.getReturnValueF();
      if (!changingFov) {
         int handFov = cfg.getCustomHandFov();
         if (handFov > 0) {
            // Vanilla starts the separate hand projection at 70 degrees.
            cir.setReturnValue(Mth.clamp(original * handFov / 70.0F, 15.0F, 175.0F));
         }
         return;
      }

      float fov = original;
      if (cfg.isCustomFovEnabled()) {
         float customFov = cfg.getCustomFovValue();
         if (cfg.isCustomFovDisableDynamic()) {
            fov = customFov;
         } else {
            float vanillaBase = Math.max(30.0F, Minecraft.getInstance().options.fov().get().floatValue());
            fov = Mth.clamp(customFov * original / vanillaBase, 15.0F, 175.0F);
         }
      }

      float zoomed = ZoomController.getInstance().applyFov(fov);
      if (Math.abs(zoomed - original) > 0.001F) {
         cir.setReturnValue(zoomed);
      }
   }
}
