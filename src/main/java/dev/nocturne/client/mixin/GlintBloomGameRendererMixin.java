package dev.nocturne.client.mixin;

import dev.nocturne.client.glint.GlintBloomPostProcessor;
import dev.nocturne.client.saturation.SaturationPostProcessor;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GlintBloomGameRendererMixin {
   @Inject(
      method = "render",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V",
         shift = Shift.BEFORE
      )
   )
   private void nocturne$beforeRenderWorld(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
      GlintBloomPostProcessor.beginFrame();
   }

   @Inject(
      method = "render",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = Shift.AFTER)
   )
   private void nocturne$afterRenderWorld(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
      GlintBloomPostProcessor.render();
      SaturationPostProcessor.render();
   }

   @Inject(method = "render", at = @At("TAIL"))
   private void nocturne$afterFrame(DeltaTracker tickCounter, boolean tick, CallbackInfo ci) {
      GlintBloomPostProcessor.endFrame();
   }
}
