package dev.nocturne.client.mixin;

import dev.nocturne.client.sky.CustomSkyDomeRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class SkyRenderingMixin {
   @Unique
   private static boolean nocturne$renderedCustomSky;

   @Inject(method = "renderSkyDisc", at = @At("HEAD"), cancellable = true)
   private void nocturne$renderCustomSkyDome(int color, CallbackInfo ci) {
      nocturne$renderedCustomSky = CustomSkyDomeRenderer.renderDome();
      if (nocturne$renderedCustomSky) {
         ci.cancel();
      }
   }

   @Inject(method = "renderDarkDisc", at = @At("HEAD"), cancellable = true)
   private void nocturne$suppressDarkSky(CallbackInfo ci) {
      if (nocturne$renderedCustomSky) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSunMoonAndStars", at = @At("HEAD"), cancellable = true)
   private void nocturne$suppressCelestialBodies(CallbackInfo ci) {
      if (nocturne$renderedCustomSky) {
         ci.cancel();
      }
   }

   @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
   private void nocturne$suppressGlowingSky(CallbackInfo ci) {
      if (nocturne$renderedCustomSky) {
         ci.cancel();
      }
   }
}
