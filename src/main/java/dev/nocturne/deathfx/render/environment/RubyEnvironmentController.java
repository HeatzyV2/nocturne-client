package dev.nocturne.deathfx.render.environment;

import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.render.corpse.DeadPlayerInstance;
import dev.nocturne.deathfx.render.corpse.DeadPlayerManager;
import dev.nocturne.deathfx.render.prop.GunPropModel;
import dev.nocturne.deathfx.render.prop.NoirExecutionPropModel;
import dev.nocturne.deathfx.render.prop.ThunderstormPropModel;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;

public final class RubyEnvironmentController {
   private static final RubyEnvironmentController INSTANCE = new RubyEnvironmentController();
   private static final long START_NS = System.nanoTime();
   private static final double FULL_INTENSITY_RADIUS = 20.0;
   private static final double MAX_RADIUS = 45.0;
   private static final int SKY_TARGET_RGB = 16711731;
   private static final int FOG_TARGET_RGB = 12386338;
   private static final int WATER_FOG_TARGET_RGB = 8912920;
   private static final int SUNRISE_TARGET_RGB = 16711748;
   private static final int CLOUD_TARGET_RGB = 16716872;
   private static final int SKY_LIGHT_TARGET_RGB = 4720662;
   private static final int SPACE_SKY_RGB = 328210;
   private static final int SPACE_FOG_RGB = 919078;
   private static final int SPACE_CLOUD_RGB = 1904957;
   private static final int SPACE_LIGHT_RGB = 5781688;
   private static final int STORM_SKY_RGB = 1251622;
   private static final int STORM_FOG_RGB = 1580846;
   private static final int STORM_CLOUD_RGB = 1975862;
   private static final int STORM_LIGHT_RGB = 6124441;
   private static final int LIGHTNING_FLASH_RGB = 15137023;
   private static final int GUNSHOT_SKY_RGB = 5378574;
   private static final int GUNSHOT_FOG_RGB = 4000778;
   private static final int GUNSHOT_CLOUD_RGB = 6953746;
   private static final int GUNSHOT_LIGHT_RGB = 16735290;
   private static final int REAPER_SKY_RGB = 854546;
   private static final int REAPER_FOG_RGB = 1183000;
   private static final int REAPER_CLOUD_RGB = 1708836;
   private static final int REAPER_LIGHT_RGB = 8003122;
   private static final int EVOKER_SKY_RGB = 1967411;
   private static final int EVOKER_FOG_RGB = 2754884;
   private static final int EVOKER_CLOUD_RGB = 4067680;
   private static final int EVOKER_LIGHT_RGB = 8922572;
   private float lastLightmapStrength = 0.0F;

   private RubyEnvironmentController() {
   }

   public static RubyEnvironmentController getInstance() {
      return INSTANCE;
   }

   public static float computeEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.3F || elapsedSeconds >= 3.35F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.85F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.3F) / 0.55F);
      } else if (elapsedSeconds <= 2.35F) {
         float holdT = elapsedSeconds - 0.85F;
         float cycle = (float) (Math.PI * 8.0 / 3.0);
         float pulse = 0.5F - 0.5F * (float)Math.cos(holdT * cycle);
         return 1.0F - 0.06F * pulse;
      } else {
         return 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.35F) / 1.0F);
      }
   }

   public static float computeBlackHoleEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.02F || elapsedSeconds >= 2.8F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.25F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.02F) / 0.23F);
      } else {
         return elapsedSeconds <= 2.25F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.25F) / 0.55F);
      }
   }

   public static float computeBlackHoleDistortionEnvelope(float elapsedSeconds) {
      if (Float.isFinite(elapsedSeconds) && !(elapsedSeconds <= 0.05F) && !(elapsedSeconds >= 2.65F)) {
         float suctionPeak = 0.0F;
         if (elapsedSeconds < 0.35F) {
            suctionPeak = Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.05F) / 0.3F);
         } else if (elapsedSeconds <= 1.15F) {
            suctionPeak = 1.0F;
         } else if (elapsedSeconds < 1.65F) {
            suctionPeak = 1.0F - 0.65F * Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 1.15F) / 0.5F);
         } else if (elapsedSeconds < 2.2F) {
            float implosion = (elapsedSeconds - 1.65F) / 0.55F;
            suctionPeak = 0.35F + 0.55F * (float)Math.sin(implosion * Math.PI);
         } else {
            suctionPeak = Math.max(0.0F, 0.35F * (1.0F - (elapsedSeconds - 2.2F) / 0.45F));
         }

         return Mth.clamp(suctionPeak, 0.0F, 1.0F);
      } else {
         return 0.0F;
      }
   }

   public static float computeStormEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.02F || elapsedSeconds >= 2.25F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.34F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.02F) / 0.32F);
      } else {
         return elapsedSeconds <= 1.35F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 1.35F) / 0.9F);
      }
   }

   public static float computeLightningFlashEnvelope(float elapsedSeconds) {
      return Float.isFinite(elapsedSeconds) && !(elapsedSeconds < 0.0F) && !(elapsedSeconds > 2.3F)
         ? ThunderstormPropModel.lightningFlashStrength(elapsedSeconds / 2.3F)
         : 0.0F;
   }

   public static float computeReaperEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.04F || elapsedSeconds >= 3.05F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.42F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.04F) / 0.38F);
      } else {
         return elapsedSeconds <= 2.35F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.35F) / 0.7F);
      }
   }

   public static float computeEvokerEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.15F || elapsedSeconds >= 3.1F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.7F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.15F) / 0.55F);
      } else {
         return elapsedSeconds <= 2.2F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.2F) / 0.9F);
      }
   }

   public static float computeNoirExecutionEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.08F || elapsedSeconds >= 3.15F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.48F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.08F) / 0.4F);
      } else {
         return elapsedSeconds <= 2.45F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.45F) / 0.7F);
      }
   }

   public static float computeGraveyardEnvelope(float elapsedSeconds) {
      if (!Float.isFinite(elapsedSeconds) || elapsedSeconds <= 0.06F || elapsedSeconds >= 3.55F) {
         return 0.0F;
      } else if (elapsedSeconds < 0.48F) {
         return Easing.EASE_OUT_CUBIC.apply((elapsedSeconds - 0.06F) / 0.42F);
      } else {
         return elapsedSeconds <= 2.85F ? 1.0F : 1.0F - Easing.EASE_IN_OUT_SINE.apply((elapsedSeconds - 2.85F) / 0.7F);
      }
   }

   public static float computeDistanceAttenuation(double distanceSq) {
      if (Double.isFinite(distanceSq) && !(distanceSq < 0.0)) {
         double dist = Math.sqrt(distanceSq);
         if (dist <= 20.0) {
            return 1.0F;
         }

         if (dist >= 45.0) {
            return 0.0F;
         }

         float norm = (float)((dist - 20.0) / 25.0);
         return Easing.SMOOTHSTEP.apply(1.0F - norm);
      } else {
         return 0.0F;
      }
   }

   public float getActiveIntensity() {
      return this.sampleDominantEnvironment().strength();
   }

   public float getGravitationalDistortionStrength() {
      return this.sampleDominantEnvironment().distortion();
   }

   public float getCameraShakeStrength() {
      return this.sampleDominantEnvironment().shake();
   }

   public float getVisualTimeSeconds() {
      return (float)(System.nanoTime() - START_NS) / 1.0E9F;
   }

   private RubyEnvironmentController.EnvironmentState sampleDominantEnvironment() {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.level != null && client.gameRenderer != null) {
         List<DeadPlayerInstance> corpses = DeadPlayerManager.getInstance().getActiveCorpsesSnapshot();
         if (corpses.isEmpty()) {
            return RubyEnvironmentController.EnvironmentState.NONE;
         }

         Camera camera = client.gameRenderer.getMainCamera();
         Vec3 camPos = camera != null ? camera.position() : null;
         float rubyPeak = 0.0F;
         float spacePeak = 0.0F;
         float distortionPeak = 0.0F;
         float stormPeak = 0.0F;
         float lightningFlashPeak = 0.0F;
         float gunFlashPeak = 0.0F;
         float reaperPeak = 0.0F;
         float reaperSlashPeak = 0.0F;
         float evokerPeak = 0.0F;
         float noirPeak = 0.0F;
         float noirShotFlash = 0.0F;
         float graveyardPeak = 0.0F;

         for (DeadPlayerInstance corpse : corpses) {
            if (corpse.getAnimation() != null) {
               DeathAnimationType type = corpse.getAnimation().getType();
               if (type == DeathAnimationType.RUBY_TREE
                  || type == DeathAnimationType.BLACK_HOLE
                  || type == DeathAnimationType.THUNDERSTORM
                  || type == DeathAnimationType.GUNSHOT
                  || type == DeathAnimationType.REAPER
                  || type == DeathAnimationType.EVOKER
                  || type == DeathAnimationType.NOIR_EXECUTION
                  || type == DeathAnimationType.GRAVEYARD) {
                  float distFactor = 1.0F;
                  if (camPos != null) {
                     double dx = corpse.getX() - camPos.x;
                     double dy = corpse.getY() + 1.0 - camPos.y;
                     double dz = corpse.getZ() - camPos.z;
                     distFactor = computeDistanceAttenuation(dx * dx + dy * dy + dz * dz);
                  }

                  if (!(distFactor <= 0.001F)) {
                     float elapsed = corpse.getElapsedSeconds();
                     if (type == DeathAnimationType.RUBY_TREE) {
                        rubyPeak = Math.max(rubyPeak, computeEnvelope(elapsed) * distFactor);
                     } else if (type == DeathAnimationType.BLACK_HOLE) {
                        spacePeak = Math.max(spacePeak, computeBlackHoleEnvelope(elapsed) * distFactor);
                        distortionPeak = Math.max(distortionPeak, computeBlackHoleDistortionEnvelope(elapsed) * distFactor);
                     } else if (type == DeathAnimationType.THUNDERSTORM) {
                        stormPeak = Math.max(stormPeak, computeStormEnvelope(elapsed) * distFactor);
                        lightningFlashPeak = Math.max(lightningFlashPeak, computeLightningFlashEnvelope(elapsed) * distFactor);
                     } else if (type == DeathAnimationType.REAPER) {
                        reaperPeak = Math.max(reaperPeak, computeReaperEnvelope(elapsed) * distFactor);
                        if (elapsed >= 0.56F && elapsed <= 0.85F) {
                           float s = (float)Math.sin((elapsed - 0.56F) / 0.29F * Math.PI);
                           reaperSlashPeak = Math.max(reaperSlashPeak, s * distFactor);
                        }
                     } else if (type == DeathAnimationType.EVOKER) {
                        evokerPeak = Math.max(evokerPeak, computeEvokerEnvelope(elapsed) * distFactor);
                     } else if (type == DeathAnimationType.NOIR_EXECUTION) {
                        noirPeak = Math.max(noirPeak, computeNoirExecutionEnvelope(elapsed) * distFactor);
                        noirShotFlash = Math.max(noirShotFlash, NoirExecutionPropModel.executionShotFlashStrength(elapsed) * distFactor);
                     } else if (type == DeathAnimationType.GRAVEYARD) {
                        graveyardPeak = Math.max(graveyardPeak, computeGraveyardEnvelope(elapsed) * distFactor);
                     } else {
                        gunFlashPeak = Math.max(gunFlashPeak, GunPropModel.gunshotFlashStrength(elapsed) * distFactor);
                     }
                  }
               }
            }
         }

         float shake = Math.max(lightningFlashPeak * 0.85F, Math.max(Math.max(gunFlashPeak * 0.55F, noirShotFlash * 0.65F), reaperSlashPeak * 0.55F));
         if (spacePeak >= rubyPeak
            && spacePeak >= stormPeak
            && spacePeak >= reaperPeak
            && spacePeak >= evokerPeak
            && spacePeak >= noirPeak
            && spacePeak >= graveyardPeak
            && spacePeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.BLACK_HOLE, spacePeak, 0.0F, distortionPeak, shake);
         } else if (evokerPeak >= rubyPeak
            && evokerPeak >= stormPeak
            && evokerPeak >= reaperPeak
            && evokerPeak >= noirPeak
            && evokerPeak >= graveyardPeak
            && evokerPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.EVOKER, evokerPeak, 0.0F, distortionPeak, shake);
         } else if (graveyardPeak >= rubyPeak
            && graveyardPeak >= stormPeak
            && graveyardPeak >= reaperPeak
            && graveyardPeak >= noirPeak
            && graveyardPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.GRAVEYARD, graveyardPeak, 0.0F, distortionPeak, shake);
         } else if (noirPeak >= rubyPeak && noirPeak >= stormPeak && noirPeak >= reaperPeak && noirPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.NOIR_EXECUTION, noirPeak, noirShotFlash, distortionPeak, shake);
         } else if (reaperPeak >= rubyPeak && reaperPeak >= stormPeak && reaperPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.REAPER, reaperPeak, reaperSlashPeak, distortionPeak, shake);
         } else if (stormPeak >= rubyPeak && stormPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.THUNDERSTORM, stormPeak, lightningFlashPeak, distortionPeak, shake);
         } else if (rubyPeak > 0.001F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.RUBY_TREE, rubyPeak, 0.0F, distortionPeak, shake);
         } else if (gunFlashPeak > 0.01F) {
            return new RubyEnvironmentController.EnvironmentState(DeathAnimationType.GUNSHOT, gunFlashPeak, gunFlashPeak, distortionPeak, shake);
         } else {
            return !(distortionPeak > 0.001F) && !(shake > 0.001F)
               ? RubyEnvironmentController.EnvironmentState.NONE
               : new RubyEnvironmentController.EnvironmentState(null, 0.0F, 0.0F, distortionPeak, shake);
         }
      } else {
         return RubyEnvironmentController.EnvironmentState.NONE;
      }
   }

   public boolean shouldRefreshLightmap() {
      float current = this.getActiveIntensity();
      boolean active = current > 0.001F;
      boolean transitioningBack = !active && this.lastLightmapStrength > 0.001F;
      this.lastLightmapStrength = current;
      return active || transitioningBack;
   }

   public Object modifyAttribute(EnvironmentAttribute<?> attribute, Object baseValue) {
      if (attribute != null && baseValue != null) {
         RubyEnvironmentController.EnvironmentState state = this.sampleDominantEnvironment();
         if (state.type != null && !(state.strength <= 0.001F)) {
            return switch (state.type) {
               case RUBY_TREE -> this.modifyRubyTreeAttribute(attribute, baseValue, state.strength);
               case BLACK_HOLE -> this.modifyBlackHoleAttribute(attribute, baseValue, state.strength);
               case THUNDERSTORM -> this.modifyStormAttribute(attribute, baseValue, state.strength, state.flash);
               case GUNSHOT -> this.modifyGunshotAttribute(attribute, baseValue, state.flash);
               case REAPER -> this.modifyReaperAttribute(attribute, baseValue, state.strength, state.flash);
               case EVOKER -> this.modifyEvokerAttribute(attribute, baseValue, state.strength);
               case NOIR_EXECUTION -> this.modifyNoirExecutionAttribute(attribute, baseValue, state.strength, state.flash);
               case GRAVEYARD -> this.modifyGraveyardAttribute(attribute, baseValue, state.strength);
               default -> baseValue;
            };
         } else {
            return baseValue;
         }
      } else {
         return baseValue;
      }
   }

   private Object modifyRubyTreeAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity) {
      float balanced = intensity * 0.98F;
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return this.shiftSkyColor(color, balanced);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return this.shiftFogColor(color, balanced);
      } else if (attribute == EnvironmentAttributes.WATER_FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 8912920, balanced * 0.95F);
      } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 16711748, balanced * 0.95F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 16716872, balanced * 0.95F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return this.shiftSkyLightColor(color, balanced);
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 10.0F);
         return startDist + (targetStart - startDist) * intensity * 0.55F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 58.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.55F;
      } else {
         return baseValue;
      }
   }

   private Object modifyReaperAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity, float slashFlash) {
      float time = this.getVisualTimeSeconds();
      float wave = 0.5F + 0.5F * (float)Math.sin(time * Math.PI * 8.0);
      float jitter = (float)Math.sin(time * 37.3) > 0.3F ? 0.35F : 0.0F;
      float flicker = clamp01(wave + jitter);
      int strobeSky = lerpColorPreservingAlpha(131332, 9308698, flicker);
      int strobeFog = lerpColorPreservingAlpha(262406, 6424340, flicker);
      int strobeCloud = lerpColorPreservingAlpha(393736, 7866648, flicker);
      int subduedLight = lerpColorPreservingAlpha(524546, 2360328, flicker);
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeFog, intensity * 0.92F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeCloud, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, subduedLight, intensity * 0.35F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && baseValue instanceof Float factor) {
         float minFactor = 0.16F + 0.12F * flicker;
         return factor + (minFactor - factor) * intensity * 0.45F;
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 10.0F);
         return startDist + (targetStart - startDist) * intensity * 0.55F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 60.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.55F;
      } else {
         return baseValue;
      }
   }

   private Object modifyEvokerAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity) {
      float time = this.getVisualTimeSeconds();
      float wave = 0.5F + 0.5F * (float)Math.sin(time * Math.PI * 10.0);
      float jitter = (float)Math.sin(time * 43.7) > 0.25F ? 0.35F : 0.0F;
      float flicker = clamp01(wave + jitter);
      int strobeSky = lerpColorPreservingAlpha(1573672, 9049820, flicker);
      int strobeFog = lerpColorPreservingAlpha(2032948, 7475128, flicker);
      int strobeCloud = lerpColorPreservingAlpha(2623554, 8394187, flicker);
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeFog, intensity * 0.9F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeCloud, intensity * 0.92F);
      } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.9F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 4919910, intensity * 0.35F);
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 18.0F);
         return startDist + (targetStart - startDist) * intensity * 0.4F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 75.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.4F;
      } else {
         return baseValue;
      }
   }

   private Object modifyNoirExecutionAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity, float shotFlash) {
      float time = this.getVisualTimeSeconds();
      float wave = 0.5F + 0.5F * (float)Math.sin(time * Math.PI * 10.0);
      float jitter = (float)Math.sin(time * 41.9) > 0.28F ? 0.35F : 0.0F;
      float flicker = clamp01(wave + jitter);
      int strobeSky = lerpColorPreservingAlpha(721412, 12061726, flicker);
      int strobeFog = lerpColorPreservingAlpha(1049350, 9177624, flicker);
      int strobeCloud = lerpColorPreservingAlpha(1442825, 10489117, flicker);
      if (shotFlash > 0.01F) {
         strobeSky = lerpColorPreservingAlpha(strobeSky, 16718382, shotFlash * 0.85F);
         strobeFog = lerpColorPreservingAlpha(strobeFog, 14160934, shotFlash * 0.75F);
         strobeCloud = lerpColorPreservingAlpha(strobeCloud, 16721980, shotFlash * 0.85F);
      }

      int subduedLight = lerpColorPreservingAlpha(655875, 3278347, flicker);
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeFog, intensity * 0.9F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeCloud, intensity * 0.94F);
      } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.92F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, subduedLight, intensity * 0.32F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && baseValue instanceof Float factor) {
         float minFactor = 0.2F + 0.1F * flicker;
         return factor + (minFactor - factor) * intensity * 0.4F;
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 14.0F);
         return startDist + (targetStart - startDist) * intensity * 0.45F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 68.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.45F;
      } else {
         return baseValue;
      }
   }

   private Object modifyGraveyardAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity) {
      float time = this.getVisualTimeSeconds();
      float wave = 0.5F + 0.5F * (float)Math.sin(time * Math.PI * 9.0);
      float jitter = (float)Math.sin(time * 47.1) > 0.25F ? 0.38F : 0.0F;
      float flicker = clamp01(wave + jitter);
      int strobeSky = lerpColorPreservingAlpha(198680, 1333480, flicker);
      int strobeFog = lerpColorPreservingAlpha(396836, 1066168, flicker);
      int strobeCloud = lerpColorPreservingAlpha(595506, 1794790, flicker);
      int subduedLight = lerpColorPreservingAlpha(264730, 663368, flicker);
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeFog, intensity * 0.9F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeCloud, intensity * 0.94F);
      } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, strobeSky, intensity * 0.9F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, subduedLight, intensity * 0.32F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && baseValue instanceof Float factor) {
         float minFactor = 0.22F + 0.12F * flicker;
         return factor + (minFactor - factor) * intensity * 0.42F;
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 16.0F);
         return startDist + (targetStart - startDist) * intensity * 0.42F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 72.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.42F;
      } else {
         return baseValue;
      }
   }

   private Object modifyBlackHoleAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity) {
      if (attribute == EnvironmentAttributes.STAR_BRIGHTNESS && baseValue instanceof Float stars) {
         return Math.max(stars, intensity);
      } else if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 328210, intensity * 0.97F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 919078, intensity * 0.95F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 1904957, intensity * 0.94F);
      } else if (attribute == EnvironmentAttributes.SUNRISE_SUNSET_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 328210, intensity * 0.92F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 5781688, intensity * 0.92F);
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && baseValue instanceof Float factor) {
         return factor + (0.18F - factor) * intensity * 0.92F;
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 5.0F);
         return startDist + (targetStart - startDist) * intensity * 0.82F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 44.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.82F;
      } else {
         return baseValue;
      }
   }

   private Object modifyStormAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float intensity, float flash) {
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         int dark = lerpColorPreservingAlpha(color, 1251622, intensity * 0.94F);
         return flash > 0.001F ? lerpColorPreservingAlpha(dark, 15137023, flash * 0.84F) : dark;
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         int dark = lerpColorPreservingAlpha(color, 1580846, intensity * 0.9F);
         return flash > 0.001F ? lerpColorPreservingAlpha(dark, 15137023, flash * 0.72F) : dark;
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         int dark = lerpColorPreservingAlpha(color, 1975862, intensity * 0.94F);
         return flash > 0.001F ? lerpColorPreservingAlpha(dark, 15137023, flash * 0.88F) : dark;
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color) {
         int dark = lerpColorPreservingAlpha(color, 6124441, intensity * 0.84F);
         return flash > 0.001F ? lerpColorPreservingAlpha(dark, 15137023, flash * 0.92F) : dark;
      } else if (attribute == EnvironmentAttributes.SKY_LIGHT_FACTOR && baseValue instanceof Float factor) {
         float darkened = factor + (0.36F - factor) * intensity * 0.85F;
         return darkened + (1.0F - darkened) * flash * 0.95F;
      } else if (attribute == EnvironmentAttributes.FOG_START_DISTANCE && baseValue instanceof Float startDist) {
         float targetStart = Math.min(startDist, 8.0F);
         return startDist + (targetStart - startDist) * intensity * 0.65F;
      } else if (attribute == EnvironmentAttributes.FOG_END_DISTANCE && baseValue instanceof Float endDist) {
         float targetEnd = Math.min(endDist, 64.0F);
         return endDist + (targetEnd - endDist) * intensity * 0.65F;
      } else {
         return baseValue;
      }
   }

   private Object modifyGunshotAttribute(EnvironmentAttribute<?> attribute, Object baseValue, float flash) {
      if (attribute == EnvironmentAttributes.SKY_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 5378574, flash * 0.65F);
      } else if (attribute == EnvironmentAttributes.FOG_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 4000778, flash * 0.65F);
      } else if (attribute == EnvironmentAttributes.CLOUD_COLOR && baseValue instanceof Integer color) {
         return lerpColorPreservingAlpha(color, 6953746, flash * 0.62F);
      } else {
         return attribute == EnvironmentAttributes.SKY_LIGHT_COLOR && baseValue instanceof Integer color
            ? lerpColorPreservingAlpha(color, 16735290, flash * 0.85F)
            : baseValue;
      }
   }

   public int shiftSkyColor(int baseColor, float intensity) {
      return lerpColorPreservingAlpha(baseColor, 16711731, clamp01(intensity) * 0.98F);
   }

   public int shiftFogColor(int baseColor, float intensity) {
      return lerpColorPreservingAlpha(baseColor, 12386338, clamp01(intensity) * 0.98F);
   }

   public int shiftSkyLightColor(int baseColor, float intensity) {
      return lerpColorPreservingAlpha(baseColor, 4720662, clamp01(intensity) * 0.35F);
   }

   public static int lerpColorPreservingAlpha(int startColor, int targetRgb, float t) {
      float k = clamp01(t);
      if (k <= 0.0F) {
         return startColor;
      }

      int a = startColor >>> 24 & 0xFF;
      int sr = startColor >>> 16 & 0xFF;
      int sg = startColor >>> 8 & 0xFF;
      int sb = startColor & 0xFF;
      int tr = targetRgb >>> 16 & 0xFF;
      int tg = targetRgb >>> 8 & 0xFF;
      int tb = targetRgb & 0xFF;
      int r = clampByte(Math.round(sr + (tr - sr) * k));
      int g = clampByte(Math.round(sg + (tg - sg) * k));
      int b = clampByte(Math.round(sb + (tb - sb) * k));
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(value) ? value : 0.0F));
   }

   private static int clampByte(int value) {
      return Math.max(0, Math.min(255, value));
   }

   private record EnvironmentState(DeathAnimationType type, float strength, float flash, float distortion, float shake) {
      static final RubyEnvironmentController.EnvironmentState NONE = new RubyEnvironmentController.EnvironmentState(null, 0.0F, 0.0F, 0.0F, 0.0F);
   }
}
