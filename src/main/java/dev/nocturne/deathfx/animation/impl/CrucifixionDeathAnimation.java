package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class CrucifixionDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.3F;
   private final KeyframeTrack track;

   public CrucifixionDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().crossProp(PropPose.world(0.0F, 6.0F, 4.2F, 0.0F, 0.0F, 0.0F, 0.85F, 0.0F)).build();
      SkeletonPose rising = SkeletonPose.builder()
         .head(-12.0F, 0.0F, 0.0F)
         .torso(-3.0F, 0.0F, 0.0F)
         .leftArm(0.0F, 0.0F, -38.0F)
         .rightArm(0.0F, 0.0F, 38.0F)
         .leftLeg(8.0F, 0.0F, -2.0F)
         .rightLeg(8.0F, 0.0F, 2.0F)
         .bodyOffset(0.0F, 0.36F, 0.0F)
         .crossProp(PropPose.world(0.0F, 0.0F, 4.2F, 0.0F, 0.0F, 0.0F, 1.0F, 0.85F))
         .build();
      SkeletonPose crucifiedSpread = SkeletonPose.builder()
         .head(-4.0F, 0.0F, 0.0F)
         .torso(-4.0F, 0.0F, 0.0F)
         .leftArm(-2.0F, 0.0F, -90.0F)
         .rightArm(-2.0F, 0.0F, 90.0F)
         .leftLeg(4.0F, 0.0F, -1.5F)
         .rightLeg(4.0F, 0.0F, 1.5F)
         .bodyOffset(0.0F, 0.72F, 0.0F)
         .crossProp(PropPose.world(0.0F, 0.0F, 4.2F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose headBowed = SkeletonPose.builder()
         .head(42.0F, 0.0F, 10.0F)
         .torso(-4.0F, 0.0F, 0.0F)
         .leftArm(-2.0F, 0.0F, -90.0F)
         .rightArm(-2.0F, 0.0F, 90.0F)
         .leftLeg(5.0F, 0.0F, -1.5F)
         .rightLeg(5.0F, 0.0F, 1.5F)
         .bodyOffset(0.0F, 0.72F, 0.0F)
         .crossProp(PropPose.world(0.0F, 0.0F, 4.2F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose dissolved = headBowed.toBuilder()
         .bodyOffset(0.0F, 0.82F, 0.0F)
         .alpha(0.0F)
         .crossProp(PropPose.world(0.0F, 0.0F, 4.2F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F))
         .build();
      this.track = KeyframeTrack.builder(0.1F)
         .add(0.0F, start, Easing.EASE_IN_OUT_SINE)
         .add(0.75F, rising, Easing.EASE_OUT_CUBIC)
         .add(1.45F, crucifiedSpread, Easing.EASE_IN_OUT_SINE)
         .add(2.15F, headBowed, Easing.LINEAR)
         .add(2.55F, headBowed, Easing.EASE_IN_OUT_CUBIC)
         .add(3.3F, dissolved, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.CRUCIFIXION;
   }

   @Override
   public float getDurationSeconds() {
      return 3.3F;
   }

   @Override
   public boolean isLevitating() {
      return true;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
