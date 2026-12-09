package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;

public final class RubyTreeDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.4F;
   private static final float TREE_SCALE = 1.0F;
   private final KeyframeTrack track;

   public RubyTreeDeathAnimation() {
      SkeletonPose start = SkeletonPose.builder().treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.05F)).build();
      SkeletonPose rootsWrap = SkeletonPose.builder()
         .head(8.0F, 0.0F, 0.0F)
         .torso(0.0F, 0.0F, 0.0F)
         .leftArm(-8.0F, 0.0F, -6.0F)
         .rightArm(-8.0F, 0.0F, 6.0F)
         .leftLeg(0.0F, 0.0F, -2.0F)
         .rightLeg(0.0F, 0.0F, 2.0F)
         .alpha(0.92F)
         .treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.16F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose morphingIntoBark = SkeletonPose.builder()
         .head(-6.0F, 0.0F, 0.0F)
         .torso(0.0F, 0.0F, 0.0F)
         .leftArm(-6.0F, 0.0F, -4.0F)
         .rightArm(-6.0F, 0.0F, 4.0F)
         .leftLeg(0.0F, 0.0F, -1.0F)
         .rightLeg(0.0F, 0.0F, 1.0F)
         .bodyOffset(0.0F, 0.14F, 0.0F)
         .bodyScale(0.68F)
         .bodyStretch(1.38F)
         .alpha(0.42F)
         .treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.34F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose transformed = morphingIntoBark.toBuilder()
         .bodyScale(0.02F)
         .alpha(0.0F)
         .treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.5F, 0.0F, 0.0F, 1.0F, 1.0F))
         .build();
      SkeletonPose fullBloom = transformed.toBuilder().treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 0.78F, 0.0F, 0.0F, 1.0F, 1.0F)).build();
      SkeletonPose holdFullTree = transformed.toBuilder().treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F)).build();
      SkeletonPose fadedOut = holdFullTree.toBuilder().treeProp(PropPose.world(0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F)).build();
      this.track = KeyframeTrack.builder(0.08F)
         .add(0.0F, start, Easing.EASE_OUT_CUBIC)
         .add(0.18F, rootsWrap, Easing.EASE_IN_OUT_SINE)
         .add(0.34F, morphingIntoBark, Easing.EASE_IN_CUBIC)
         .add(0.48F, transformed, Easing.EASE_OUT_CUBIC)
         .add(1.25F, fullBloom, Easing.LINEAR)
         .add(2.75F, holdFullTree, Easing.EASE_IN_OUT_CUBIC)
         .add(3.4F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.RUBY_TREE;
   }

   @Override
   public float getDurationSeconds() {
      return 3.4F;
   }

   @Override
   public boolean isLevitating() {
      return false;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      return this.track.sample(elapsedSeconds, context);
   }
}
