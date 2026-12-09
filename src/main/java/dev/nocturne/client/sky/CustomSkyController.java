package dev.nocturne.client.sky;

import dev.nocturne.deathfx.render.environment.RubyEnvironmentController;
import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;

public final class CustomSkyController {
   private static final CustomSkyController INSTANCE = new CustomSkyController();

   private CustomSkyController() {
   }

   public static CustomSkyController getInstance() {
      return INSTANCE;
   }

   public Object modifyAttribute(EnvironmentAttribute<?> attribute, Object baseValue) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isCustomSkyEnabled() && baseValue != null) {
         CustomSkyTheme theme = cfg.getCustomSkyTheme();
         if (theme == null) {
            return baseValue;
         } else if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
            return RubyEnvironmentController.lerpColorPreservingAlpha(color, theme.getSkyRgb(), 0.96F);
         } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
            return RubyEnvironmentController.lerpColorPreservingAlpha(color, theme.getFogRgb(), 0.88F);
         } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
            return RubyEnvironmentController.lerpColorPreservingAlpha(color, theme.getCloudRgb(), 0.92F);
         } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
            return RubyEnvironmentController.lerpColorPreservingAlpha(color, theme.getSunriseRgb(), 0.92F);
         } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
            return RubyEnvironmentController.lerpColorPreservingAlpha(color, theme.getSkyLightRgb(), theme.getLightBlend());
         } else if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS && baseValue instanceof Float stars) {
            float target = theme.getStarBrightness();
            return target > 0.0F ? Math.max(stars, target) : stars;
         } else {
            return baseValue;
         }
      } else {
         return baseValue;
      }
   }
}
