package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class NetheriteSwordDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 2.85F;
   private static final float SWORD_SCALE = 1.15F;
   private final KeyframeTrack track;

   public NetheriteSwordDeathAnimation() {
      SkeletonPose stagger = SkeletonPose.builder()
         .head(-4.0F, 0.0F, -2.0F)
         .torso(PartPose.of(0.0F, 2.2F, 0.2F, 10.0F, 0.0F, 0.0F))
         .leftArm(-12.0F, 0.0F, -10.0F)
         .rightArm(-12.0F, 0.0F, 10.0F)
         .leftLeg(-24.0F, 0.0F, -3.0F)
         .rightLeg(14.0F, 0.0F, 3.0F)
         .build();
      SkeletonPose kneelingReady = SkeletonPose.builder()
         .head(-12.0F, 0.0F, 0.0F)
         .torso(PartPose.of(0.0F, 8.2F, 1.0F, 12.0F, 0.0F, 0.0F))
         .leftArm(-14.0F, 4.0F, -10.0F)
         .rightArm(-14.0F, -4.0F, 10.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 1.5F, 84.0F, 0.0F, -5.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 1.5F, 84.0F, 0.0F, 5.0F))
         .bodyOffset(0.0F, 0.0F, 0.02F)
         .swordProp(PropPose.world(0.0F, -20.0F, -1.5F, 0.0F, 0.0F, 0.0F, 1.15F, 0.0F))
         .build();
      SkeletonPose swordAppeared = kneelingReady.toBuilder().swordProp(PropPose.world(0.0F, -20.0F, -1.5F, 0.0F, 0.0F, 0.0F, 1.15F, 1.0F)).build();
      SkeletonPose impactDetached = kneelingReady.toBuilder().swordProp(PropPose.world(0.0F, 4.46F, -1.5F, 0.0F, 0.0F, 0.0F, 1.15F, 1.0F)).build();
      SkeletonPose impactAttached = kneelingReady.toBuilder().swordProp(PropPose.attached(0.0F, -4.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.15F, 1.0F)).build();
      SkeletonPose crushedOnKnees = SkeletonPose.builder()
         .head(36.0F, 0.0F, 3.0F)
         .torso(PartPose.of(0.0F, 9.8F, 1.6F, 34.0F, 0.0F, 2.0F))
         .leftArm(-28.0F, 8.0F, -24.0F)
         .rightArm(-28.0F, -8.0F, 24.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 1.5F, 86.0F, 0.0F, -6.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 1.5F, 86.0F, 0.0F, 6.0F))
         .bodyOffset(0.0F, 0.0F, 0.04F)
         .swordProp(PropPose.attached(0.0F, -3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 1.15F, 1.0F))
         .build();
      SkeletonPose kneelingSlump = crushedOnKnees.toBuilder()
         .head(42.0F, 4.0F, 5.0F)
         .torso(PartPose.of(0.0F, 10.1F, 1.8F, 42.0F, 2.0F, 3.0F))
         .leftArm(-42.0F, 2.0F, -12.0F)
         .rightArm(-40.0F, -2.0F, 12.0F)
         .build();
      SkeletonPose collapsed = SkeletonPose.builder()
         .head(-16.0F, 12.0F, 8.0F)
         .torso(PartPose.of(0.0F, 1.2F, 0.0F, 6.0F, 0.0F, 3.0F))
         .leftArm(-156.0F, -14.0F, -20.0F)
         .rightArm(-146.0F, 14.0F, 22.0F)
         .leftLeg(10.0F, 0.0F, -8.0F)
         .rightLeg(14.0F, 0.0F, 9.0F)
         .bodyOffset(0.0F, 0.16F, 0.28F)
         .bodyRotation(86.0F, 3.0F, 4.0F)
         .swordProp(PropPose.attached(0.0F, -3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 1.15F, 1.0F))
         .build();
      SkeletonPose fadedOut = collapsed.toBuilder().alpha(0.0F).swordProp(PropPose.attached(0.0F, -3.5F, 0.0F, 0.0F, 0.0F, 0.0F, 1.15F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.1F)
         .add(0.0F, SkeletonPose.STANDING, Easing.EASE_OUT_SINE)
         .add(0.34F, stagger, Easing.EASE_IN_OUT_CUBIC)
         .add(0.62F, kneelingReady, Easing.LINEAR)
         .add(0.68F, swordAppeared, Easing.EASE_IN_CUBIC)
         .add(0.939F, impactDetached, Easing.LINEAR)
         .add(0.94F, impactAttached, Easing.EASE_OUT_CUBIC)
         .add(1.1F, crushedOnKnees, Easing.EASE_IN_OUT_SINE)
         .add(1.52F, kneelingSlump, Easing.EASE_IN_QUAD)
         .add(2.18F, collapsed, Easing.EASE_OUT_BOUNCE)
         .add(2.4F, collapsed, Easing.EASE_IN_OUT_CUBIC)
         .add(2.85F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.NETHERITE_SWORD;
   }

   @Override
   public float getDurationSeconds() {
      return 2.85F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
