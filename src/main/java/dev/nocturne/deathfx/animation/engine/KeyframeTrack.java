package dev.nocturne.deathfx.animation.engine;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class KeyframeTrack {
   private final List<Keyframe> keyframes;
   private final float durationSeconds;
   private final float initialBlendWindow;

   private KeyframeTrack(List<Keyframe> keyframes, float initialBlendWindow) {
      this.keyframes = List.copyOf(keyframes);
      this.durationSeconds = keyframes.getLast().timeSeconds();
      this.initialBlendWindow = initialBlendWindow;
   }

   public float getDurationSeconds() {
      return this.durationSeconds;
   }

   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      if (this.keyframes.isEmpty()) {
         return SkeletonPose.STANDING;
      }

      float t = Math.max(0.0F, Math.min(this.durationSeconds, elapsedSeconds));
      SkeletonPose evaluated;
      if (this.keyframes.size() == 1 || t <= this.keyframes.getFirst().timeSeconds()) {
         evaluated = this.keyframes.getFirst().pose();
      } else if (t >= this.keyframes.getLast().timeSeconds()) {
         evaluated = this.keyframes.getLast().pose();
      } else {
         evaluated = this.interpolateAt(t);
      }

      if (this.initialBlendWindow > 0.0F && t < this.initialBlendWindow && context != null && !context.isPreviewMode()) {
         float blend = Easing.EASE_OUT_SINE.apply(t / this.initialBlendWindow);
         SkeletonPose startPose = blendInitialLimbs(context.getInitialPose(), evaluated);
         return SkeletonPose.lerp(startPose, evaluated, blend).toBuilder().elapsedSeconds(t).build();
      } else {
         return evaluated.toBuilder().elapsedSeconds(t).build();
      }
   }

   private SkeletonPose interpolateAt(float t) {
      for (int i = 0; i < this.keyframes.size() - 1; i++) {
         Keyframe k0 = this.keyframes.get(i);
         Keyframe k1 = this.keyframes.get(i + 1);
         if (t >= k0.timeSeconds() && t <= k1.timeSeconds()) {
            float span = k1.timeSeconds() - k0.timeSeconds();
            if (span <= 1.0E-5F) {
               return k1.pose();
            }

            float raw = (t - k0.timeSeconds()) / span;
            float eased = k0.easingToNext().apply(raw);
            return SkeletonPose.lerp(k0.pose(), k1.pose(), eased);
         }
      }

      return this.keyframes.getLast().pose();
   }

   private static SkeletonPose blendInitialLimbs(SkeletonPose captured, SkeletonPose targetFirst) {
      return captured.toBuilder()
         .bodyScale(targetFirst.bodyScale())
         .bodyStretch(targetFirst.bodyStretch())
         .gunProp(targetFirst.gunProp())
         .crossProp(targetFirst.crossProp())
         .swordProp(targetFirst.swordProp())
         .treeProp(targetFirst.treeProp())
         .blackHoleProp(targetFirst.blackHoleProp())
         .stormProp(targetFirst.stormProp())
         .reaperProp(targetFirst.reaperProp())
         .evokerProp(targetFirst.evokerProp())
         .cigarProp(targetFirst.cigarProp())
         .noirProp(targetFirst.noirProp())
         .graveyardProp(targetFirst.graveyardProp())
         .alpha(targetFirst.alpha())
         .build();
   }

   public static KeyframeTrack.Builder builder() {
      return new KeyframeTrack.Builder(0.1F);
   }

   public static KeyframeTrack.Builder builder(float initialBlendWindowSeconds) {
      return new KeyframeTrack.Builder(initialBlendWindowSeconds);
   }

   public static final class Builder {
      private final List<Keyframe> frames = new ArrayList<>();
      private final float initialBlendWindow;

      private Builder(float initialBlendWindow) {
         this.initialBlendWindow = initialBlendWindow;
      }

      public KeyframeTrack.Builder add(float timeSeconds, SkeletonPose pose, Easing easingToNext) {
         this.frames.add(new Keyframe(Math.max(0.0F, timeSeconds), pose, easingToNext != null ? easingToNext : Easing.EASE_IN_OUT_SINE));
         return this;
      }

      public KeyframeTrack.Builder add(float timeSeconds, SkeletonPose pose) {
         return this.add(timeSeconds, pose, Easing.EASE_IN_OUT_SINE);
      }

      public KeyframeTrack build() {
         if (this.frames.isEmpty()) {
            this.frames.add(new Keyframe(0.0F, SkeletonPose.STANDING, Easing.LINEAR));
         }

         this.frames.sort(Comparator.comparingDouble(Keyframe::timeSeconds));
         return new KeyframeTrack(this.frames, this.initialBlendWindow);
      }
   }
}
