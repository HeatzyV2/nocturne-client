package dev.nocturne.deathfx.animation.engine;

import dev.nocturne.deathfx.config.DeathAnimationType;

public interface DeathAnimation {
   DeathAnimationType getType();

   default String getId() {
      return this.getType().getId();
   }

   default String getDisplayName() {
      return this.getType().getDisplayName();
   }

   float getDurationSeconds();

   default boolean isVanillaClassic() {
      return false;
   }

   default boolean isLevitating() {
      return false;
   }

   SkeletonPose sample(float var1, AnimationContext var2);
}
