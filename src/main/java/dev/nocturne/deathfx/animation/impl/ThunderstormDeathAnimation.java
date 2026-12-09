package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class ThunderstormDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 2.3F;
   private final KeyframeTrack track;

   public ThunderstormDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F)).build();
      SkeletonPose preStrike = SkeletonPose.builder()
         .head(-28.0F, 6.0F, -4.0F)
         .torso(-5.0F, 0.0F, 0.0F)
         .leftArm(-28.0F, 0.0F, -20.0F)
         .rightArm(-24.0F, 0.0F, 20.0F)
         .leftLeg(-10.0F, 0.0F, -3.0F)
         .rightLeg(8.0F, 0.0F, 3.0F)
         .stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.148F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose strikeImpact = SkeletonPose.builder()
         .head(-52.0F, -8.0F, 12.0F)
         .torso(PartPose.of(0.0F, 1.0F, 0.2F, -22.0F, 0.0F, -5.0F))
         .leftArm(-58.0F, -18.0F, -78.0F)
         .rightArm(-58.0F, 18.0F, 78.0F)
         .leftLeg(-18.0F, 0.0F, -10.0F)
         .rightLeg(16.0F, 0.0F, 10.0F)
         .stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.191F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose preVaporize = strikeImpact.toBuilder()
         .bodyScale(0.88F)
         .alpha(0.82F)
         .stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.283F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose vaporized = preVaporize.toBuilder()
         .bodyScale(0.04F)
         .alpha(0.0F)
         .stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.322F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose boltFade = vaporized.toBuilder().stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.435F, 0.0F, 0.0F, 1.0F, 0.85F)).build();
      SkeletonPose cleared = vaporized.toBuilder().stormProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.34F, preStrike, Easing.EASE_OUT_CUBIC)
         .add(0.44F, strikeImpact, Easing.LINEAR)
         .add(0.65F, preVaporize, Easing.EASE_IN_CUBIC)
         .add(0.74F, vaporized, Easing.LINEAR)
         .add(1.0F, boltFade, Easing.EASE_OUT_SINE)
         .add(2.3F, cleared, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.THUNDERSTORM;
   }

   @Override
   public float getDurationSeconds() {
      return 2.3F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
