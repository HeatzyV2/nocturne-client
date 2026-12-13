package dev.nocturne.client.emote.dance;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public final class WizoxBanAnimation {
   public static final float BPM = 136.6F;
   public static final long DURATION_MILLIS = 32000L;
   private static final float RAD = ((float)Math.PI / 180F);
   private static final float[][] BEATS = new float[][]{{0.0F, 0.303F}, {5.0F, 2.498F}, {13.0F, 6.015F}, {21.0F, 9.537F}, {29.0F, 13.064F}, {33.0F, 14.825F}, {41.0F, 18.347F}, {46.0F, 20.596F}, {53.0F, 23.605F}, {61.0F, 27.117F}, {69.0F, 30.624F}, {73.0F, 32.38F}};
   private static final Key[] KEYS = choreography();

   private WizoxBanAnimation() {
   }

   private static Key[] choreography() {
      ArrayList<Key> keys = new ArrayList();
      Pose ready = new Pose();
      Pose point = (new Pose()).right(-88.0F, -18.0F, 9.0F, -8.0F).left(-12.0F, 8.0F, -35.0F, -72.0F).upper(8.0F, -12.0F, -6.0F, -5.0F, -12.0F, 5.0F).shift(-0.7F, 0.0F, 0.0F);
      Pose cross = (new Pose()).right(-60.0F, -52.0F, -12.0F, -78.0F).left(-66.0F, 52.0F, 12.0F, -82.0F).legs(-28.0F, 8.0F, 48.0F, -28.0F, -8.0F, 48.0F).upper(14.0F, 0.0F, 0.0F, -10.0F, 0.0F, 0.0F);
      Pose throwOut = (new Pose()).right(-42.0F, -15.0F, 92.0F, -18.0F).left(-48.0F, 15.0F, -92.0F, -15.0F).legs(-12.0F, 18.0F, 16.0F, -12.0F, -18.0F, 16.0F).upper(-9.0F, 0.0F, 0.0F, 7.0F, 0.0F, 0.0F);
      Pose low = (new Pose()).right(-30.0F, -15.0F, 28.0F, -65.0F).left(-30.0F, 15.0F, -28.0F, -65.0F).legs(-48.0F, 16.0F, 86.0F, -48.0F, -16.0F, 86.0F).upper(22.0F, 0.0F, 0.0F, -12.0F, 0.0F, 0.0F);
      at(keys, -1.0F, ready);
      at(keys, 0.0F, ready.copy().upper(4.0F, -9.0F, -5.0F, -6.0F, -28.0F, 7.0F));
      at(keys, 0.75F, ready.copy().right(-22.0F, -12.0F, 25.0F, -110.0F).upper(7.0F, 12.0F, 7.0F, -8.0F, 24.0F, -7.0F));
      at(keys, 1.75F, point.copy().right(-35.0F, -10.0F, 18.0F, -100.0F));
      at(keys, 2.0F, point);
      at(keys, 2.6F, point);
      at(keys, 2.8F, ready.copy().right(-26.0F, 0.0F, 22.0F, -95.0F));
      at(keys, 3.0F, point.copy().upper(10.0F, -19.0F, -9.0F, -8.0F, -18.0F, 8.0F));
      at(keys, 3.65F, point.copy().right(-75.0F, 24.0F, 44.0F, -15.0F));
      at(keys, 4.4F, low.copy().right(-20.0F, 0.0F, 50.0F, -105.0F).left(-20.0F, 0.0F, -50.0F, -105.0F));
      at(keys, 5.0F, cross);
      at(keys, 5.5F, throwOut.copy().shift(0.0F, 0.0F, 1.3F));
      at(keys, 6.0F, throwOut.copy().upper(5.0F, -18.0F, -15.0F, -8.0F, -12.0F, 10.0F).shift(-1.5F, 0.0F, 0.0F));
      at(keys, 6.75F, low.copy().upper(16.0F, 16.0F, 12.0F, -10.0F, 10.0F, -8.0F));
      at(keys, 7.0F, point.copy().left(-95.0F, 12.0F, -38.0F, -12.0F).right(-20.0F, 0.0F, 38.0F, -95.0F).shift(1.4F, 0.0F, 0.0F));
      at(keys, 7.5F, throwOut.copy().right(-120.0F, -10.0F, 45.0F, -25.0F));
      at(keys, 8.0F, cross.copy().upper(10.0F, -20.0F, -8.0F, -8.0F, 12.0F, 7.0F));
      at(keys, 8.75F, cross.copy().upper(10.0F, 20.0F, 8.0F, -8.0F, -12.0F, -7.0F));
      at(keys, 9.0F, throwOut.copy().right(-150.0F, 0.0F, 20.0F, -12.0F).left(-12.0F, 0.0F, -40.0F, -90.0F));
      at(keys, 9.5F, throwOut.copy().left(-150.0F, 0.0F, -20.0F, -12.0F).right(-12.0F, 0.0F, 40.0F, -90.0F));
      at(keys, 10.0F, low.copy().shift(0.0F, 0.0F, 0.0F));
      at(keys, 10.5F, throwOut.copy().shift(0.0F, 0.0F, 1.8F));
      at(keys, 11.0F, cross.copy().upper(8.0F, -24.0F, -10.0F, -7.0F, 20.0F, 8.0F));
      at(keys, 12.5F, cross.copy().upper(8.0F, -24.0F, -10.0F, -7.0F, 20.0F, 8.0F));
      at(keys, 12.75F, low);
      at(keys, 13.0F, step(false, 1.0F).right(-75.0F, -10.0F, 50.0F, -28.0F).left(24.0F, 0.0F, -18.0F, -70.0F));
      at(keys, 13.5F, step(true, 0.35F).shift(-1.5F, 0.3F, 0.6F));
      at(keys, 14.0F, step(true, 1.0F).right(15.0F, 0.0F, 24.0F, -60.0F).left(-72.0F, 15.0F, -45.0F, -24.0F));
      at(keys, 14.75F, low.copy().shift(1.2F, 0.0F, 0.0F));
      at(keys, 15.0F, step(false, 1.25F).right(-100.0F, -24.0F, 25.0F, -16.0F).shift(2.1F, -0.5F, 0.5F));
      at(keys, 15.5F, step(true, 0.6F).left(-105.0F, 20.0F, -20.0F, -20.0F).shift(1.0F, -0.3F, 0.4F));
      at(keys, 16.0F, step(false, 0.65F).right(-35.0F, 0.0F, 60.0F, -110.0F).shift(-0.5F, 0.0F, 0.5F));
      at(keys, 17.0F, step(true, 1.3F).left(-35.0F, 0.0F, -60.0F, -110.0F).shift(-2.0F, 0.0F, 0.7F));
      at(keys, 17.75F, cross.copy().shift(-1.2F, 0.0F, 0.0F));
      at(keys, 18.0F, step(false, 0.75F).right(-55.0F, -30.0F, 65.0F, -35.0F));
      at(keys, 18.5F, step(true, 0.9F).left(-60.0F, 30.0F, -70.0F, -30.0F));
      at(keys, 19.0F, step(false, 1.0F).right(-115.0F, 0.0F, 30.0F, -30.0F));
      at(keys, 19.5F, step(true, 0.55F).left(-100.0F, 0.0F, -35.0F, -20.0F));
      at(keys, 20.0F, step(false, 0.7F).right(-55.0F, -25.0F, 42.0F, -75.0F));
      at(keys, 20.5F, step(true, 0.6F).left(-65.0F, 20.0F, -38.0F, -70.0F));
      at(keys, 20.75F, low);
      at(keys, 21.0F, diagonal(false));
      at(keys, 21.6F, diagonal(false));
      at(keys, 22.0F, low.copy().upper(20.0F, -10.0F, 10.0F, -10.0F, 8.0F, -8.0F));
      at(keys, 22.5F, diagonal(true).shift(1.8F, 0.0F, 0.8F));
      at(keys, 23.0F, diagonal(true).shift(1.8F, 0.0F, 0.0F));
      at(keys, 23.75F, cross.copy().upper(12.0F, 20.0F, 0.0F, -8.0F, -15.0F, 0.0F));
      at(keys, 24.0F, throwOut.copy().right(-160.0F, -10.0F, 28.0F, -25.0F).left(-145.0F, 10.0F, -36.0F, -30.0F).shift(0.0F, 0.0F, 1.5F));
      at(keys, 24.5F, low.copy().right(-15.0F, -15.0F, 50.0F, -115.0F).left(-15.0F, 15.0F, -50.0F, -115.0F));
      at(keys, 25.0F, diagonal(false).legs(-58.0F, 14.0F, 75.0F, -12.0F, -15.0F, 22.0F));
      at(keys, 25.5F, diagonal(true).legs(-12.0F, 15.0F, 22.0F, -58.0F, -14.0F, 75.0F));
      at(keys, 26.0F, cross.copy().upper(18.0F, -18.0F, -12.0F, -8.0F, 8.0F, 10.0F));
      at(keys, 26.75F, low.copy().upper(25.0F, 18.0F, 12.0F, -15.0F, -8.0F, -10.0F));
      at(keys, 27.0F, throwOut.copy().right(-80.0F, 0.0F, 100.0F, -5.0F).left(-80.0F, 0.0F, -100.0F, -5.0F));
      at(keys, 27.5F, point.copy().shift(-1.0F, 0.0F, 0.0F));
      at(keys, 28.0F, cross);
      at(keys, 28.65F, cross);
      Pose freeze = point.copy().left(-145.0F, 10.0F, -32.0F, -18.0F).upper(-8.0F, -25.0F, -16.0F, 5.0F, 20.0F, 12.0F);
      at(keys, 29.0F, freeze);
      at(keys, 29.8F, freeze);
      at(keys, 30.0F, freeze.copy().upper(-3.0F, -25.0F, -12.0F, -9.0F, 20.0F, 12.0F));
      at(keys, 30.5F, freeze);
      at(keys, 32.0F, freeze);
      at(keys, 32.75F, low);
      at(keys, 33.0F, throwOut.copy().right(-20.0F, 0.0F, 55.0F, -60.0F).left(-20.0F, 0.0F, -55.0F, -60.0F).upper(-16.0F, 0.0F, 0.0F, 8.0F, 0.0F, 0.0F));
      at(keys, 34.0F, ready.copy().right(-40.0F, -20.0F, 35.0F, -90.0F).left(-40.0F, 20.0F, -35.0F, -90.0F).upper(6.0F, 0.0F, -8.0F, -18.0F, 0.0F, 8.0F));
      at(keys, 35.0F, low.copy().upper(28.0F, 0.0F, 0.0F, -12.0F, 0.0F, 0.0F));
      at(keys, 36.0F, ready.copy().upper(-8.0F, 12.0F, 10.0F, 8.0F, -10.0F, -8.0F).shift(1.2F, 0.7F, 0.0F));
      at(keys, 37.0F, throwOut.copy().right(-25.0F, 0.0F, 115.0F, -75.0F).left(-10.0F, 0.0F, -70.0F, -8.0F).upper(4.0F, -10.0F, -12.0F, -5.0F, -20.0F, 8.0F));
      at(keys, 37.75F, throwOut.copy().right(-20.0F, 0.0F, 85.0F, -20.0F).left(-20.0F, 0.0F, -85.0F, -30.0F).upper(-10.0F, 0.0F, 0.0F, 6.0F, 0.0F, 0.0F));
      at(keys, 38.5F, throwOut.copy().right(-10.0F, 0.0F, 70.0F, -8.0F).left(-25.0F, 0.0F, -115.0F, -75.0F).upper(4.0F, 10.0F, 12.0F, -5.0F, 20.0F, -8.0F));
      at(keys, 39.5F, low.copy().upper(23.0F, 18.0F, 12.0F, -10.0F, -12.0F, -8.0F));
      at(keys, 40.0F, point.copy().left(-80.0F, 20.0F, -45.0F, -10.0F).right(-15.0F, 0.0F, 35.0F, -85.0F));
      at(keys, 40.75F, low);
      Pose robot = cross.copy().right(-95.0F, -15.0F, 45.0F, -85.0F).left(-15.0F, 20.0F, -65.0F, -90.0F).upper(10.0F, 22.0F, 10.0F, -8.0F, -28.0F, -8.0F);
      at(keys, 41.0F, robot);
      at(keys, 42.25F, robot);
      at(keys, 42.75F, robot.copy().right(-20.0F, -20.0F, 65.0F, -90.0F).left(-95.0F, 15.0F, -45.0F, -85.0F).upper(10.0F, -22.0F, -10.0F, -8.0F, 28.0F, 8.0F));
      at(keys, 43.75F, robot.copy().right(-20.0F, -20.0F, 65.0F, -90.0F).left(-95.0F, 15.0F, -45.0F, -85.0F).upper(10.0F, -22.0F, -10.0F, -8.0F, 28.0F, 8.0F));
      at(keys, 44.25F, cross.copy().upper(20.0F, 0.0F, 0.0F, -18.0F, 0.0F, 0.0F));
      at(keys, 45.5F, cross.copy().upper(20.0F, 0.0F, 0.0F, -18.0F, 0.0F, 0.0F));
      at(keys, 45.75F, low);
      at(keys, 46.0F, step(false, 1.3F).right(-90.0F, -15.0F, 20.0F, -70.0F).left(30.0F, 0.0F, -25.0F, -30.0F));
      at(keys, 46.5F, low.copy().shift(-1.0F, 0.0F, 0.5F));
      at(keys, 47.0F, step(true, 1.2F).right(30.0F, 0.0F, 25.0F, -30.0F).left(-90.0F, 15.0F, -20.0F, -70.0F));
      at(keys, 47.5F, low.copy().shift(1.0F, 0.0F, 0.5F));
      at(keys, 48.0F, step(false, 1.1F).right(-110.0F, -15.0F, 38.0F, -30.0F));
      at(keys, 48.5F, step(true, 0.65F).left(-100.0F, 15.0F, -38.0F, -30.0F));
      at(keys, 49.0F, step(false, 0.75F).right(-60.0F, 0.0F, 65.0F, -85.0F));
      at(keys, 49.5F, step(true, 0.75F).left(-60.0F, 0.0F, -65.0F, -85.0F));
      at(keys, 50.0F, diagonal(false).shift(-2.0F, -0.5F, 0.8F));
      at(keys, 50.75F, low.copy().shift(-0.8F, 0.0F, 0.0F));
      at(keys, 51.0F, diagonal(true).shift(2.0F, -0.5F, 0.9F));
      at(keys, 51.5F, cross.copy().shift(0.8F, 0.0F, 0.4F));
      at(keys, 52.0F, point.copy().legs(-52.0F, 12.0F, 68.0F, -12.0F, -10.0F, 18.0F));
      at(keys, 52.75F, low);
      at(keys, 53.0F, cross.copy().upper(15.0F, 24.0F, 8.0F, -10.0F, -15.0F, -6.0F));
      at(keys, 53.5F, throwOut.copy().legs(-62.0F, 28.0F, 15.0F, -14.0F, -14.0F, 24.0F).shift(-1.7F, 0.0F, 0.5F));
      at(keys, 54.0F, low.copy().upper(22.0F, -16.0F, -12.0F, -12.0F, 10.0F, 8.0F));
      at(keys, 54.5F, point.copy().left(-105.0F, 22.0F, -30.0F, -12.0F).right(-20.0F, -5.0F, 42.0F, -80.0F));
      at(keys, 55.0F, throwOut.copy().legs(-14.0F, 14.0F, 24.0F, -60.0F, -28.0F, 15.0F).shift(1.7F, 0.0F, 0.5F));
      at(keys, 55.75F, low);
      at(keys, 56.0F, cross.copy().shift(0.0F, 0.0F, 0.6F));
      at(keys, 56.5F, throwOut.copy().right(-145.0F, -15.0F, 48.0F, -20.0F).left(-35.0F, 10.0F, -75.0F, -40.0F));
      at(keys, 57.0F, diagonal(true).upper(-10.0F, 22.0F, 12.0F, 6.0F, -16.0F, -8.0F));
      at(keys, 57.5F, diagonal(false).upper(-10.0F, -22.0F, -12.0F, 6.0F, 16.0F, 8.0F));
      at(keys, 58.0F, point.copy().shift(-1.5F, 0.0F, 0.0F));
      at(keys, 59.0F, point.copy().shift(-1.5F, 0.0F, 0.0F));
      at(keys, 59.5F, cross);
      at(keys, 60.0F, throwOut.copy().shift(0.0F, 0.0F, 1.7F));
      at(keys, 60.75F, low.copy().upper(20.0F, -25.0F, -5.0F, -10.0F, -25.0F, 5.0F));
      at(keys, 61.0F, step(false, 0.65F).right(-45.0F, 0.0F, 45.0F, -95.0F).left(-45.0F, 0.0F, -45.0F, -95.0F).turn(0.0F));
      at(keys, 62.0F, step(true, 0.65F).right(-45.0F, 0.0F, 32.0F, -105.0F).left(-45.0F, 0.0F, -32.0F, -105.0F).turn(85.0F));
      at(keys, 63.0F, step(false, 0.6F).right(-40.0F, 0.0F, 28.0F, -110.0F).left(-40.0F, 0.0F, -28.0F, -110.0F).turn(180.0F));
      at(keys, 64.0F, step(true, 0.65F).right(-45.0F, 0.0F, 48.0F, -70.0F).left(-45.0F, 0.0F, -48.0F, -70.0F).turn(280.0F));
      at(keys, 65.0F, throwOut.copy().shift(0.0F, 0.0F, 0.5F).turn(360.0F));
      at(keys, 65.5F, low.copy().turn(360.0F));
      at(keys, 66.0F, diagonal(false).turn(360.0F));
      at(keys, 66.5F, diagonal(true).turn(360.0F));
      at(keys, 67.0F, cross.copy().turn(360.0F));
      at(keys, 67.75F, cross.copy().turn(360.0F));
      at(keys, 68.0F, throwOut.copy().shift(0.0F, 0.0F, 2.0F).turn(360.0F));
      at(keys, 68.75F, low.copy().turn(360.0F));
      at(keys, 69.0F, cross.copy().turn(360.0F));
      at(keys, 69.5F, throwOut.copy().turn(360.0F));
      at(keys, 70.0F, point.copy().left(-25.0F, 0.0F, -70.0F, -80.0F).turn(360.0F));
      at(keys, 71.25F, point.copy().left(-25.0F, 0.0F, -70.0F, -80.0F).turn(360.0F));
      at(keys, 72.2F, ready.copy().turn(360.0F));
      return (Key[])keys.toArray((x$0) -> new Key[x$0]);
   }

   private static Pose step(boolean left, float size) {
      float side = left ? 1.0F : -1.0F;
      return (new Pose()).legs(left ? -12.0F : -58.0F * size, 12.0F, left ? 24.0F : 68.0F * size, left ? -58.0F * size : -12.0F, -12.0F, left ? 68.0F * size : 24.0F).right(left ? -65.0F : 18.0F, -10.0F, 28.0F, -55.0F).left(left ? 18.0F : -65.0F, 10.0F, -28.0F, -55.0F).upper(9.0F, -12.0F * side, 8.0F * side, -6.0F, 8.0F * side, -6.0F * side).shift(side * 1.3F, 0.0F, 0.35F);
   }

   private static Pose diagonal(boolean left) {
      float side = left ? 1.0F : -1.0F;
      return (new Pose()).right(left ? -18.0F : -148.0F, -12.0F, left ? 38.0F : 32.0F, left ? -95.0F : -12.0F).left(left ? -148.0F : -18.0F, 12.0F, left ? -32.0F : -38.0F, left ? -12.0F : -95.0F).legs(-22.0F, 22.0F, 35.0F, -22.0F, -22.0F, 35.0F).upper(-6.0F, 18.0F * side, 15.0F * side, 4.0F, -10.0F * side, -10.0F * side).shift(side * 1.7F, 0.0F, 0.0F);
   }

   private static void at(List<Key> keys, float beat, Pose pose) {
      float seconds = secondsAtBeat(beat);
      if (!keys.isEmpty() && seconds <= ((Key)keys.getLast()).seconds) {
         throw new IllegalArgumentException("Wizox key order");
      } else {
         keys.add(new Key(seconds, (float[])pose.values.clone()));
      }
   }

   private static float secondsAtBeat(float beat) {
      int i;
      for(i = 0; i < BEATS.length - 2 && beat > BEATS[i + 1][0]; ++i) {
      }

      float[] a = BEATS[i];
      float[] b = BEATS[i + 1];
      return a[1] + (b[1] - a[1]) * (beat - a[0]) / (b[0] - a[0]);
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      if (Float.isFinite(seconds) && Float.isFinite(mix) && !(mix <= 0.0F)) {
         float k = Math.clamp(mix, 0.0F, 1.0F);
         float t = Math.clamp(seconds, 0.0F, 32.0F);
         int lo = 0;
         int hi = KEYS.length - 1;

         while(hi - lo > 1) {
            int mid = hi + lo >>> 1;
            if (KEYS[mid].seconds <= t) {
               lo = mid;
            } else {
               hi = mid;
            }
         }

         Key a = KEYS[lo];
         Key b = KEYS[hi];
         float u = Math.clamp((t - a.seconds) / (b.seconds - a.seconds), 0.0F, 1.0F);
         u = u * u * (3.0F - 2.0F * u);
         rotate(m.rightArm, a, b, u, 0, k);
         rotate(m.leftArm, a, b, u, 3, k);
         rotate(m.body, a, b, u, 6, k);
         rotate(m.head, a, b, u, 9, k);
         rotate(m.rightLeg, a, b, u, 12, k);
         rotate(m.leftLeg, a, b, u, 15, k);
         float re = value(a, b, u, 18) * ((float)Math.PI / 180F) * k;
         float le = value(a, b, u, 19) * ((float)Math.PI / 180F) * k;
         float rk = value(a, b, u, 20) * ((float)Math.PI / 180F) * k;
         float lk = value(a, b, u, 21) * ((float)Math.PI / 180F) * k;
         ArticulatedEmoteRig.bend(m, re, le, rk, lk);
         float rx = value(a, b, u, 6) * ((float)Math.PI / 180F) * k;
         float ry = value(a, b, u, 7) * ((float)Math.PI / 180F) * k;
         float rz = value(a, b, u, 8) * ((float)Math.PI / 180F) * k;
         followTorso(m.body, rx, ry, rz);
         followTorso(m.head, rx, ry, rz);
         followTorso(m.rightArm, rx, ry, rz);
         followTorso(m.leftArm, rx, ry, rz);
         ModelPart var10000 = m.root();
         var10000.x += value(a, b, u, 22) * k;
         var10000 = m.root();
         var10000.z += value(a, b, u, 23) * k;
         float yaw = value(a, b, u, 25);
         if (t >= secondsAtBeat(65.0F)) {
            yaw -= 360.0F;
         }

         var10000 = m.root();
         var10000.yRot += yaw * ((float)Math.PI / 180F) * k;
         float bottom = Math.max(footBottom(m.rightLeg, rk), footBottom(m.leftLeg, lk));
         var10000 = m.root();
         var10000.y += 24.0F - bottom - value(a, b, u, 24) * k;
      }
   }

   private static void rotate(ModelPart part, Key a, Key b, float u, int c, float k) {
      part.xRot += (value(a, b, u, c) * ((float)Math.PI / 180F) - part.xRot) * k;
      part.yRot += (value(a, b, u, c + 1) * ((float)Math.PI / 180F) - part.yRot) * k;
      part.zRot += (value(a, b, u, c + 2) * ((float)Math.PI / 180F) - part.zRot) * k;
   }

   private static float value(Key a, Key b, float u, int c) {
      return a.pose[c] + (b.pose[c] - a.pose[c]) * u;
   }

   private static void followTorso(ModelPart part, float rx, float ry, float rz) {
      float x = part.x;
      float y = part.y - 12.0F;
      float z = part.z;
      float y1 = y * cos(rx) - z * sin(rx);
      float z1 = y * sin(rx) + z * cos(rx);
      float x2 = x * cos(ry) + z1 * sin(ry);
      part.x = x2 * cos(rz) - y1 * sin(rz);
      part.y = 12.0F + x2 * sin(rz) + y1 * cos(rz);
      part.z = -x * sin(ry) + z1 * cos(ry);
   }

   private static float footBottom(ModelPart leg, float knee) {
      float bottom = -Float.MAX_VALUE;

      for(int corner = 0; corner < 8; ++corner) {
         float x = (corner & 1) == 0 ? -2.0F : 2.0F;
         float y = (corner & 2) == 0 ? 0.0F : 6.0F;
         float z = (corner & 4) == 0 ? -2.0F : 2.0F;
         float bentY = 6.0F + y * cos(knee) - z * sin(knee);
         float bentZ = y * sin(knee) + z * cos(knee);
         float y1 = bentY * cos(leg.xRot) - bentZ * sin(leg.xRot);
         float z1 = bentY * sin(leg.xRot) + bentZ * cos(leg.xRot);
         float x2 = x * cos(leg.yRot) + z1 * sin(leg.yRot);
         bottom = Math.max(bottom, leg.y + x2 * sin(leg.zRot) + y1 * cos(leg.zRot));
      }

      return bottom;
   }

   private static float sin(float x) {
      return (float)Math.sin((double)x);
   }

   private static float cos(float x) {
      return (float)Math.cos((double)x);
   }

   private static record Key(float seconds, float[] pose) {
   }

   private static final class Pose {
      final float[] values;

      Pose() {
         this.values = new float[26];
         this.right(-12.0F, 0.0F, 12.0F, -30.0F);
         this.left(-12.0F, 0.0F, -12.0F, -30.0F);
         this.upper(5.0F, 0.0F, 0.0F, -5.0F, 0.0F, 0.0F);
         this.legs(-8.0F, 6.0F, 16.0F, -8.0F, -6.0F, 16.0F);
      }

      private Pose(float[] source) {
         this.values = source.clone();
      }

      Pose copy() {
         return new Pose(this.values);
      }

      Pose right(float x, float y, float z, float elbow) {
         this.set(0, x, y, z);
         this.values[18] = elbow;
         return this;
      }

      Pose left(float x, float y, float z, float elbow) {
         this.set(3, x, y, z);
         this.values[19] = elbow;
         return this;
      }

      Pose upper(float x, float y, float z, float hx, float hy, float hz) {
         this.set(6, x, y, z);
         this.set(9, hx, hy, hz);
         return this;
      }

      Pose legs(float rx, float rz, float rk, float lx, float lz, float lk) {
         this.set(12, rx, -4.0F, rz);
         this.set(15, lx, 4.0F, lz);
         this.values[20] = rk;
         this.values[21] = lk;
         return this;
      }

      Pose shift(float x, float z, float lift) {
         this.set(22, x, z, lift);
         return this;
      }

      Pose turn(float yaw) {
         this.values[25] = yaw;
         return this;
      }

      void set(int i, float a, float b, float c) {
         this.values[i] = a;
         this.values[i + 1] = b;
         this.values[i + 2] = c;
      }
   }
}
