package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class GraveyardDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.6F;
   private final KeyframeTrack track;

   public GraveyardDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.15F)).build();
      SkeletonPose alarmedLook = SkeletonPose.builder()
         .head(10.0F, -38.0F, 0.0F)
         .torso(6.0F, -18.0F, 0.0F)
         .leftArm(-28.0F, 10.0F, -18.0F)
         .rightArm(-36.0F, -12.0F, 16.0F)
         .leftLeg(-6.0F, 0.0F, -3.0F)
         .rightLeg(8.0F, 0.0F, 3.0F)
         .graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.15F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose corneredHorror = SkeletonPose.builder()
         .head(14.0F, -48.0F, -6.0F)
         .torso(-8.0F, -24.0F, -4.0F)
         .leftArm(-68.0F, -12.0F, -32.0F)
         .rightArm(-74.0F, 10.0F, 32.0F)
         .leftLeg(-14.0F, 0.0F, -6.0F)
         .rightLeg(14.0F, 0.0F, 6.0F)
         .bodyOffset(0.08F, 0.0F, -0.1F)
         .graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.33F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose grabbedByUndead = SkeletonPose.builder()
         .head(-18.0F, -30.0F, -12.0F)
         .torso(-14.0F, -20.0F, -8.0F)
         .leftArm(-128.0F, -10.0F, -26.0F)
         .rightArm(-118.0F, 12.0F, 26.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, 32.0F, 0.0F, -12.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 44.0F, 0.0F, 14.0F))
         .bodyOffset(-0.35F, 0.02F, -0.06F)
         .bodyRotation(10.0F, -26.0F, -14.0F)
         .graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.49F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose pulledOverGrave = SkeletonPose.builder()
         .head(-22.0F, -26.0F, -10.0F)
         .torso(-18.0F, -16.0F, -6.0F)
         .leftArm(-148.0F, 0.0F, -24.0F)
         .rightArm(-142.0F, 0.0F, 24.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, 38.0F, 0.0F, -14.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 52.0F, 0.0F, 16.0F))
         .bodyOffset(-1.12F, -0.25F, -0.22F)
         .bodyRotation(14.0F, -34.0F, -14.0F)
         .graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.63F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose draggedUnderground = SkeletonPose.builder()
         .head(-28.0F, -20.0F, -8.0F)
         .torso(-20.0F, -12.0F, -4.0F)
         .leftArm(-162.0F, 0.0F, -18.0F)
         .rightArm(-158.0F, 0.0F, 18.0F)
         .leftLeg(28.0F, 0.0F, -10.0F)
         .rightLeg(36.0F, 0.0F, 10.0F)
         .bodyOffset(-1.25F, -1.05F, -0.25F)
         .bodyRotation(18.0F, -38.0F, -12.0F)
         .bodyScale(0.55F)
         .alpha(0.0F)
         .graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.79F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose gravesDisappear = draggedUnderground.toBuilder().graveyardProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.55F, alarmedLook, Easing.EASE_OUT_QUAD)
         .add(1.2F, corneredHorror, Easing.EASE_IN_OUT_CUBIC)
         .add(1.75F, grabbedByUndead, Easing.EASE_IN_QUAD)
         .add(2.25F, pulledOverGrave, Easing.EASE_IN_QUAD)
         .add(2.85F, draggedUnderground, Easing.EASE_IN_OUT_SINE)
         .add(3.6F, gravesDisappear, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.GRAVEYARD;
   }

   @Override
   public float getDurationSeconds() {
      return 3.6F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
