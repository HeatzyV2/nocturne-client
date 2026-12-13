package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public final class HoppinDihAnimation {
   public static final long DURATION_MILLIS = 15045L;
   public static final float MUSIC_BPM = 146.0F;
   public static final float HOP_SECONDS = 0.36666667F;
   public static final float SPIN_START_SECONDS = 13.166667F;
   private static final float SPIN_END_SECONDS = 14.7F;
   private static final float TAU = ((float)Math.PI * 2F);
   private static final float DEG = ((float)Math.PI / 180F);
   private static final float[][] FRAMES = new float[][]{{4.2F, -86.0F, -79.0F, -5.0F, -3.0F, 10.0F}, {7.3F, -94.0F, -86.0F, -7.0F, -6.0F, 11.0F}, {7.8F, -96.0F, -88.0F, -8.0F, -7.0F, 11.0F}, {8.7F, -99.0F, -91.0F, -9.0F, -8.0F, 12.0F}, {6.1F, -92.0F, -85.0F, -6.0F, -4.0F, 11.0F}, {2.4F, -83.0F, -77.0F, -2.0F, 1.0F, 10.0F}, {0.3F, -77.0F, -72.0F, 2.0F, 4.0F, 9.0F}, {0.0F, -76.0F, -70.0F, 3.0F, 5.0F, 9.0F}, {0.0F, -76.0F, -70.0F, 3.0F, 5.0F, 9.0F}, {0.16F, -78.0F, -72.0F, 1.0F, 3.0F, 9.0F}, {1.7F, -81.0F, -75.0F, -2.0F, 0.0F, 10.0F}};

   private HoppinDihAnimation() {
   }

   public static void apply(HumanoidModel<?> model, float seconds, float mix) {
      if (Float.isFinite(seconds) && Float.isFinite(mix) && !(mix <= 0.0F)) {
         mix = Math.clamp(mix, 0.0F, 1.0F);
         float frame = Math.max(0.0F, seconds) * 30.0F;
         float lift = sample(frame, 0);
         float leg = sample(frame, 1) * ((float)Math.PI / 180F);
         float arm = sample(frame, 2) * ((float)Math.PI / 180F);
         float torso = sample(frame, 3) * ((float)Math.PI / 180F);
         float head = sample(frame, 4) * ((float)Math.PI / 180F);
         float spread = sample(frame, 5) * ((float)Math.PI / 180F);
         rotate(model.rightLeg, leg + 0.034906585F, spread, 0.02617994F, mix);
         rotate(model.leftLeg, leg - 0.034906585F, -spread, -0.02617994F, mix);
         rotate(model.rightArm, arm + 0.05235988F, -0.15707964F, 0.13962634F, mix);
         rotate(model.leftArm, arm, 0.15707964F, -0.13962634F, mix);
         rotate(model.body, torso, 0.0F, 0.0F, mix);
         rotate(model.head, head, -0.034906585F, 0.0F, mix);
         float hipY = 12.0F * (float)Math.cos((double)model.body.xRot);
         float hipZ = 12.0F * (float)Math.sin((double)model.body.xRot);
         model.rightLeg.y = lerp(model.rightLeg.y, hipY, mix);
         model.leftLeg.y = lerp(model.leftLeg.y, hipY, mix);
         model.rightLeg.z = lerp(model.rightLeg.z, hipZ, mix);
         model.leftLeg.z = lerp(model.leftLeg.z, hipZ, mix);
         float bottom = Math.max(legBottom(model.rightLeg), legBottom(model.leftLeg));
         ModelPart var10000 = model.root();
         var10000.y += 24.0F - bottom - (lift + 0.12F) * mix;
         var10000 = model.root();
         var10000.z += 1.1F * mix;
         model.root().xRot = lerp(model.root().xRot, 0.0F, mix);
         model.root().zRot = lerp(model.root().zRot, 0.0F, mix);
         float turn = Math.clamp((seconds - 13.166667F) / 1.5333328F, 0.0F, 1.0F);
         float yaw = -31.415928F * smoother(turn);
         float wrappedYaw = (float)Math.IEEEremainder((double)yaw, (double)((float)Math.PI * 2F));
         model.root().yRot = lerp(model.root().yRot, wrappedYaw, mix);
      }
   }

   private static float legBottom(ModelPart leg) {
      float sx = (float)Math.sin((double)leg.xRot);
      float cx = (float)Math.cos((double)leg.xRot);
      float sy = (float)Math.sin((double)leg.yRot);
      float cy = (float)Math.cos((double)leg.yRot);
      float sz = (float)Math.sin((double)leg.zRot);
      float cz = (float)Math.cos((double)leg.zRot);
      float yx = sz * cy;
      float yy = sz * sy * sx + cz * cx;
      float yz = sz * sy * cx - cz * sx;
      return leg.y + 2.0F * Math.abs(yx) + Math.max(0.0F, 12.0F * yy) + 2.0F * Math.abs(yz);
   }

   private static float sample(float frame, int column) {
      int whole = (int)Math.floor((double)frame);
      float t = frame - (float)whole;
      int i = Math.floorMod(whole, FRAMES.length);
      float a = FRAMES[(i + FRAMES.length - 1) % FRAMES.length][column];
      float b = FRAMES[i][column];
      float c = FRAMES[(i + 1) % FRAMES.length][column];
      float d = FRAMES[(i + 2) % FRAMES.length][column];
      float tangentB = tangent(b - a, c - b);
      float tangentC = tangent(c - b, d - c);
      float t2 = t * t;
      float t3 = t2 * t;
      return (2.0F * t3 - 3.0F * t2 + 1.0F) * b + (t3 - 2.0F * t2 + t) * tangentB + (-2.0F * t3 + 3.0F * t2) * c + (t3 - t2) * tangentC;
   }

   private static float tangent(float before, float after) {
      return before * after <= 0.0F ? 0.0F : 2.0F * before * after / (before + after);
   }

   private static void rotate(ModelPart part, float x, float y, float z, float mix) {
      part.xRot = lerp(part.xRot, x, mix);
      part.yRot = lerp(part.yRot, y, mix);
      part.zRot = lerp(part.zRot, z, mix);
   }

   private static float smoother(float t) {
      return t * t * t * (t * (t * 6.0F - 15.0F) + 10.0F);
   }

   private static float lerp(float from, float to, float t) {
      return from + (to - from) * t;
   }
}
