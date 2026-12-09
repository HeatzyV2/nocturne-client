package dev.nocturne.deathfx.animation.engine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public record SkeletonPose(
   PartPose head,
   PartPose torso,
   PartPose leftArm,
   PartPose rightArm,
   PartPose leftLeg,
   PartPose rightLeg,
   float bodyX,
   float bodyY,
   float bodyZ,
   float bodyPitch,
   float bodyYaw,
   float bodyRoll,
   float bodyScale,
   float bodyStretch,
   float alpha,
   PropPose gunProp,
   PropPose crossProp,
   PropPose swordProp,
   PropPose treeProp,
   PropPose blackHoleProp,
   PropPose stormProp,
   PropPose reaperProp,
   PropPose evokerProp,
   PropPose cigarProp,
   PropPose noirProp,
   PropPose graveyardProp,
   float elapsedSeconds
) {
   public static final SkeletonPose STANDING = builder().build();
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final float RAD_TO_DEG = (float) (180.0 / Math.PI);

   public static SkeletonPose lerp(SkeletonPose a, SkeletonPose b, float t) {
      return new SkeletonPose(
         PartPose.lerp(a.head, b.head, t),
         PartPose.lerp(a.torso, b.torso, t),
         PartPose.lerp(a.leftArm, b.leftArm, t),
         PartPose.lerp(a.rightArm, b.rightArm, t),
         PartPose.lerp(a.leftLeg, b.leftLeg, t),
         PartPose.lerp(a.rightLeg, b.rightLeg, t),
         lerpFloat(a.bodyX, b.bodyX, t),
         lerpFloat(a.bodyY, b.bodyY, t),
         lerpFloat(a.bodyZ, b.bodyZ, t),
         lerpFloat(a.bodyPitch, b.bodyPitch, t),
         lerpFloat(a.bodyYaw, b.bodyYaw, t),
         lerpFloat(a.bodyRoll, b.bodyRoll, t),
         clampScale(lerpFloat(a.bodyScale, b.bodyScale, t)),
         clampStretch(lerpFloat(a.bodyStretch, b.bodyStretch, t)),
         clamp01(lerpFloat(a.alpha, b.alpha, t)),
         PropPose.lerp(a.gunProp, b.gunProp, t),
         PropPose.lerp(a.crossProp, b.crossProp, t),
         PropPose.lerp(a.swordProp, b.swordProp, t),
         PropPose.lerp(a.treeProp, b.treeProp, t),
         PropPose.lerp(a.blackHoleProp, b.blackHoleProp, t),
         PropPose.lerp(a.stormProp, b.stormProp, t),
         PropPose.lerp(a.reaperProp, b.reaperProp, t),
         PropPose.lerp(a.evokerProp, b.evokerProp, t),
         PropPose.lerp(a.cigarProp, b.cigarProp, t),
         PropPose.lerp(a.noirProp, b.noirProp, t),
         PropPose.lerp(a.graveyardProp, b.graveyardProp, t),
         lerpFloat(a.elapsedSeconds, b.elapsedSeconds, t)
      );
   }

   public void applyGlobalTransforms(PoseStack matrices) {
      if (this.bodyX != 0.0F || this.bodyY != 0.0F || this.bodyZ != 0.0F) {
         matrices.translate(this.bodyX, -this.bodyY, -this.bodyZ);
      }

      if (this.bodyYaw != 0.0F) {
         matrices.mulPose(Axis.YP.rotationDegrees(this.bodyYaw));
      }

      if (this.bodyPitch != 0.0F) {
         matrices.mulPose(Axis.XP.rotationDegrees(this.bodyPitch));
      }

      if (this.bodyRoll != 0.0F) {
         matrices.mulPose(Axis.ZP.rotationDegrees(this.bodyRoll));
      }

      if (this.bodyScale != 1.0F || this.bodyStretch != 1.0F) {
         float safeScale = clampScale(this.bodyScale);
         float safeStretch = clampStretch(this.bodyStretch);
         float thinFactor = (float)Math.sqrt(safeStretch);
         matrices.scale(safeScale / thinFactor, safeScale * safeStretch, safeScale / thinFactor);
      }
   }

   public void applyToModel(PlayerModel model) {
      model.resetPose();
      Vector3f hipPivot = new Vector3f(this.torso.x(), 12.0F + this.torso.y(), this.torso.z());
      Quaternionf torsoQuat = new Quaternionf()
         .rotationZYX(
            this.torso.roll() * (float) (Math.PI / 180.0), this.torso.yaw() * (float) (Math.PI / 180.0), this.torso.pitch() * (float) (Math.PI / 180.0)
         );
      Vector3f neckPos = torsoQuat.transform(new Vector3f(0.0F, -12.0F, 0.0F)).add(hipPivot);
      Vector3f leftShoulder = torsoQuat.transform(new Vector3f(5.0F, -10.0F, 0.0F)).add(hipPivot);
      Vector3f rightShoulder = torsoQuat.transform(new Vector3f(-5.0F, -10.0F, 0.0F)).add(hipPivot);
      model.body.setPos(neckPos.x, neckPos.y, neckPos.z);
      model.body
         .setRotation(
            this.torso.pitch() * (float) (Math.PI / 180.0), this.torso.yaw() * (float) (Math.PI / 180.0), this.torso.roll() * (float) (Math.PI / 180.0)
         );
      applyChildToTorso(model.head, neckPos, torsoQuat, this.head);
      applyChildToTorso(model.leftArm, leftShoulder, torsoQuat, this.leftArm);
      applyChildToTorso(model.rightArm, rightShoulder, torsoQuat, this.rightArm);
      model.leftLeg.setPos(hipPivot.x + 1.9F + this.leftLeg.x(), hipPivot.y + this.leftLeg.y(), hipPivot.z + this.leftLeg.z());
      model.leftLeg
         .setRotation(
            this.leftLeg.pitch() * (float) (Math.PI / 180.0), this.leftLeg.yaw() * (float) (Math.PI / 180.0), this.leftLeg.roll() * (float) (Math.PI / 180.0)
         );
      model.rightLeg.setPos(hipPivot.x - 1.9F + this.rightLeg.x(), hipPivot.y + this.rightLeg.y(), hipPivot.z + this.rightLeg.z());
      model.rightLeg
         .setRotation(
            this.rightLeg.pitch() * (float) (Math.PI / 180.0),
            this.rightLeg.yaw() * (float) (Math.PI / 180.0),
            this.rightLeg.roll() * (float) (Math.PI / 180.0)
         );
   }

   public Vector3f computeRightHandModelPos() {
      Vector3f hipPivot = new Vector3f(this.torso.x(), 12.0F + this.torso.y(), this.torso.z());
      Quaternionf torsoQuat = new Quaternionf()
         .rotationZYX(
            this.torso.roll() * (float) (Math.PI / 180.0), this.torso.yaw() * (float) (Math.PI / 180.0), this.torso.pitch() * (float) (Math.PI / 180.0)
         );
      Vector3f shoulder = torsoQuat.transform(new Vector3f(-5.0F, -10.0F, 0.0F)).add(hipPivot).add(this.rightArm.x(), this.rightArm.y(), this.rightArm.z());
      Quaternionf localArm = new Quaternionf()
         .rotationZYX(
            this.rightArm.roll() * (float) (Math.PI / 180.0),
            this.rightArm.yaw() * (float) (Math.PI / 180.0),
            this.rightArm.pitch() * (float) (Math.PI / 180.0)
         );
      Quaternionf combined = new Quaternionf(torsoQuat).mul(localArm);
      return combined.transform(new Vector3f(0.0F, 9.5F, -1.5F)).add(shoulder);
   }

   public static SkeletonPose fromModel(PlayerModel model) {
      return builder()
         .head(
            PartPose.angles(
               model.head.xRot * (float) (180.0 / Math.PI), model.head.yRot * (float) (180.0 / Math.PI), model.head.zRot * (float) (180.0 / Math.PI)
            )
         )
         .torso(
            PartPose.angles(
               model.body.xRot * (float) (180.0 / Math.PI), model.body.yRot * (float) (180.0 / Math.PI), model.body.zRot * (float) (180.0 / Math.PI)
            )
         )
         .leftArm(
            PartPose.angles(
               model.leftArm.xRot * (float) (180.0 / Math.PI), model.leftArm.yRot * (float) (180.0 / Math.PI), model.leftArm.zRot * (float) (180.0 / Math.PI)
            )
         )
         .rightArm(
            PartPose.angles(
               model.rightArm.xRot * (float) (180.0 / Math.PI),
               model.rightArm.yRot * (float) (180.0 / Math.PI),
               model.rightArm.zRot * (float) (180.0 / Math.PI)
            )
         )
         .leftLeg(
            PartPose.angles(
               model.leftLeg.xRot * (float) (180.0 / Math.PI), model.leftLeg.yRot * (float) (180.0 / Math.PI), model.leftLeg.zRot * (float) (180.0 / Math.PI)
            )
         )
         .rightLeg(
            PartPose.angles(
               model.rightLeg.xRot * (float) (180.0 / Math.PI),
               model.rightLeg.yRot * (float) (180.0 / Math.PI),
               model.rightLeg.zRot * (float) (180.0 / Math.PI)
            )
         )
         .build();
   }

   private static void applyChildToTorso(ModelPart part, Vector3f socketPos, Quaternionf torsoQuat, PartPose localPose) {
      part.setPos(socketPos.x + localPose.x(), socketPos.y + localPose.y(), socketPos.z + localPose.z());
      Quaternionf localQuat = new Quaternionf()
         .rotationZYX(localPose.roll() * (float) (Math.PI / 180.0), localPose.yaw() * (float) (Math.PI / 180.0), localPose.pitch() * (float) (Math.PI / 180.0));
      Quaternionf combined = new Quaternionf(torsoQuat).mul(localQuat);
      Vector3f euler = new Vector3f();
      combined.getEulerAnglesZYX(euler);
      part.setRotation(euler.x, euler.y, euler.z);
   }

   private static float lerpFloat(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(v) ? v : 1.0F));
   }

   private static float clampScale(float v) {
      return Math.max(0.01F, Math.min(4.0F, Float.isFinite(v) ? v : 1.0F));
   }

   private static float clampStretch(float v) {
      return Math.max(0.25F, Math.min(4.5F, Float.isFinite(v) ? v : 1.0F));
   }

   public static SkeletonPose.Builder builder() {
      return new SkeletonPose.Builder();
   }

   public SkeletonPose.Builder toBuilder() {
      return new SkeletonPose.Builder()
         .head(this.head)
         .torso(this.torso)
         .leftArm(this.leftArm)
         .rightArm(this.rightArm)
         .leftLeg(this.leftLeg)
         .rightLeg(this.rightLeg)
         .bodyOffset(this.bodyX, this.bodyY, this.bodyZ)
         .bodyRotation(this.bodyPitch, this.bodyYaw, this.bodyRoll)
         .bodyScale(this.bodyScale)
         .bodyStretch(this.bodyStretch)
         .alpha(this.alpha)
         .gunProp(this.gunProp)
         .crossProp(this.crossProp)
         .swordProp(this.swordProp)
         .treeProp(this.treeProp)
         .blackHoleProp(this.blackHoleProp)
         .stormProp(this.stormProp)
         .reaperProp(this.reaperProp)
         .evokerProp(this.evokerProp)
         .cigarProp(this.cigarProp)
         .noirProp(this.noirProp)
         .graveyardProp(this.graveyardProp)
         .elapsedSeconds(this.elapsedSeconds);
   }

   public static final class Builder {
      private PartPose head = PartPose.IDENTITY;
      private PartPose torso = PartPose.IDENTITY;
      private PartPose leftArm = PartPose.IDENTITY;
      private PartPose rightArm = PartPose.IDENTITY;
      private PartPose leftLeg = PartPose.IDENTITY;
      private PartPose rightLeg = PartPose.IDENTITY;
      private float bodyX;
      private float bodyY;
      private float bodyZ;
      private float bodyPitch;
      private float bodyYaw;
      private float bodyRoll;
      private float bodyScale = 1.0F;
      private float bodyStretch = 1.0F;
      private float alpha = 1.0F;
      private PropPose gunProp = PropPose.HIDDEN;
      private PropPose crossProp = PropPose.HIDDEN;
      private PropPose swordProp = PropPose.HIDDEN;
      private PropPose treeProp = PropPose.HIDDEN;
      private PropPose blackHoleProp = PropPose.HIDDEN;
      private PropPose stormProp = PropPose.HIDDEN;
      private PropPose reaperProp = PropPose.HIDDEN;
      private PropPose evokerProp = PropPose.HIDDEN;
      private PropPose cigarProp = PropPose.HIDDEN;
      private PropPose noirProp = PropPose.HIDDEN;
      private PropPose graveyardProp = PropPose.HIDDEN;
      private float elapsedSeconds;

      public SkeletonPose.Builder head(PartPose head) {
         this.head = head;
         return this;
      }

      public SkeletonPose.Builder head(float pitch, float yaw, float roll) {
         this.head = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder torso(PartPose torso) {
         this.torso = torso;
         return this;
      }

      public SkeletonPose.Builder torso(float pitch, float yaw, float roll) {
         this.torso = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder leftArm(PartPose leftArm) {
         this.leftArm = leftArm;
         return this;
      }

      public SkeletonPose.Builder leftArm(float pitch, float yaw, float roll) {
         this.leftArm = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder rightArm(PartPose rightArm) {
         this.rightArm = rightArm;
         return this;
      }

      public SkeletonPose.Builder rightArm(float pitch, float yaw, float roll) {
         this.rightArm = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder leftLeg(PartPose leftLeg) {
         this.leftLeg = leftLeg;
         return this;
      }

      public SkeletonPose.Builder leftLeg(float pitch, float yaw, float roll) {
         this.leftLeg = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder rightLeg(PartPose rightLeg) {
         this.rightLeg = rightLeg;
         return this;
      }

      public SkeletonPose.Builder rightLeg(float pitch, float yaw, float roll) {
         this.rightLeg = PartPose.angles(pitch, yaw, roll);
         return this;
      }

      public SkeletonPose.Builder bodyOffset(float x, float y, float z) {
         this.bodyX = x;
         this.bodyY = y;
         this.bodyZ = z;
         return this;
      }

      public SkeletonPose.Builder bodyRotation(float pitch, float yaw, float roll) {
         this.bodyPitch = pitch;
         this.bodyYaw = yaw;
         this.bodyRoll = roll;
         return this;
      }

      public SkeletonPose.Builder bodyScale(float bodyScale) {
         this.bodyScale = bodyScale;
         return this;
      }

      public SkeletonPose.Builder bodyStretch(float bodyStretch) {
         this.bodyStretch = bodyStretch;
         return this;
      }

      public SkeletonPose.Builder alpha(float alpha) {
         this.alpha = alpha;
         return this;
      }

      public SkeletonPose.Builder gunProp(PropPose gunProp) {
         this.gunProp = gunProp;
         return this;
      }

      public SkeletonPose.Builder crossProp(PropPose crossProp) {
         this.crossProp = crossProp;
         return this;
      }

      public SkeletonPose.Builder swordProp(PropPose swordProp) {
         this.swordProp = swordProp;
         return this;
      }

      public SkeletonPose.Builder treeProp(PropPose treeProp) {
         this.treeProp = treeProp;
         return this;
      }

      public SkeletonPose.Builder blackHoleProp(PropPose blackHoleProp) {
         this.blackHoleProp = blackHoleProp;
         return this;
      }

      public SkeletonPose.Builder stormProp(PropPose stormProp) {
         this.stormProp = stormProp;
         return this;
      }

      public SkeletonPose.Builder reaperProp(PropPose reaperProp) {
         this.reaperProp = reaperProp;
         return this;
      }

      public SkeletonPose.Builder evokerProp(PropPose evokerProp) {
         this.evokerProp = evokerProp;
         return this;
      }

      public SkeletonPose.Builder cigarProp(PropPose cigarProp) {
         this.cigarProp = cigarProp;
         return this;
      }

      public SkeletonPose.Builder noirProp(PropPose noirProp) {
         this.noirProp = noirProp;
         return this;
      }

      public SkeletonPose.Builder graveyardProp(PropPose graveyardProp) {
         this.graveyardProp = graveyardProp;
         return this;
      }

      public SkeletonPose.Builder elapsedSeconds(float elapsedSeconds) {
         this.elapsedSeconds = elapsedSeconds;
         return this;
      }

      public SkeletonPose build() {
         return new SkeletonPose(
            this.head,
            this.torso,
            this.leftArm,
            this.rightArm,
            this.leftLeg,
            this.rightLeg,
            this.bodyX,
            this.bodyY,
            this.bodyZ,
            this.bodyPitch,
            this.bodyYaw,
            this.bodyRoll,
            this.bodyScale,
            this.bodyStretch,
            this.alpha,
            this.gunProp,
            this.crossProp,
            this.swordProp,
            this.treeProp,
            this.blackHoleProp,
            this.stormProp,
            this.reaperProp,
            this.evokerProp,
            this.cigarProp,
            this.noirProp,
            this.graveyardProp,
            this.elapsedSeconds
         );
      }
   }
}
