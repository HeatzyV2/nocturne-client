package dev.nocturne.client.mixin;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.sky.CustomWeatherMode;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class WorldWeatherMixin {
   @Shadow
   public abstract boolean isClientSide();

   @Inject(method = "getRainLevel", at = @At("HEAD"), cancellable = true)
   private void nocturne$overrideRainGradient(float delta, CallbackInfoReturnable<Float> cir) {
      if (this.isClientSide()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         if (mode == CustomWeatherMode.CLEAR) {
            cir.setReturnValue(0.0F);
         } else if (mode == CustomWeatherMode.RAIN || mode == CustomWeatherMode.THUNDER || mode == CustomWeatherMode.SNOW || mode == CustomWeatherMode.BLIZZARD
            )
          {
            cir.setReturnValue(1.0F);
         }
      }
   }

   @Inject(method = "getThunderLevel", at = @At("HEAD"), cancellable = true)
   private void nocturne$overrideThunderGradient(float delta, CallbackInfoReturnable<Float> cir) {
      if (this.isClientSide()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         if (mode == CustomWeatherMode.CLEAR || mode == CustomWeatherMode.RAIN) {
            cir.setReturnValue(0.0F);
         } else if (mode == CustomWeatherMode.THUNDER) {
            cir.setReturnValue(1.0F);
         }
      }
   }
}
