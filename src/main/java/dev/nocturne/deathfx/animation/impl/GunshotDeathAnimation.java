package dev.nocturne.deathfx.animation.impl;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.Easing;
import dev.nocturne.deathfx.animation.engine.KeyframeTrack;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GunshotDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 2.55F;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private final KeyframeTrack bodyTrack;
   private final Vector3f dropOriginModel;

   public GunshotDeathAnimation() {
      PropPose heldGun = PropPose.attached(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
      SkeletonPose drawReach = SkeletonPose.builder()
         .head(6.0F, -12.0F, 0.0F)
         .torso(4.0F, -10.0F, 0.0F)
         .leftArm(-10.0F, 6.0F, -6.0F)
         .rightArm(18.0F, -12.0F, 12.0F)
         .leftLeg(4.0F, 0.0F, -2.0F)
         .rightLeg(-4.0F, 0.0F, 2.0F)
         .gunProp(PropPose.attached(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.85F))
         .build();
      SkeletonPose aimPose = SkeletonPose.builder()
         .head(2.0F, -6.0F, -3.0F)
         .torso(2.0F, -14.0F, 0.0F)
         .leftArm(-28.0F, 18.0F, -10.0F)
         .rightArm(-88.0F, -8.0F, 0.0F)
         .leftLeg(-6.0F, 0.0F, -4.0F)
         .rightLeg(8.0F, 0.0F, 4.0F)
         .gunProp(heldGun)
         .build();
      SkeletonPose shotImpact = SkeletonPose.builder()
         .head(-38.0F, 10.0F, -8.0F)
         .torso(-30.0F, 12.0F, -4.0F)
         .leftArm(-62.0F, 38.0F, -16.0F)
         .rightArm(-114.0F, 16.0F, 30.0F)
         .leftLeg(-18.0F, 0.0F, -6.0F)
         .rightLeg(14.0F, 0.0F, 6.0F)
         .bodyOffset(0.0F, 0.0F, -0.18F)
         .bodyRotation(-10.0F, 4.0F, 0.0F)
         .gunProp(heldGun)
         .build();
      SkeletonPose releaseGunPose = SkeletonPose.builder()
         .head(-26.0F, 14.0F, 10.0F)
         .torso(-22.0F, 18.0F, 6.0F)
         .leftArm(-54.0F, 42.0F, -10.0F)
         .rightArm(-72.0F, 26.0F, 44.0F)
         .leftLeg(-22.0F, -4.0F, -6.0F)
         .rightLeg(20.0F, 6.0F, 8.0F)
         .bodyOffset(0.02F, 0.0F, -0.32F)
         .bodyRotation(-18.0F, 10.0F, 4.0F)
         .gunProp(heldGun)
         .build();
      this.dropOriginModel = computeGroundModelPos(releaseGunPose);
      SkeletonPose staggerPose = SkeletonPose.builder()
         .head(14.0F, 18.0F, 14.0F)
         .torso(PartPose.of(0.0F, 1.5F, 0.0F, -14.0F, 20.0F, 8.0F))
         .leftArm(-28.0F, 18.0F, -34.0F)
         .rightArm(-18.0F, 12.0F, 48.0F)
         .leftLeg(-36.0F, -6.0F, -10.0F)
         .rightLeg(28.0F, 8.0F, 12.0F)
         .bodyOffset(0.05F, 0.02F, -0.44F)
         .bodyRotation(-42.0F, 16.0F, 10.0F)
         .build();
      SkeletonPose groundImpact = SkeletonPose.builder()
         .head(-10.0F, 24.0F, 18.0F)
         .torso(-4.0F, 10.0F, 4.0F)
         .leftArm(-22.0F, 8.0F, -62.0F)
         .rightArm(-14.0F, -10.0F, 68.0F)
         .leftLeg(-18.0F, -8.0F, -14.0F)
         .rightLeg(-8.0F, 10.0F, 18.0F)
         .bodyOffset(0.08F, 0.16F, -0.52F)
         .bodyRotation(-87.0F, 18.0F, 14.0F)
         .build();
      SkeletonPose settledRest = SkeletonPose.builder()
         .head(-6.0F, 28.0F, 22.0F)
         .torso(0.0F, 8.0F, 2.0F)
         .leftArm(-10.0F, 6.0F, -54.0F)
         .rightArm(-6.0F, -8.0F, 58.0F)
         .leftLeg(-8.0F, -10.0F, -12.0F)
         .rightLeg(-4.0F, 12.0F, 16.0F)
         .bodyOffset(0.08F, 0.16F, -0.52F)
         .bodyRotation(-88.0F, 18.0F, 14.0F)
         .alpha(1.0F)
         .build();
      SkeletonPose fadedOut = settledRest.toBuilder().alpha(0.0F).build();
      this.bodyTrack = KeyframeTrack.builder(0.08F)
         .add(0.0F, SkeletonPose.STANDING, Easing.EASE_OUT_SINE)
         .add(0.2F, drawReach, Easing.EASE_OUT_CUBIC)
         .add(0.55F, aimPose, Easing.EASE_OUT_CUBIC)
         .add(0.68F, shotImpact, Easing.EASE_OUT_QUAD)
         .add(0.84F, releaseGunPose, Easing.EASE_IN_OUT_SINE)
         .add(1.22F, staggerPose, Easing.EASE_IN_QUAD)
         .add(1.62F, groundImpact, Easing.EASE_OUT_BOUNCE)
         .add(1.92F, settledRest, Easing.LINEAR)
         .add(2.2F, settledRest, Easing.EASE_IN_OUT_CUBIC)
         .add(2.55F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.GUNSHOT;
   }

   @Override
   public float getDurationSeconds() {
      return 2.55F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      SkeletonPose base = this.bodyTrack.sample(elapsedSeconds, context);
      if (elapsedSeconds < 0.84F) {
         return base;
      }

      PropPose droppedGun = this.computeDroppedPistolPose(elapsedSeconds);
      return base.toBuilder().gunProp(droppedGun).build();
   }

   private PropPose computeDroppedPistolPose(float t) {
      float dropTime = t - 0.84F;
      float floorY = 23.0F;
      float startX = this.dropOriginModel.x;
      float startY = this.dropOriginModel.y;
      float startZ = this.dropOriginModel.z;
      float gravModel = 386.0F;
      float vx = -4.2F;
      float vy = -10.0F;
      float vz = -5.5F;
      float x = startX + vx * Math.min(dropTime, 0.55F);
      float z = startZ + vz * Math.min(dropTime, 0.55F);
      float y = startY + vy * dropTime + 0.5F * gravModel * dropTime * dropTime;
      float yaw = -25.0F;
      float roll = 90.0F;
      float pitch;
      if (y >= floorY) {
         float disc = vy * vy - 2.0F * gravModel * (startY - floorY);
         float tImpact = (-vy + (float)Math.sqrt(Math.max(0.0F, disc))) / gravModel;
         float postImpact = Math.max(0.0F, dropTime - tImpact);
         float bounceHeight = Math.max(0.0F, (float)Math.sin(Math.min(1.0F, postImpact / 0.18F) * Math.PI) * 1.4F * (postImpact < 0.18F ? 1.0F : 0.0F));
         y = floorY - bounceHeight;
         float settle = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, postImpact / 0.25F));
         pitch = 90.0F * (1.0F - settle);
         roll = 90.0F;
         yaw = -25.0F + settle * 42.0F;
      } else {
         pitch = -18.0F + dropTime * 420.0F;
         roll = dropTime * 260.0F;
      }

      float gunAlpha = 1.0F;
      if (t >= 2.05F) {
         float fade = (t - 2.05F) / 0.45F;
         gunAlpha = Math.max(0.0F, 1.0F - Easing.EASE_IN_OUT_CUBIC.apply(fade));
      }

      return PropPose.world(x, y, z, pitch, yaw, roll, 1.0F, gunAlpha);
   }

   private static Vector3f computeGroundModelPos(SkeletonPose pose) {
      Vector3f localModel = pose.computeRightHandModelPos();
      Vector3f relFeetBlocks = new Vector3f(localModel.x / 16.0F, (localModel.y - 24.0F) / 16.0F, localModel.z / 16.0F);
      Quaternionf globalRot = new Quaternionf()
         .rotateY(pose.bodyYaw() * (float) (Math.PI / 180.0))
         .rotateX(pose.bodyPitch() * (float) (Math.PI / 180.0))
         .rotateZ(pose.bodyRoll() * (float) (Math.PI / 180.0));
      globalRot.transform(relFeetBlocks);
      relFeetBlocks.add(pose.bodyX(), -pose.bodyY(), -pose.bodyZ());
      return new Vector3f(relFeetBlocks.x * 16.0F, relFeetBlocks.y * 16.0F + 24.0F, relFeetBlocks.z * 16.0F);
   }
}
