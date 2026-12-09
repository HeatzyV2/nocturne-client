package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class EvokerDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.2F;
   private final KeyframeTrack track;

   public EvokerDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.08F)).build();
      SkeletonPose spellSummoning = SkeletonPose.builder()
         .head(18.0F, -14.0F, -6.0F)
         .torso(6.0F, -4.0F, 0.0F)
         .leftArm(-28.0F, 10.0F, -18.0F)
         .rightArm(-25.0F, -8.0F, 18.0F)
         .leftLeg(-4.0F, 0.0F, -2.0F)
         .rightLeg(4.0F, 0.0F, 2.0F)
         .evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.18F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose levitatingInVortex = SkeletonPose.builder()
         .head(-22.0F, 0.0F, 0.0F)
         .torso(-12.0F, 0.0F, 0.0F)
         .leftArm(-55.0F, -18.0F, -42.0F)
         .rightArm(-55.0F, 18.0F, 42.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, 32.0F, 0.0F, -16.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 36.0F, 0.0F, 16.0F))
         .bodyOffset(0.0F, 0.42F, 0.0F)
         .bodyRotation(-8.0F, 18.0F, 0.0F)
         .evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.38F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose arcaneEruption = SkeletonPose.builder()
         .head(-38.0F, 8.0F, 0.0F)
         .torso(-24.0F, 4.0F, 0.0F)
         .leftArm(-85.0F, -32.0F, -55.0F)
         .rightArm(-85.0F, 32.0F, 55.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, 48.0F, 0.0F, -22.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 52.0F, 0.0F, 22.0F))
         .bodyOffset(0.0F, 0.68F, 0.0F)
         .bodyRotation(-14.0F, 32.0F, 0.0F)
         .evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.6F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose vaporizedInLight = arcaneEruption.toBuilder()
         .alpha(0.0F)
         .bodyScale(0.02F)
         .bodyOffset(0.0F, 0.85F, 0.0F)
         .evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.78F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose lingeringResonance = vaporizedInLight.toBuilder().evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.9F, 0.0F, 0.0F, 1.0F, 0.75F)).build();
      SkeletonPose dissolved = lingeringResonance.toBuilder().evokerProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.4F, spellSummoning, Easing.EASE_OUT_QUAD)
         .add(0.85F, levitatingInVortex, Easing.EASE_IN_OUT_CUBIC)
         .add(1.3F, arcaneEruption, Easing.EASE_OUT_BOUNCE)
         .add(1.85F, vaporizedInLight, Easing.EASE_IN_QUAD)
         .add(2.5F, lingeringResonance, Easing.EASE_IN_OUT_SINE)
         .add(3.2F, dissolved, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.EVOKER;
   }

   @Override
   public float getDurationSeconds() {
      return 3.2F;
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
