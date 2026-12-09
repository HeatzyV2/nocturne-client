package dev.nocturne.deathfx.animation.engine;

public record Keyframe(float timeSeconds, SkeletonPose pose, Easing easingToNext) {
   public Keyframe(float timeSeconds, SkeletonPose pose) {
      this(timeSeconds, pose, Easing.EASE_IN_OUT_SINE);
   }
}
