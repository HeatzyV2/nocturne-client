package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

public final class JerkingOffAnimation {
   public static final float BPM = 78.0F;
   public static final long DURATION_MILLIS = 12000L;
   public static final float BUILDUP_SECONDS = 11.2F;
   public static final float START_CYCLES_PER_SECOND = 0.65F;
   public static final float END_CYCLES_PER_SECOND = 5.2F;
   private static final float TAU = ((float)Math.PI * 2F);

   private JerkingOffAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      float beat = seconds * 2.0F;
      float release = 1.0F - smooth(Math.clamp((seconds - 11.2F) / 0.4F, 0.0F, 1.0F));
      float stroke = (float)Math.sin(motionCycles((double)seconds) * (double)((float)Math.PI * 2F)) * release;
      float groove = (float)Math.sin((double)(beat * ((float)Math.PI * 2F)));
      float bounce = 0.5F - 0.5F * (float)Math.cos((double)(beat * ((float)Math.PI * 2F)));
      float sway = (float)Math.sin((double)(beat * ((float)Math.PI * 2F) / 4.0F));
      pose(m.rightArm, -0.23F, -0.9F, -0.3F, mix);
      ModelPart var10000 = m.rightArm;
      var10000.z -= 0.9F * mix;
      pose(m.leftArm, -0.1F - 0.05F * stroke, -0.06F, -0.2F - 0.035F * sway, mix);
      float knee = (0.16F + 0.16F * bounce) * mix;
      pose(m.rightLeg, -0.08F - 0.08F * bounce, -0.06F, 0.1F, mix);
      pose(m.leftLeg, -0.08F - 0.08F * bounce, 0.06F, -0.1F, mix);
      ArticulatedEmoteRig.bend(m, (-0.32F + 0.14F * stroke) * mix, (-0.3F - 0.12F * stroke) * mix, knee, knee);
      pose(m.body, 0.025F + 0.02F * bounce, 0.045F * sway, 0.0F, mix);
      pose(m.head, -0.045F + 0.055F * groove, -0.08F + 0.055F * sway, 0.0F, mix);
      pose(m.root(), 0.0F, 0.035F * sway, 0.0F, mix);
      float lowest = Math.max(footBottom(m.rightLeg, knee), footBottom(m.leftLeg, knee));
      var10000 = m.root();
      var10000.y += 24.0F - lowest;
   }

   public static double motionCycles(double seconds) {
      double t = Math.max((double)0.0F, seconds);
      double u = Math.min((double)1.0F, t / (double)11.2F);
      double ramp = u * u * u - (double)0.5F * u * u * u * u;
      return (double)0.65F * Math.min(t, (double)11.2F) + (double)50.959995F * ramp + (double)5.2F * Math.max((double)0.0F, t - (double)11.2F);
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static float footBottom(ModelPart leg, float knee) {
      float bottom = -Float.MAX_VALUE;
      Vector3f corner = new Vector3f();

      for(int x = -1; x <= 1; x += 2) {
         for(int z = -1; z <= 1; z += 2) {
            corner.set((float)x * 2.0F, 6.0F, (float)z * 2.0F).rotateX(knee).add(0.0F, 6.0F, 0.0F).rotateX(leg.xRot).rotateY(leg.yRot).rotateZ(leg.zRot).add(leg.x, leg.y, leg.z);
            bottom = Math.max(bottom, corner.y);
         }
      }

      return bottom;
   }

   private static void pose(ModelPart part, float x, float y, float z, float mix) {
      part.xRot += (x - part.xRot) * mix;
      part.yRot += (y - part.yRot) * mix;
      part.zRot += (z - part.zRot) * mix;
   }
}
