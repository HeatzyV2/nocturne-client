package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

public final class TwerkingAnimation {
   public static final float BPM = 145.0F;
   public static final long DURATION_MILLIS = 14371L;
   private static final float RAD = ((float)Math.PI / 180F);
   private static final float[][] INTRO = new float[][]{{0.0F, 180.0F, 8.0F, 12.0F, 0.0F}, {0.267F, 197.0F, 11.0F, -12.0F, 0.0F}, {0.533F, 185.0F, 18.0F, 10.0F, 0.0F}, {0.8F, 180.0F, 24.0F, -7.0F, 0.0F}, {0.933F, 195.0F, 28.0F, -5.0F, -2.0F}, {1.2F, 268.0F, 27.0F, 0.0F, -3.0F}, {1.467F, 342.0F, 25.0F, 2.0F, -3.0F}, {1.733F, 360.0F, 12.0F, 1.0F, -2.0F}, {2.0F, 350.0F, 4.0F, 0.0F, 4.0F}, {2.267F, 354.0F, 5.0F, 0.0F, 7.0F}, {2.533F, 360.0F, 11.0F, 0.0F, 3.0F}, {2.8F, 360.0F, 9.0F, -6.0F, 0.0F}, {3.067F, 360.0F, 3.0F, -13.0F, -4.0F}, {3.333F, 365.0F, 7.0F, -3.0F, -7.0F}, {3.6F, 417.0F, 20.0F, 6.0F, -3.0F}, {3.867F, 486.0F, 26.0F, 3.0F, 0.0F}, {4.133F, 534.0F, 21.0F, 0.0F, 0.0F}, {4.4F, 540.0F, 7.0F, 0.0F, 0.0F}, {4.667F, 540.0F, 4.0F, 0.0F, 0.0F}};
   private static final float[][] RIGHT_KNEE = new float[][]{{4.933F, 5.267F, 5.567F}, {6.6F, 6.933F, 7.267F}, {11.333F, 11.667F, 12.033F}, {13.067F, 13.433F, 13.767F}};
   private static final float[][] LEFT_KNEE = new float[][]{{5.767F, 6.133F, 6.433F}, {7.433F, 7.767F, 8.067F}, {12.167F, 12.567F, 12.9F}, {13.867F, 14.267F, 14.6F}};
   private static final float[][] DEPTH = new float[][]{{0.0F, 0.0F}, {4.433F, 0.0F}, {4.8F, 0.13F}, {7.9F, 0.13F}, {8.267F, 0.42F}, {8.533F, 0.68F}, {8.933F, 0.82F}, {9.333F, 0.92F}, {9.733F, 1.0F}, {10.133F, 0.91F}, {10.467F, 0.35F}, {10.9F, 0.22F}, {11.3F, 0.13F}, {14.371F, 0.13F}};

   private TwerkingAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      if (Float.isFinite(seconds) && Float.isFinite(mix) && !(mix <= 0.0F)) {
         mix = Math.clamp(mix, 0.0F, 1.0F);
         float t = Math.clamp(seconds, 0.0F, 14.371F);
         float groove = smooth(Math.clamp((t - 4.35F) / 0.4F, 0.0F, 1.0F));
         float right = envelope(RIGHT_KNEE, t);
         float left = envelope(LEFT_KNEE, t);
         float depth = sample(DEPTH, t, 1);
         float pump = TwerkingHipTrack.sample(t) * groove;
         float transfer = right - left;
         float sway = 2.2F * transfer + 0.16F * groove * (float)Math.sin((double)(t - 4.6F) * Math.PI * (double)145.0F / (double)60.0F);
         float pelvisZ = (0.6F + 0.65F * pump + 0.65F * depth) * groove;
         float rightKnee = (0.4F + 0.8F * depth - 0.38F * pump + 0.94F * right) * groove;
         float leftKnee = (0.4F + 0.8F * depth - 0.38F * pump + 0.94F * left) * groove;
         float spread = (7.0F + 12.0F * depth) * ((float)Math.PI / 180F) * groove;
         float step = t < 1.0F ? (float)Math.sin((double)t * Math.PI * (double)4.0F) * 0.25F : 0.0F;
         pose(m.rightLeg, -rightKnee * 0.6F - pelvisZ / 12.0F + step, -(6.0F * groove + 20.0F * right) * ((float)Math.PI / 180F), spread + 0.4F * right + 0.18F * transfer, mix);
         pose(m.leftLeg, -leftKnee * 0.6F - pelvisZ / 12.0F - step, (6.0F * groove + 20.0F * left) * ((float)Math.PI / 180F), -spread - 0.4F * left + 0.18F * transfer, mix);
         float torsoPitch = (9.0F * groove + 11.0F * depth + 6.0F * pump) * ((float)Math.PI / 180F);
         float torsoYaw = -7.0F * transfer * ((float)Math.PI / 180F);
         float torsoRoll = (3.0F * transfer + 0.7F * pump) * ((float)Math.PI / 180F);
         pose(m.body, torsoPitch, torsoYaw, torsoRoll, mix);
         Vector3f neck = (new Vector3f(0.0F, -12.0F, 0.0F)).rotateX(m.body.xRot).rotateY(m.body.yRot).rotateZ(m.body.zRot).add(0.0F, 12.0F, 0.0F);
         ModelPart var10000 = m.body;
         var10000.x += neck.x;
         var10000 = m.body;
         var10000.y += neck.y;
         var10000 = m.body;
         var10000.z += neck.z;
         var10000 = m.head;
         var10000.x += neck.x;
         var10000 = m.head;
         var10000.y += neck.y;
         var10000 = m.head;
         var10000.z += neck.z;
         shoulder(m.rightArm, -5.0F, m.body);
         shoulder(m.leftArm, 5.0F, m.body);
         float opening = sample(INTRO, t, 2) * ((float)Math.PI / 180F);
         float swing = sample(INTRO, t, 3) * ((float)Math.PI / 180F);
         pose(m.rightArm, swing + (0.04F + 0.09F * pump) * groove, -0.06F * right, opening + 0.13F * right + 0.03F * depth, mix);
         pose(m.leftArm, -swing + (0.04F + 0.09F * pump) * groove, 0.06F * left, -opening - 0.13F * left - 0.03F * depth, mix);
         ArticulatedEmoteRig.bend(m, (-0.06F - 0.13F * right) * mix, (-0.06F - 0.13F * left) * mix, rightKnee * mix, leftKnee * mix);
         pose(m.head, (-2.0F * groove - 2.0F * pump) * ((float)Math.PI / 180F), (12.0F * right - 10.0F * left) * ((float)Math.PI / 180F), sample(INTRO, t, 4) * ((float)Math.PI / 180F) - torsoRoll * 0.4F, mix);
         float yaw = sample(INTRO, t, 1) - 180.0F + 8.0F * transfer;
         float wrapped = (float)Math.IEEEremainder((double)(yaw * ((float)Math.PI / 180F)), (Math.PI * 2D));
         pose(m.root(), 0.0F, wrapped, 0.0F, mix);
         var10000 = m.root();
         var10000.x += sway * mix;
         var10000 = m.root();
         var10000.z += pelvisZ * mix;
         float bottom = Math.max(footBottom(m.rightLeg, rightKnee * mix), footBottom(m.leftLeg, leftKnee * mix));
         var10000 = m.root();
         var10000.y += 24.0F - bottom;
      }
   }

   private static void shoulder(ModelPart arm, float side, ModelPart body) {
      Vector3f p = (new Vector3f(side, -10.0F, 0.0F)).rotateX(body.xRot).rotateY(body.yRot).rotateZ(body.zRot).add(0.0F, 12.0F, 0.0F);
      arm.x += p.x - side;
      arm.y += p.y - 2.0F;
      arm.z += p.z;
   }

   private static float footBottom(ModelPart leg, float knee) {
      float bottom = -Float.MAX_VALUE;
      Vector3f p = new Vector3f();

      for(int x = -1; x <= 1; x += 2) {
         for(int z = -1; z <= 1; z += 2) {
            p.set((float)x * 2.0F, 6.0F, (float)z * 2.0F).rotateX(knee).add(0.0F, 6.0F, 0.0F).rotateX(leg.xRot).rotateY(leg.yRot).rotateZ(leg.zRot).add(leg.x, leg.y, leg.z);
            bottom = Math.max(bottom, p.y);
         }
      }

      return bottom;
   }

   private static float envelope(float[][] windows, float t) {
      for(float[] w : windows) {
         if (t >= w[0] && t <= w[2]) {
            return t < w[1] ? smooth((t - w[0]) / (w[1] - w[0])) : 1.0F - smooth((t - w[1]) / (w[2] - w[1]));
         }
      }

      return 0.0F;
   }

   private static float sample(float[][] keys, float t, int column) {
      if (t <= keys[0][0]) {
         return keys[0][column];
      } else {
         for(int i = 1; i < keys.length; ++i) {
            if (t <= keys[i][0]) {
               float[] a = keys[i - 1];
               float[] b = keys[i];
               return lerp(a[column], b[column], smooth((t - a[0]) / (b[0] - a[0])));
            }
         }

         return keys[keys.length - 1][column];
      }
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static void pose(ModelPart part, float x, float y, float z, float mix) {
      part.xRot = lerp(part.xRot, x, mix);
      part.yRot = lerp(part.yRot, y, mix);
      part.zRot = lerp(part.zRot, z, mix);
   }
}
