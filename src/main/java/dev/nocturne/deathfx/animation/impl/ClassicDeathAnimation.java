package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class ClassicDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 1.35F;

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.CLASSIC;
   }

   @Override
   public float getDurationSeconds() {
      return 1.35F;
   }

   @Override
   public boolean isVanillaClassic() {
      return true;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      float tTicks = Math.max(0.0F, Math.min(20.0F, elapsedSeconds * 20.0F));
      float progress = 0.0F;
      if (tTicks > 1.0F) {
         progress = (float)Math.sqrt(Math.max(0.0F, (tTicks - 1.0F) / 20.0F * 1.6F));
         if (progress > 1.0F) {
            progress = 1.0F;
         }
      }

      return SkeletonPose.builder().bodyRotation(0.0F, 0.0F, 90.0F * progress).bodyOffset(0.0F, 0.14F * progress, 0.0F).build();
   }
}
