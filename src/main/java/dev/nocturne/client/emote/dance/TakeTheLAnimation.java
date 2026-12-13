package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

public final class TakeTheLAnimation {
   public static final float BPM = 150.0F;
   public static final long DURATION_MILLIS = 25267L;
   public static final float CYCLE_SECONDS = 0.8F;
   private static final float[][] STEP = new float[][]{{0.0F, -0.34F, 1.05F, 0.42F, -0.16F, 0.1F, 0.28F, 0.05F}, {0.17F, -0.14F, 1.35F, 0.08F, -0.1F, 0.14F, 0.18F, 0.0F}, {0.34F, -0.15F, 1.32F, 0.1F, -0.13F, 0.12F, 0.24F, 0.1F}, {0.55F, -0.6F, 0.8F, 0.92F, -0.3F, 0.14F, 0.55F, 1.2F}, {0.72F, -0.8F, 0.3F, 1.35F, -0.7F, 0.42F, 1.24F, 2.25F}, {0.88F, -0.3F, 0.14F, 0.62F, -0.8F, 0.75F, 1.0F, 1.1F}, {1.0F, -0.16F, 0.1F, 0.28F, -0.34F, 1.05F, 0.42F, 0.05F}};

   private TakeTheLAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      float beat = seconds * 2.0F / 0.8F;
      float phase = beat - (float)Math.floor((double)beat);
      boolean kickLeft = ((int)Math.floor((double)beat) & 1) == 0;

      int segment;
      for(segment = 0; segment < STEP.length - 2 && phase > STEP[segment + 1][0]; ++segment) {
      }

      float[] a = STEP[segment];
      float[] b = STEP[segment + 1];
      float t = (phase - a[0]) / (b[0] - a[0]);
      t = t * t * (3.0F - 2.0F * t);
      float kickX = lerp(a[1], b[1], t);
      float kickZ = lerp(a[2], b[2], t);
      float kickKnee = lerp(a[3], b[3], t);
      float standX = lerp(a[4], b[4], t);
      float standZ = lerp(a[5], b[5], t);
      float standKnee = lerp(a[6], b[6], t);
      float hop = lerp(a[7], b[7], t);
      float sway = (float)Math.cos((double)beat * Math.PI);
      float bob = (float)Math.sin((double)beat * Math.PI * (double)2.0F);
      pose(m.rightLeg, kickLeft ? standX : kickX, -0.06F, kickLeft ? standZ : kickZ, mix);
      pose(m.leftLeg, kickLeft ? kickX : standX, 0.06F, kickLeft ? -kickZ : -standZ, mix);
      float rightKnee = (kickLeft ? standKnee : kickKnee) * mix;
      float leftKnee = (kickLeft ? kickKnee : standKnee) * mix;
      pose(m.rightArm, -0.5F, 0.0F, 2.55F + 0.025F * bob, mix);
      pose(m.leftArm, -0.18F, 0.06F, -0.76F + 0.035F * sway, mix);
      ArticulatedEmoteRig.bend(m, -0.47F * mix, -0.28F * mix, rightKnee, leftKnee, (1.21F - 0.025F * bob) * mix, 1.63F * mix);
      ArticulatedEmoteRig.showLGesture(m, mix > 0.5F);
      pose(m.body, 0.045F + 0.025F * bob, -0.035F * sway, 0.025F * sway, mix);
      pose(m.head, -0.035F - 0.035F * bob, 0.045F * sway, -0.035F * sway, mix);
      pose(m.root(), 0.0F, 0.035F * sway, -0.018F * sway, mix);
      ModelPart var10000 = m.root();
      var10000.x += 0.3F * sway * mix;
      float lowest = Math.max(footBottom(m, m.rightLeg, rightKnee), footBottom(m, m.leftLeg, leftKnee));
      var10000 = m.root();
      var10000.y += 24.0F - lowest - hop * mix;
   }

   private static float footBottom(HumanoidModel<?> m, ModelPart leg, float knee) {
      float bottom = -Float.MAX_VALUE;
      Vector3f corner = new Vector3f();

      for(int x = -1; x <= 1; x += 2) {
         for(int z = -1; z <= 1; z += 2) {
            corner.set((float)x * 2.0F, 6.0F, (float)z * 2.0F).rotateX(knee).add(0.0F, 6.0F, 0.0F).rotateX(leg.xRot).rotateY(leg.yRot).rotateZ(leg.zRot).add(leg.x, leg.y, leg.z).rotateX(m.root().xRot).rotateY(m.root().yRot).rotateZ(m.root().zRot);
            bottom = Math.max(bottom, corner.y);
         }
      }

      return bottom;
   }

   private static void pose(ModelPart part, float x, float y, float z, float mix) {
      part.xRot = lerp(part.xRot, x, mix);
      part.yRot = lerp(part.yRot, y, mix);
      part.zRot = lerp(part.zRot, z, mix);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }
}
