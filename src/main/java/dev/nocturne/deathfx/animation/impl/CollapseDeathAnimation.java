package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class CollapseDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 2.15F;
   private final KeyframeTrack track;

   public CollapseDeathAnimation() {
      SkeletonPose legsGiveOut = SkeletonPose.builder()
         .head(20.0F, -8.0F, -6.0F)
         .torso(PartPose.of(0.0F, 6.2F, 0.5F, 24.0F, -6.0F, -8.0F))
         .leftArm(-28.0F, 8.0F, -18.0F)
         .rightArm(-22.0F, -8.0F, 22.0F)
         .leftLeg(PartPose.of(0.0F, -1.0F, -2.5F, -52.0F, 0.0F, -12.0F))
         .rightLeg(PartPose.of(0.0F, -0.5F, 2.0F, 46.0F, 0.0F, 14.0F))
         .bodyOffset(0.0F, 0.0F, 0.0F)
         .bodyRotation(10.0F, -4.0F, -8.0F)
         .build();
      SkeletonPose slumping = SkeletonPose.builder()
         .head(34.0F, -12.0F, -12.0F)
         .torso(PartPose.of(0.0F, 9.4F, 1.0F, 46.0F, -10.0F, -16.0F))
         .leftArm(-56.0F, 4.0F, -34.0F)
         .rightArm(-44.0F, -12.0F, 36.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, -68.0F, 0.0F, -18.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 58.0F, 0.0F, 18.0F))
         .bodyOffset(-0.04F, 0.02F, 0.08F)
         .bodyRotation(44.0F, -8.0F, -24.0F)
         .build();
      SkeletonPose heavyImpact = SkeletonPose.builder()
         .head(14.0F, -18.0F, -16.0F)
         .torso(0.0F, -6.0F, -6.0F)
         .leftArm(-118.0F, -12.0F, -52.0F)
         .rightArm(-88.0F, 14.0F, 48.0F)
         .leftLeg(-28.0F, -8.0F, -16.0F)
         .rightLeg(12.0F, 10.0F, 20.0F)
         .bodyOffset(-0.08F, 0.16F, 0.18F)
         .bodyRotation(80.0F, -12.0F, -32.0F)
         .build();
      SkeletonPose naturalRest = SkeletonPose.builder()
         .head(10.0F, -22.0F, -18.0F)
         .torso(0.0F, -4.0F, -4.0F)
         .leftArm(-104.0F, -8.0F, -44.0F)
         .rightArm(-72.0F, 10.0F, 38.0F)
         .leftLeg(-18.0F, -6.0F, -12.0F)
         .rightLeg(8.0F, 8.0F, 16.0F)
         .bodyOffset(-0.08F, 0.16F, 0.18F)
         .bodyRotation(82.0F, -12.0F, -34.0F)
         .build();
      SkeletonPose fadedOut = naturalRest.toBuilder().alpha(0.0F).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, SkeletonPose.STANDING, Easing.EASE_IN_CUBIC)
         .add(0.32F, legsGiveOut, Easing.EASE_IN_QUAD)
         .add(0.76F, slumping, Easing.EASE_IN_QUAD)
         .add(1.18F, heavyImpact, Easing.EASE_OUT_BOUNCE)
         .add(1.48F, naturalRest, Easing.LINEAR)
         .add(1.82F, naturalRest, Easing.EASE_IN_OUT_CUBIC)
         .add(2.15F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.COLLAPSE;
   }

   @Override
   public float getDurationSeconds() {
      return 2.15F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
