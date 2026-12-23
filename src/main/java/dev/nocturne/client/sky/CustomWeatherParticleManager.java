package dev.nocturne.client.sky;

import dev.nocturne.client.config.NocturneClientConfig;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.particles.ParticleTypes;

public final class CustomWeatherParticleManager {
   private static final Random RNG = new Random();
   private static long flashAt = 0L;
   private static long nextFlash = 0L;

   private CustomWeatherParticleManager() {
   }

   public static void tick(Minecraft mc) {
      if (!dev.nocturne.client.core.PerformanceMode.active() && mc != null && mc.level != null && mc.player != null && !mc.isPaused()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         if (mode != CustomWeatherMode.SERVER && mode != CustomWeatherMode.CLEAR && mode != CustomWeatherMode.RAIN && mode != CustomWeatherMode.THUNDER) {
            double px = mc.player.getX();
            double py = mc.player.getY();
            double pz = mc.player.getZ();
            switch (mode) {
               case SNOW:
                  for (int i = 0; i < 6; i++) {
                     double x = px + (RNG.nextDouble() - 0.5) * 28.0;
                     double y = py + 5.0 + RNG.nextDouble() * 11.0;
                     double z = pz + (RNG.nextDouble() - 0.5) * 28.0;
                     mc.level
                        .addParticle(
                           ParticleTypes.SNOWFLAKE, x, y, z, (RNG.nextDouble() - 0.5) * 0.04, -0.07 - RNG.nextDouble() * 0.05, (RNG.nextDouble() - 0.5) * 0.04
                        );
                  }
                  break;
               case BLIZZARD:
                  for (int i = 0; i < 16; i++) {
                     double x = px + (RNG.nextDouble() - 0.5) * 26.0;
                     double y = py + 3.0 + RNG.nextDouble() * 11.0;
                     double z = pz + (RNG.nextDouble() - 0.5) * 26.0;
                     mc.level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, 0.28 + RNG.nextDouble() * 0.14, -0.14 - RNG.nextDouble() * 0.08, 0.12);
                  }
                  break;
               case EMBERS:
                  for (int i = 0; i < 5; i++) {
                     double x = px + (RNG.nextDouble() - 0.5) * 24.0;
                     double y = py - 1.0 + RNG.nextDouble() * 9.0;
                     double z = pz + (RNG.nextDouble() - 0.5) * 24.0;
                     if (RNG.nextFloat() < 0.35F) {
                        mc.level
                           .addParticle(
                              ParticleTypes.FLAME, x, y, z, (RNG.nextDouble() - 0.5) * 0.03, 0.05 + RNG.nextDouble() * 0.05, (RNG.nextDouble() - 0.5) * 0.03
                           );
                     } else {
                        mc.level
                           .addParticle(
                              ParticleTypes.ASH, x, y, z, (RNG.nextDouble() - 0.5) * 0.04, 0.04 + RNG.nextDouble() * 0.04, (RNG.nextDouble() - 0.5) * 0.04
                           );
                     }
                  }
                  break;
               case PETALS:
                  for (int i = 0; i < 5; i++) {
                     double x = px + (RNG.nextDouble() - 0.5) * 26.0;
                     double y = py + 5.0 + RNG.nextDouble() * 10.0;
                     double z = pz + (RNG.nextDouble() - 0.5) * 26.0;
                     mc.level.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, 0.04 + RNG.nextDouble() * 0.04, -0.05, (RNG.nextDouble() - 0.5) * 0.04);
                  }
                  break;
               case FIREFLIES:
                  if (RNG.nextFloat() < 0.65F) {
                     for (int i = 0; i < 2; i++) {
                        double x = px + (RNG.nextDouble() - 0.5) * 24.0;
                        double y = py + 0.5 + RNG.nextDouble() * 7.0;
                        double z = pz + (RNG.nextDouble() - 0.5) * 24.0;
                        mc.level
                           .addParticle(
                              ParticleTypes.END_ROD,
                              x,
                              y,
                              z,
                              (RNG.nextDouble() - 0.5) * 0.03,
                              0.015 + (RNG.nextDouble() - 0.5) * 0.02,
                              (RNG.nextDouble() - 0.5) * 0.03
                           );
                     }
                  }
            }
         }
      }
   }

   public static void renderHudOverlay(GuiGraphics context) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null && mc.player != null && !mc.options.hideGui) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         if (mode == CustomWeatherMode.THUNDER) {
            int topY = LyricsFlowWeatherRenderer.effectiveRoofY(mc.level, mc.player.getBlockX(), mc.player.getBlockZ(), mc.player.getBlockY() - 2);
            if (!(mc.player.getEyeY() < topY)) {
               long now = System.currentTimeMillis();
               if (now > nextFlash) {
                  flashAt = now;
                  nextFlash = now + 5000L + RNG.nextInt(9000);
               }

               long elapsed = now - flashAt;
               if (elapsed >= 0L && elapsed < 600L) {
                  float alpha;
                  if (elapsed < 90L) {
                     alpha = 0.32F;
                  } else if (elapsed < 180L) {
                     alpha = 0.05F;
                  } else if (elapsed < 260L) {
                     alpha = 0.22F;
                  } else {
                     alpha = 0.22F * (1.0F - (float)(elapsed - 260L) / 340.0F);
                  }

                  int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
                  if (a > 0) {
                     int argb = a << 24 | 15266047;
                     context.fill(0, 0, context.guiWidth(), context.guiHeight(), argb);
                  }
               }
            }
         }
      }
   }
}
