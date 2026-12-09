package dev.nocturne.deathfx.animation.engine;

public final class AnimationContext {
   private final SkeletonPose initialPose;
   private final float velocityX;
   private final float velocityY;
   private final float velocityZ;
   private final long seed;
   private final boolean previewMode;

   public AnimationContext(SkeletonPose initialPose, float velocityX, float velocityY, float velocityZ, long seed, boolean previewMode) {
      this.initialPose = initialPose != null ? initialPose : SkeletonPose.STANDING;
      this.velocityX = Float.isFinite(velocityX) ? velocityX : 0.0F;
      this.velocityY = Float.isFinite(velocityY) ? velocityY : 0.0F;
      this.velocityZ = Float.isFinite(velocityZ) ? velocityZ : 0.0F;
      this.seed = seed;
      this.previewMode = previewMode;
   }

   public static AnimationContext preview(long seed) {
      return new AnimationContext(SkeletonPose.STANDING, 0.05F, 0.04F, -0.06F, seed, true);
   }

   public SkeletonPose getInitialPose() {
      return this.initialPose;
   }

   public float getVelocityX() {
      return this.velocityX;
   }

   public float getVelocityY() {
      return this.velocityY;
   }

   public float getVelocityZ() {
      return this.velocityZ;
   }

   public long getSeed() {
      return this.seed;
   }

   public boolean isPreviewMode() {
      return this.previewMode;
   }
}
