package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class ReaperDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.1F;
   private final KeyframeTrack track;

   public ReaperDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.1F)).build();
      SkeletonPose cowerBeforeReaper = SkeletonPose.builder()
         .head(12.0F, -26.0F, -8.0F)
         .torso(8.0F, -14.0F, 0.0F)
         .leftArm(-36.0F, 12.0F, -22.0F)
         .rightArm(-32.0F, -12.0F, 22.0F)
         .leftLeg(-6.0F, 0.0F, -3.0F)
         .rightLeg(8.0F, 0.0F, 3.0F)
         .reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.16F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose scytheCleaved = SkeletonPose.builder()
         .head(28.0F, 32.0F, 18.0F)
         .torso(PartPose.of(0.0F, 3.5F, 0.5F, 24.0F, 26.0F, 14.0F))
         .leftArm(-75.0F, -18.0F, -48.0F)
         .rightArm(-58.0F, 16.0F, 42.0F)
         .leftLeg(-14.0F, 0.0F, -6.0F)
         .rightLeg(16.0F, 0.0F, 6.0F)
         .bodyOffset(-0.1F, 0.0F, 0.12F)
         .bodyRotation(18.0F, 14.0F, 12.0F)
         .reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.24F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose dropToKnees = SkeletonPose.builder()
         .head(36.0F, 22.0F, 14.0F)
         .torso(PartPose.of(0.0F, 9.2F, 1.2F, 46.0F, 12.0F, 10.0F))
         .leftArm(-54.0F, 4.0F, -24.0F)
         .rightArm(-44.0F, -4.0F, 24.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 1.0F, -72.0F, 0.0F, -12.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 1.0F, 64.0F, 0.0F, 14.0F))
         .bodyOffset(-0.11F, 0.02F, 0.18F)
         .bodyRotation(46.0F, 10.0F, 16.0F)
         .reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.4F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose collapsedCorpse = SkeletonPose.builder()
         .head(14.0F, 26.0F, 18.0F)
         .torso(0.0F, 4.0F, 2.0F)
         .leftArm(-110.0F, -10.0F, -42.0F)
         .rightArm(-88.0F, 12.0F, 38.0F)
         .leftLeg(-18.0F, -8.0F, -14.0F)
         .rightLeg(12.0F, 8.0F, 16.0F)
         .bodyOffset(-0.12F, 0.16F, 0.22F)
         .bodyRotation(84.0F, 12.0F, 22.0F)
         .reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.56F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose holdShadowJudgment = collapsedCorpse.toBuilder().reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.78F, 0.0F, 0.0F, 1.0F, 1.0F)).build();
      SkeletonPose dissolvedInShadows = holdShadowJudgment.toBuilder()
         .alpha(0.0F)
         .reaperProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F))
         .build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.48F, cowerBeforeReaper, Easing.EASE_OUT_CUBIC)
         .add(0.64F, scytheCleaved, Easing.EASE_OUT_QUAD)
         .add(1.05F, dropToKnees, Easing.EASE_IN_QUAD)
         .add(1.5F, collapsedCorpse, Easing.EASE_OUT_BOUNCE)
         .add(2.35F, holdShadowJudgment, Easing.EASE_IN_OUT_CUBIC)
         .add(3.1F, dissolvedInShadows, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.REAPER;
   }

   @Override
   public float getDurationSeconds() {
      return 3.1F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
