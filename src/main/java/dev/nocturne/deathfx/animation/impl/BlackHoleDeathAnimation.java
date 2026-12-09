package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class BlackHoleDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 2.85F;
   private final KeyframeTrack track;

   public BlackHoleDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.08F, 0.15F)).build();
      SkeletonPose pulledBack = SkeletonPose.builder()
         .head(-28.0F, 0.0F, 0.0F)
         .torso(-14.0F, 0.0F, 0.0F)
         .leftArm(-115.0F, 0.0F, -18.0F)
         .rightArm(-115.0F, 0.0F, 18.0F)
         .leftLeg(18.0F, 0.0F, -4.0F)
         .rightLeg(20.0F, 0.0F, 4.0F)
         .bodyOffset(0.0F, 0.34F, -0.22F)
         .bodyRotation(-28.0F, 0.0F, 0.0F)
         .bodyScale(0.95F)
         .bodyStretch(1.25F)
         .blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.12F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose stretchedIntoHole = SkeletonPose.builder()
         .head(-45.0F, 0.0F, 0.0F)
         .torso(-20.0F, 0.0F, 0.0F)
         .leftArm(-168.0F, 0.0F, -6.0F)
         .rightArm(-168.0F, 0.0F, 6.0F)
         .leftLeg(24.0F, 0.0F, -3.0F)
         .rightLeg(24.0F, 0.0F, 3.0F)
         .bodyOffset(0.0F, 0.94F, -0.52F)
         .bodyRotation(-66.0F, 0.0F, 0.0F)
         .bodyScale(0.58F)
         .bodyStretch(2.45F)
         .alpha(0.86F)
         .blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.36F, 0.0F, 0.0F, 1.06F, 1.0F))
         .build();
      SkeletonPose swallowed = SkeletonPose.builder()
         .head(-52.0F, 0.0F, 0.0F)
         .torso(-24.0F, 0.0F, 0.0F)
         .leftArm(-175.0F, 0.0F, -4.0F)
         .rightArm(-175.0F, 0.0F, 4.0F)
         .leftLeg(28.0F, 0.0F, -2.0F)
         .rightLeg(28.0F, 0.0F, 2.0F)
         .bodyOffset(0.0F, 1.125F, -0.6875F)
         .bodyRotation(-74.0F, 0.0F, 0.0F)
         .bodyScale(0.01F)
         .bodyStretch(3.4F)
         .alpha(0.0F)
         .blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.54F, 0.0F, 0.0F, 1.08F, 1.0F))
         .build();
      SkeletonPose lingeringVoid = swallowed.toBuilder().blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.84F, 0.0F, 0.0F, 1.1F, 1.0F)).build();
      SkeletonPose collapsed = swallowed.toBuilder().blackHoleProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.02F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.22F, pulledBack, Easing.EASE_IN_OUT_SINE)
         .add(0.68F, stretchedIntoHole, Easing.EASE_IN_CUBIC)
         .add(1.05F, swallowed, Easing.LINEAR)
         .add(2.05F, lingeringVoid, Easing.EASE_IN_CUBIC)
         .add(2.85F, collapsed, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.BLACK_HOLE;
   }

   @Override
   public float getDurationSeconds() {
      return 2.85F;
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
