package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PassinhoJamalAnimation {
   private static final float[][] UPPER = new float[][]{{0.0F, -1.0F, 1.0F, 0.0F, 0.0F}, {0.23F, -1.0F, 1.0F, 0.0F, 0.0F}, {0.57F, -0.2F, 0.15F, 0.0F, 0.0F}, {0.83F, 0.0F, 0.0F, -0.04F, 0.0F}, {1.03F, 0.0F, 0.0F, -0.1F, 0.0F}, {1.37F, 0.0F, 0.0F, -0.02F, 0.0F}, {1.7F, 0.0F, 0.05F, 0.0F, 0.0F}, {2.03F, 1.0F, 0.12F, 0.045F, -0.16F}, {2.2F, 1.0F, 0.12F, 0.04F, -0.17F}, {2.47F, 0.0F, 0.1F, -0.04F, 0.0F}, {2.77F, -1.0F, 0.13F, -0.04F, 0.12F}, {2.93F, -0.8F, 0.12F, -0.01F, 0.1F}, {3.03F, -0.3F, 0.25F, 0.0F, 0.02F}, {3.23F, -1.0F, 1.0F, -0.06F, 0.08F}, {3.33F, -1.0F, 1.0F, -0.07F, 0.1F}, {3.43F, 0.0F, 0.5F, 0.0F, 0.0F}, {3.6F, 1.0F, 0.93F, 0.06F, -0.1F}, {3.7F, 0.85F, 0.92F, 0.04F, -0.08F}, {3.8F, 0.0F, 0.55F, 0.0F, 0.0F}, {4.0F, -1.0F, 1.0F, -0.1F, 0.16F}, {4.17F, -0.94F, 0.94F, -0.075F, 0.16F}, {4.37F, -1.0F, 1.0F, -0.085F, 0.11F}, {4.5F, 0.0F, 0.55F, 0.0F, 0.0F}, {4.73F, 1.0F, 1.0F, 0.095F, -0.15F}, {4.93F, 0.95F, 0.96F, 0.075F, -0.13F}, {5.1F, 0.55F, 0.88F, 0.035F, -0.08F}, {5.23F, 0.0F, 0.55F, 0.0F, 0.0F}, {5.43F, -1.0F, 1.0F, -0.09F, 0.16F}, {5.63F, -1.0F, 0.96F, -0.08F, 0.15F}, {5.8F, -0.75F, 0.93F, -0.06F, 0.09F}, {6.03F, -0.5F, 0.7F, -0.01F, 0.0F}, {6.17F, -0.65F, 0.8F, 0.035F, -0.06F}, {6.43F, -0.55F, 0.77F, 0.05F, -0.07F}, {6.6F, -0.4F, 0.7F, 0.01F, -0.02F}, {6.73F, 0.4F, 0.8F, 0.045F, -0.1F}, {6.9F, 1.0F, 1.0F, 0.1F, -0.22F}, {7.07F, 0.92F, 0.94F, 0.085F, -0.2F}, {7.2F, 0.8F, 0.94F, 0.06F, -0.16F}, {7.33F, 0.0F, 0.6F, 0.0F, -0.02F}, {7.57F, -1.0F, 1.0F, -0.09F, 0.13F}, {7.77F, -0.94F, 0.96F, -0.075F, 0.14F}, {7.93F, -0.85F, 0.94F, -0.07F, 0.1F}, {8.07F, 0.0F, 0.55F, 0.0F, 0.0F}, {8.3F, 1.0F, 1.0F, 0.11F, -0.15F}, {8.5F, 0.95F, 0.94F, 0.09F, -0.16F}, {8.67F, 0.75F, 0.92F, 0.065F, -0.12F}, {8.83F, -0.4F, 0.63F, 0.0F, -0.04F}, {9.0F, -0.65F, 0.72F, -0.005F, 0.02F}, {9.17F, -0.5F, 0.68F, -0.01F, 0.03F}, {9.37F, -0.65F, 0.75F, -0.045F, 0.1F}, {9.53F, -0.65F, 0.79F, -0.06F, 0.13F}, {9.7F, -1.0F, 1.0F, -0.095F, 0.22F}, {9.87F, -0.95F, 0.95F, -0.085F, 0.22F}, {10.03F, -0.8F, 0.96F, -0.07F, 0.16F}, {10.17F, 0.0F, 0.55F, 0.0F, 0.02F}, {10.37F, 1.0F, 1.0F, 0.095F, -0.12F}, {10.57F, 0.95F, 0.95F, 0.085F, -0.14F}, {10.73F, 0.8F, 0.93F, 0.06F, -0.1F}, {10.87F, 0.0F, 0.55F, 0.0F, 0.0F}, {11.07F, -1.0F, 1.0F, -0.095F, 0.14F}, {11.23F, -0.95F, 0.95F, -0.08F, 0.14F}, {11.433F, -0.8F, 0.96F, -0.07F, 0.12F}};
   private static final float[][] STEPS = new float[][]{{0.64F, 1.0F, 0.36F}, {0.86F, -1.0F, 0.3F}, {1.12F, 1.0F, 0.22F}, {1.33F, -1.0F, 0.22F}, {1.92F, -1.0F, 0.22F}, {2.38F, 1.0F, 0.22F}, {2.72F, -1.0F, 0.2F}, {3.27F, -1.0F, 1.0F}, {3.6F, 1.0F, 0.86F}, {4.0F, -1.0F, 1.0F}, {4.37F, -1.0F, 0.9F}, {4.77F, 1.0F, 1.0F}, {5.1F, 1.0F, 0.87F}, {5.43F, -1.0F, 1.0F}, {5.8F, -1.0F, 0.86F}, {6.13F, -1.0F, 0.96F}, {6.47F, -1.0F, 1.05F}, {6.9F, 1.0F, 1.0F}, {7.2F, 1.0F, 0.86F}, {7.57F, -1.0F, 1.04F}, {7.93F, -1.0F, 0.91F}, {8.3F, 1.0F, 1.0F}, {8.63F, 1.0F, 0.88F}, {8.97F, -1.0F, 0.98F}, {9.33F, -1.0F, 0.96F}, {9.7F, -1.0F, 1.0F}, {10.03F, -1.0F, 0.9F}, {10.37F, 1.0F, 0.99F}, {10.73F, 1.0F, 0.88F}, {11.07F, -1.0F, 1.0F}, {11.4F, -1.0F, 0.87F}};

   private PassinhoJamalAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      if (!(mix <= 0.001F)) {
         float t = Math.clamp(seconds, 0.0F, 11.433F);
         float k = Math.clamp(mix, 0.0F, 1.0F);

         int frame;
         for(frame = 0; frame < UPPER.length - 2 && t > UPPER[frame + 1][0]; ++frame) {
         }

         float[] a = UPPER[frame];
         float[] b = UPPER[frame + 1];
         float f = smooth(Math.clamp((t - a[0]) / (b[0] - a[0]), 0.0F, 1.0F));
         float reach = lerp(a[1], b[1], f);
         float height = lerp(a[2], b[2], f);
         float roll = lerp(a[3], b[3], f);
         float yaw = lerp(a[4], b[4], f);
         float right = lift(t, 1.0F);
         float left = lift(t, -1.0F);
         float weight = left - right;
         float energy = smooth(Math.clamp((t - 1.55F) / 1.55F, 0.0F, 1.0F));
         float beat = (t - 3.351F) * 170.0F / 60.0F;
         float rebound = (float)Math.pow(Math.sin(Math.PI * (double)beat), (double)2.0F) * energy;
         float supportBend = 0.12F + 0.15F * rebound;
         float rightKnee = supportBend + 1.2F * right;
         float leftKnee = supportBend + 1.2F * left;
         ModelPart var10000 = m.root();
         var10000.x += (-0.7F * weight + 0.28F * reach * energy) * k;
         var10000 = m.root();
         var10000.y += (12.0F - 12.0F * (float)Math.cos((double)(supportBend / 2.0F))) * k;
         var10000 = m.root();
         var10000.z += (0.28F * rebound + (t < 1.45F ? -0.7F * smooth(t / 1.45F) : -0.7F)) * k;
         m.root().yRot = lerp(m.root().yRot, yaw, k);
         float pitch = 0.02F + 0.025F * rebound;
         Quaternionf torso = (new Quaternionf()).rotationZYX(roll * k, -0.25F * yaw * k, pitch * k);
         placeUpper(m.body, torso, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, k);
         placeUpper(m.head, torso, 0.0F, 0.0F, 0.0F, -0.035F - 0.045F * rebound, -0.4F * yaw, -0.4F * roll, k);
         float r = Math.max(reach, 0.0F);
         float l = Math.max(-reach, 0.0F);
         poseArm(m.rightArm, torso, true, r, l, height, rebound, k);
         poseArm(m.leftArm, torso, false, l, r, height, rebound, k);
         poseLeg(m.rightLeg, right, rightKnee, true, weight, k);
         poseLeg(m.leftLeg, left, leftKnee, false, weight, k);
         ArticulatedEmoteRig.bend(m, -(0.55F + r * (0.25F + 1.12F * height)) * k, -(0.55F + l * (0.25F + 1.12F * height)) * k, rightKnee * k, leftKnee * k);
      }
   }

   private static void poseArm(ModelPart arm, Quaternionf torso, boolean right, float active, float opposite, float height, float rebound, float k) {
      float side = right ? 1.0F : -1.0F;
      float pitch = -0.06F - 0.06F * rebound - active * (0.1F + 0.74F * height);
      float yaw = -side * active * (0.65F + 0.13F * height);
      float roll = side * (0.14F + 0.1F * opposite - active * 0.18F);
      placeUpper(arm, torso, arm.getInitialPose().x(), arm.getInitialPose().y(), arm.getInitialPose().z(), pitch, yaw, roll, k);
   }

   private static void poseLeg(ModelPart leg, float lift, float knee, boolean right, float weight, float k) {
      float side = right ? 1.0F : -1.0F;
      leg.xRot = lerp(leg.xRot, -knee / 2.0F - 0.43F * lift, k);
      leg.yRot = lerp(leg.yRot, -side * (0.075F + 0.16F * lift), k);
      leg.zRot = lerp(leg.zRot, side * (0.055F + 0.095F * lift) - 0.025F * weight, k);
   }

   private static void placeUpper(ModelPart part, Quaternionf torso, float x, float y, float z, float rx, float ry, float rz, float k) {
      Vector3f origin = torso.transform(new Vector3f(x, y - 12.0F, z)).add(0.0F, 12.0F, 0.0F);
      part.x = lerp(part.x, x, k) + origin.x - x;
      part.y = lerp(part.y, y, k) + origin.y - y;
      part.z = lerp(part.z, z, k) + origin.z - z;
      Quaternionf local = (new Quaternionf()).rotationZYX(lerp(part.zRot, rz, k), lerp(part.yRot, ry, k), lerp(part.xRot, rx, k));
      Vector3f angles = (new Quaternionf(torso)).mul(local).getEulerAnglesZYX(new Vector3f());
      part.setRotation(angles.x, angles.y, angles.z);
   }

   private static float lift(float time, float side) {
      float lift = 0.0F;

      for(float[] step : STEPS) {
         if (step[1] == side) {
            float distance = time - step[0];
            float width = distance < 0.0F ? 0.15F : 0.17F;
            if (Math.abs(distance) < width) {
               lift = Math.max(lift, (1.0F - smooth(Math.abs(distance) / width)) * step[2]);
            }
         }
      }

      return lift;
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }
}
