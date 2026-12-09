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

public final class LastCigarDeathAnimation implements DeathAnimation {
   private static final float DURATION_SECONDS = 3.45F;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private final KeyframeTrack bodyTrack;
   private final Vector3f dropOriginModel;

   public LastCigarDeathAnimation() {
      PropPose heldCigar = PropPose.attached(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
      SkeletonPose drawCigar = SkeletonPose.builder()
         .head(8.0F, -8.0F, -2.0F)
         .torso(4.0F, -6.0F, 0.0F)
         .leftArm(-8.0F, 4.0F, -8.0F)
         .rightArm(16.0F, -18.0F, 10.0F)
         .leftLeg(3.0F, 0.0F, -2.0F)
         .rightLeg(-3.0F, 0.0F, 2.0F)
         .cigarProp(PropPose.attached(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.9F))
         .build();
      SkeletonPose raiseToMouth = SkeletonPose.builder()
         .head(-6.0F, -4.0F, -3.0F)
         .torso(2.0F, -8.0F, 0.0F)
         .leftArm(-6.0F, 2.0F, -8.0F)
         .rightArm(-118.0F, -32.0F, 22.0F)
         .leftLeg(-2.0F, 0.0F, -2.0F)
         .rightLeg(4.0F, 0.0F, 2.0F)
         .cigarProp(heldCigar)
         .build();
      SkeletonPose deepPuff = SkeletonPose.builder()
         .head(-10.0F, 0.0F, -2.0F)
         .torso(-4.0F, -6.0F, 0.0F)
         .leftArm(-10.0F, 4.0F, -10.0F)
         .rightArm(-118.0F, -32.0F, 22.0F)
         .leftLeg(-4.0F, 0.0F, -3.0F)
         .rightLeg(4.0F, 0.0F, 3.0F)
         .cigarProp(heldCigar)
         .build();
      SkeletonPose exhaleAndLower = SkeletonPose.builder()
         .head(-18.0F, 6.0F, 4.0F)
         .torso(4.0F, 2.0F, -2.0F)
         .leftArm(-14.0F, 6.0F, -12.0F)
         .rightArm(-56.0F, -12.0F, 18.0F)
         .leftLeg(-10.0F, 0.0F, -4.0F)
         .rightLeg(8.0F, 0.0F, 4.0F)
         .cigarProp(heldCigar)
         .build();
      SkeletonPose releaseCigarPose = SkeletonPose.builder()
         .head(18.0F, 10.0F, 6.0F)
         .torso(PartPose.of(0.0F, 2.8F, 0.3F, 12.0F, 4.0F, -4.0F))
         .leftArm(-26.0F, 4.0F, -22.0F)
         .rightArm(-24.0F, -6.0F, 22.0F)
         .leftLeg(PartPose.of(0.0F, -0.5F, -1.0F, -36.0F, 0.0F, -8.0F))
         .rightLeg(PartPose.of(0.0F, -0.5F, 1.0F, 30.0F, 0.0F, 8.0F))
         .bodyOffset(0.0F, 0.0F, 0.04F)
         .bodyRotation(6.0F, 4.0F, -6.0F)
         .cigarProp(heldCigar)
         .build();
      this.dropOriginModel = computeGroundModelPos(releaseCigarPose);
      SkeletonPose kneesBuckle = SkeletonPose.builder()
         .head(32.0F, 14.0F, 10.0F)
         .torso(PartPose.of(0.0F, 8.8F, 0.8F, 42.0F, 8.0F, -12.0F))
         .leftArm(-52.0F, 2.0F, -32.0F)
         .rightArm(-44.0F, -10.0F, 34.0F)
         .leftLeg(PartPose.of(0.0F, 0.0F, 0.0F, -64.0F, 0.0F, -16.0F))
         .rightLeg(PartPose.of(0.0F, 0.0F, 0.0F, 54.0F, 0.0F, 16.0F))
         .bodyOffset(-0.04F, 0.02F, 0.12F)
         .bodyRotation(42.0F, 8.0F, -18.0F)
         .build();
      SkeletonPose collapsedImpact = SkeletonPose.builder()
         .head(12.0F, 18.0F, 14.0F)
         .torso(0.0F, 4.0F, -4.0F)
         .leftArm(-112.0F, -8.0F, -48.0F)
         .rightArm(-82.0F, 12.0F, 46.0F)
         .leftLeg(-22.0F, -6.0F, -14.0F)
         .rightLeg(12.0F, 8.0F, 16.0F)
         .bodyOffset(-0.06F, 0.16F, 0.22F)
         .bodyRotation(84.0F, 10.0F, -24.0F)
         .build();
      SkeletonPose settledRest = collapsedImpact.toBuilder().leftArm(-98.0F, -6.0F, -42.0F).rightArm(-72.0F, 10.0F, 38.0F).build();
      SkeletonPose fadedOut = settledRest.toBuilder().alpha(0.0F).build();
      this.bodyTrack = KeyframeTrack.builder(0.08F)
         .add(0.0F, SkeletonPose.STANDING, Easing.EASE_OUT_SINE)
         .add(0.3F, drawCigar, Easing.EASE_OUT_CUBIC)
         .add(0.62F, raiseToMouth, Easing.EASE_IN_OUT_SINE)
         .add(1.05F, deepPuff, Easing.EASE_IN_OUT_CUBIC)
         .add(1.48F, exhaleAndLower, Easing.EASE_OUT_SINE)
         .add(1.72F, releaseCigarPose, Easing.EASE_IN_QUAD)
         .add(2.15F, kneesBuckle, Easing.EASE_IN_QUAD)
         .add(2.58F, collapsedImpact, Easing.EASE_OUT_BOUNCE)
         .add(3.05F, settledRest, Easing.EASE_IN_OUT_CUBIC)
         .add(3.45F, fadedOut, Easing.LINEAR)
         .build();
   }

   @Override
   public DeathAnimationType getType() {
      return DeathAnimationType.LAST_CIGAR;
   }

   @Override
   public float getDurationSeconds() {
      return 3.45F;
   }

   @Override
   public SkeletonPose sample(float elapsedSeconds, AnimationContext context) {
      SkeletonPose base = this.bodyTrack.sample(elapsedSeconds, context);
      if (elapsedSeconds < 1.72F) {
         return base;
      }

      PropPose droppedCigar = this.computeDroppedCigarPose(elapsedSeconds);
      return base.toBuilder().cigarProp(droppedCigar).build();
   }

   private PropPose computeDroppedCigarPose(float t) {
      float dropTime = t - 1.72F;
      float floorY = 23.5F;
      float startX = this.dropOriginModel.x;
      float startY = this.dropOriginModel.y;
      float startZ = this.dropOriginModel.z;
      float gravModel = 386.0F;
      float vx = -3.8F;
      float vy = -4.0F;
      float vz = -3.2F;
      float x = startX + vx * Math.min(dropTime, 0.48F);
      float z = startZ + vz * Math.min(dropTime, 0.48F);
      float y = startY + vy * dropTime + 0.5F * gravModel * dropTime * dropTime;
      float yaw = -32.0F;
      float roll = 90.0F;
      float pitch;
      if (y >= floorY) {
         float disc = vy * vy - 2.0F * gravModel * (startY - floorY);
         float tImpact = (-vy + (float)Math.sqrt(Math.max(0.0F, disc))) / gravModel;
         float postImpact = Math.max(0.0F, dropTime - tImpact);
         float bounceHeight = postImpact < 0.16F ? (float)Math.sin(postImpact / 0.16F * Math.PI) * 1.1F : 0.0F;
         y = floorY - bounceHeight;
         float settle = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, postImpact / 0.24F));
         pitch = 90.0F * (1.0F - settle);
         yaw = -32.0F + settle * 48.0F;
      } else {
         pitch = 15.0F + dropTime * 360.0F;
         roll = dropTime * 220.0F;
      }

      float cigarAlpha = 1.0F;
      if (t >= 2.98F) {
         float fade = (t - 2.98F) / 0.47000003F;
         cigarAlpha = Math.max(0.0F, 1.0F - Easing.EASE_IN_OUT_CUBIC.apply(fade));
      }

      return PropPose.world(x, y, z, pitch, yaw, roll, 1.0F, cigarAlpha);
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
