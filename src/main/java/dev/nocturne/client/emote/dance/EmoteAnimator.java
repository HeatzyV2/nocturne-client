package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

/** Dance poses ported from 67Client: each animation writes the model's part angles, blended by {@code mix}. */
public final class EmoteAnimator {
   private static final float TAU = ((float)Math.PI * 2F);

   private EmoteAnimator() {
   }

   public static void apply(HumanoidModel<?> model, Dance.Animation animation, float seconds, float bpm, float mix) {
      if (!(mix <= 0.001F)) {
         float beat = seconds * bpm / 60.0F;
         switch (animation) {
            case TWERKING:
               TwerkingAnimation.apply(model, seconds, mix);
               break;
            case TAKE_THE_L:
               TakeTheLAnimation.apply(model, seconds, mix);
               break;
            case SHUFFLE:
               shuffle(model, beat, mix);
               break;
            case WIZOX_BAN:
               WizoxBanAnimation.apply(model, seconds, mix);
               break;
            case ORANGE_JUSTICE:
               OrangeJusticeAnimation.apply(model, seconds, mix);
               break;
            case PASSINHO_DO_JAMAL:
               PassinhoJamalAnimation.apply(model, seconds, mix);
               break;
            case HOPPIN_DIH:
               HoppinDihAnimation.apply(model, seconds, mix);
               break;
            case LUSH_LIFE:
               LushLifeAnimation.apply(model, seconds, mix);
               break;
            case FAREX_PULL_MY_PEARL:
               FarexAnimation.apply(model, seconds, mix);
               break;
            case JERKING_OFF:
               JerkingOffAnimation.apply(model, seconds, mix);
         }

      }
   }

   private static void shuffle(HumanoidModel<?> m, float b, float k) {
      float feet = sin(b);
      float half = sin(b * 0.5F);
      float quarter = sin(b * 0.25F);
      float bounce = pulse(b * 2.0F);
      root(m.root(), -0.75F * bounce, 0.045F, 0.075F * quarter, 0.08F * half, k);
      part(m.body, 0.11F, -0.09F * quarter, 0.11F * half, k);
      part(m.head, -0.035F, 0.11F * quarter, -0.075F * half, k);
      part(m.rightArm, -0.35F - 0.34F * feet, 0.08F * half, 0.27F + 0.13F * half, k);
      part(m.leftArm, -0.35F + 0.34F * feet, 0.08F * half, -0.27F + 0.13F * half, k);
      offsetPart(m.rightLeg, 0.12F * feet - 0.06F * bounce, -0.1F * half, -0.08F * half, k);
      offsetPart(m.leftLeg, -0.12F * feet - 0.06F * bounce, 0.1F * half, -0.08F * half, k);
   }

   private static float sin(float beats) {
      return (float)Math.sin((double)(beats * ((float)Math.PI * 2F)));
   }

   private static float pulse(float beats) {
      float value = (float)Math.sin((double)fract(beats) * Math.PI);
      return value * value;
   }

   private static float signedPulse(float beats) {
      int beat = (int)Math.floor((double)beats);
      float value = (float)Math.sin((double)fract(beats) * Math.PI);
      value *= value;
      return (beat & 1) == 0 ? value : -value;
   }

   private static float fract(float value) {
      return value - (float)Math.floor((double)value);
   }

   private static void root(ModelPart root, float y, float xRot, float yRot, float zRot, float k) {
      root.y += y * k;
      root.xRot = lerp(root.xRot, xRot, k);
      root.yRot = lerp(root.yRot, yRot, k);
      root.zRot = lerp(root.zRot, zRot, k);
   }

   private static void part(ModelPart part, float xRot, float yRot, float zRot, float k) {
      part.xRot = lerp(part.xRot, xRot, k);
      part.yRot = lerp(part.yRot, yRot, k);
      part.zRot = lerp(part.zRot, zRot, k);
   }

   private static void offsetPart(ModelPart part, float xRot, float yRot, float zRot, float k) {
      part.xRot += xRot * k;
      part.yRot += yRot * k;
      part.zRot += zRot * k;
   }

   private static float lerp(float from, float to, float amount) {
      return from + (to - from) * amount;
   }
}
