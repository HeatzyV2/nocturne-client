package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.sky.CustomSkyDomeRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.world.level.MoonPhase;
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
   private void nocturne$suppressCelestialBodies(PoseStack pose, float sun, float moon, float starAngle, MoonPhase phase, float rain, float stars, CallbackInfo ci) {
      if (nocturne$renderedCustomSky) {
         if (Hooks.cosmos != null) Hooks.cosmos.renderSky(sun, 0, rain);
         ci.cancel();
      }
   }

   /** Cosmos: the planets are in front of the stars, behind the clouds and the world. */
   @Inject(method = "renderSunMoonAndStars", at = @At("RETURN"))
   private void nocturne$giantSky(PoseStack pose, float sun, float moon, float starAngle, MoonPhase phase, float rain, float stars, CallbackInfo ci) {
      if (Hooks.cosmos != null) Hooks.cosmos.renderSky(sun, 1 - Math.clamp(stars * 2, 0, 1), rain);
   }

   @Inject(method = "renderEndSky", at = @At("RETURN"))
   private void nocturne$giantEndSky(CallbackInfo ci) {
      if (Hooks.cosmos != null) Hooks.cosmos.renderSky((float) Math.PI, 0, 1);
   }

   @Inject(method = "renderSunriseAndSunset", at = @At("HEAD"), cancellable = true)
   private void nocturne$suppressGlowingSky(CallbackInfo ci) {
      if (nocturne$renderedCustomSky) {
         ci.cancel();
      }
   }
}
