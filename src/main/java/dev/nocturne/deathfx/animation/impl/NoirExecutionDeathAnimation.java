package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class NoirExecutionDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.2F;
   private final KeyframeTrack track;

   public NoirExecutionDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.12F)).build();
      SkeletonPose kneeling = SkeletonPose.builder()
         .head(18.0F, 0.0F, 0.0F)
         .torso(PartPose.of(0.0F, 8.2F, 1.0F, 14.0F, 0.0F, 0.0F))
         .leftArm(-28.0F, 18.0F, -14.0F)
         .rightArm(-28.0F, -18.0F, 14.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 1.5F, 84.0F, 0.0F, -5.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 1.5F, 84.0F, 0.0F, 5.0F))
         .bodyOffset(0.0F, 0.0F, 0.02F)
         .noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.14F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose kneelingDread = kneeling.toBuilder()
         .head(24.0F, -5.0F, 0.0F)
         .noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.375F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose headshotSnap = SkeletonPose.builder()
         .head(48.0F, 10.0F, 8.0F)
         .torso(PartPose.of(0.0F, 9.0F, 0.0F, 42.0F, 8.0F, 6.0F))
         .leftArm(-46.0F, -16.0F, -38.0F)
         .rightArm(-42.0F, 16.0F, 38.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 1.5F, 86.0F, 0.0F, -6.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 1.5F, 86.0F, 0.0F, 6.0F))
         .bodyOffset(0.02F, 0.0F, 0.16F)
         .bodyRotation(24.0F, 6.0F, 4.0F)
         .noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.42F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose faceDownCollapse = SkeletonPose.builder()
         .head(-14.0F, 22.0F, 12.0F)
         .torso(PartPose.of(0.0F, 1.2F, 0.0F, 6.0F, 4.0F, 4.0F))
         .leftArm(-148.0F, -12.0F, -24.0F)
         .rightArm(-136.0F, 14.0F, 26.0F)
         .leftLeg(10.0F, -6.0F, -8.0F)
         .rightLeg(14.0F, 6.0F, 10.0F)
         .bodyOffset(0.04F, 0.16F, 0.42F)
         .bodyRotation(86.0F, 8.0F, 6.0F)
         .noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.56F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose holdExecuted = faceDownCollapse.toBuilder().noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.8F, 0.0F, 0.0F, 1.0F, 1.0F)).build();
      SkeletonPose fadedOut = holdExecuted.toBuilder().alpha(0.0F).noirProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.45F, kneeling, Easing.EASE_IN_OUT_SINE)
         .add(1.2F, kneelingDread, Easing.EASE_OUT_QUAD)
         .add(1.34F, headshotSnap, Easing.EASE_IN_QUAD)
         .add(1.78F, faceDownCollapse, Easing.EASE_OUT_BOUNCE)
         .add(2.55F, holdExecuted, Easing.EASE_IN_OUT_CUBIC)
         .add(3.2F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.NOIR_EXECUTION;
   }

   @Override
   public float getDurationSeconds() {
      return 3.2F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
