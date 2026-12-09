package dev.nocturne.deathfx.mixin;

import dev.nocturne.deathfx.render.environment.RubyEnvironmentController;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightTexture.class)
public abstract class LightmapTextureManagerMixin {
   @Shadow
   private boolean updateLightTexture;

   @Inject(method = "updateLightTexture", at = @At("HEAD"))
   private void moonDeath$forceUpdateDuringRubyFinisher(float tickProgress, CallbackInfo ci) {
      if (RubyEnvironmentController.getInstance().shouldRefreshLightmap()) {
         this.updateLightTexture = true;
      }
   }
}
