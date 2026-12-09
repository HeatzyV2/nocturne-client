package dev.nocturne.client.mixin;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.sky.CustomWeatherMode;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome.Precipitation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WeatherEffectRenderer.class)
public abstract class WeatherRenderingMixin {
   @Inject(method = "getPrecipitationAt", at = @At("HEAD"), cancellable = true)
   private void nocturne$overridePrecipitationType(Level world, BlockPos pos, CallbackInfoReturnable<Precipitation> cir) {
      if (world != null && world.isClientSide()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         switch (mode) {
            case RAIN:
            case THUNDER:
               cir.setReturnValue(Precipitation.RAIN);
               break;
            case SNOW:
            case BLIZZARD:
               cir.setReturnValue(Precipitation.SNOW);
               break;
            case CLEAR:
               cir.setReturnValue(Precipitation.NONE);
         }
      }
   }
}
