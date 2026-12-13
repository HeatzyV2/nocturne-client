package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public final class FarexAnimation {
   public static final float BPM = 128.4F;
   public static final float BEAT_OFFSET_SECONDS = 0.26F;
   public static final long DURATION_MILLIS = 13200L;
   private static final float RAD = ((float)Math.PI / 180F);
   private static final Track RIGHT_ARM = FarexAnimation.Track.of(4, "-.56 -10 0 12 -18\n0 -30 -10 30 -55\n.45 -20 -5 18 -35\n1 -78 -28 12 -60\n1.25 -78 -28 12 -60\n1.65 -32 -12 30 -85\n2 -28 -8 58 -90\n2.28 -28 -8 58 -90\n2.75 -18 -5 24 -40\n3 -62 -35 -12 -95\n3.55 -65 -25 2 -70\n4 -100 -12 8 -12\n4.20 -100 -12 8 -12\n4.75 -52 -12 32 -110\n5 -30 -5 54 -125\n5.18 -30 -5 54 -125\n5.55 -82 -22 5 -25\n6 -35 -5 42 -115\n6.22 -35 -5 42 -115\n6.5 -52 -35 -12 -100\n7 -28 0 78 -80\n7.6 -28 0 78 -80\n8 -32 10 45 -60\n8.5 -80 -35 -8 -95\n9 -110 -12 18 -65\n9.5 -60 5 70 -35\n10 -15 12 45 -35\n10.5 -65 -35 -8 -100\n11 -95 -5 18 -80\n11.5 -38 10 65 -35\n12 -145 0 28 -40\n12.25 -150 0 22 -30\n12.75 -75 0 82 -28\n13 -25 0 65 -65\n13.35 -25 0 65 -65\n13.5 -58 -18 28 -105\n13.75 -20 0 70 -70\n14 -58 -18 28 -105\n14.18 -58 -18 28 -105\n14.5 -22 0 70 -65\n15 -50 -30 -8 -95\n15.5 -50 -30 -8 -95\n16 -42 -22 -10 -40\n16.65 -18 15 35 -25\n17 -60 -25 -8 -80\n17.5 -90 -20 10 -65\n18 -130 -5 30 -35\n18.6 -110 0 55 -20\n19 -30 8 65 -65\n19.6 -40 -15 30 -80\n20 -102 -10 10 -10\n20.18 -102 -10 10 -10\n20.5 -25 0 65 -120\n20.75 -25 0 65 -120\n21 -148 0 38 -15\n21.2 -148 0 38 -15\n21.5 -55 -25 -8 -105\n22 -65 -30 -12 -100\n22.25 -135 -8 48 -20\n22.5 -65 -30 -12 -100\n23 -25 0 85 -35\n23.4 -25 0 85 -35\n24 -70 -25 -8 -110\n24.5 -65 -20 4 -110\n25 -60 -15 8 -100\n25.5 -72 -5 20 -65\n26 -115 -12 38 -10\n26.35 -115 -12 38 -10\n27 -82 -12 20 -15\n27.7 -82 -12 20 -15\n");
   private static final Track LEFT_ARM = FarexAnimation.Track.of(4, "-.56 -10 0 -12 -18\n0 -15 5 -22 -25\n.5 -48 15 -28 -65\n1 -28 8 -42 -95\n1.4 -28 8 -42 -95\n2 -65 30 10 -90\n2.25 -65 30 10 -90\n2.75 -35 5 -30 -50\n3 -20 -10 -62 -65\n3.55 -62 20 -8 -55\n4 -95 12 -8 -18\n4.2 -95 12 -8 -18\n4.75 -62 8 -28 -90\n5 -35 5 -48 -115\n5.18 -35 5 -48 -115\n5.55 -78 18 -6 -30\n6 -28 -5 -55 -125\n6.22 -28 -5 -55 -125\n6.5 -90 5 -30 -65\n7 -125 0 -30 -25\n7.6 -125 0 -30 -25\n8 -70 25 5 -100\n8.5 -35 -10 -65 -35\n9 -20 -10 -50 -30\n9.5 -68 30 10 -95\n10 -112 8 -24 -70\n10.5 -58 -5 -70 -35\n11 -20 -10 -42 -35\n11.5 -65 25 5 -85\n12 -60 0 -78 -35\n12.5 -148 0 -25 -30\n13 -95 0 -65 -20\n13.35 -95 0 -65 -20\n13.5 -25 0 -70 -60\n13.75 -55 18 -28 -105\n14 -20 0 -70 -70\n14.18 -20 0 -70 -70\n14.5 -55 18 -28 -105\n15 -35 10 -45 -105\n15.5 -35 10 -45 -105\n16 -45 22 10 -35\n16.65 -15 -15 -35 -25\n17 -42 20 5 -60\n17.5 -65 20 -10 -80\n18 -95 15 -20 -60\n18.6 -138 0 -35 -25\n19 -90 -5 -70 -30\n19.6 -45 15 -25 -75\n20 -98 10 -10 -10\n20.18 -98 10 -10 -10\n20.5 -35 0 -55 -120\n20.75 -35 0 -55 -120\n21 -52 28 5 -100\n21.2 -52 28 5 -100\n21.5 -150 0 -35 -15\n21.7 -150 0 -35 -15\n22 -50 25 8 -100\n22.25 -50 25 8 -100\n22.5 -138 5 -48 -20\n23 -25 0 -85 -35\n23.4 -25 0 -85 -35\n24 -70 25 8 -110\n24.5 -65 20 -4 -110\n25 -60 15 -8 -100\n25.5 -30 10 -55 -80\n26 -22 5 -62 -95\n26.35 -22 5 -62 -95\n27 -18 10 -42 -100\n27.7 -18 10 -42 -100\n");
   private static final Track UPPER = FarexAnimation.Track.of(6, "-.56 0 0 0 0 0 0\n0 4 -8 -5 -8 12 4\n.5 1 0 3 -3 -5 -3\n1 -4 12 7 -8 -18 -6\n1.25 -4 12 7 -8 -18 -6\n2 6 -15 -9 3 20 7\n2.25 6 -15 -9 3 20 7\n3 -2 18 7 -10 -22 -5\n3.5 8 0 0 0 0 0\n4 16 -6 -3 -3 8 0\n4.2 16 -6 -3 -3 8 0\n5 -12 12 6 -14 -15 -5\n5.18 -12 12 6 -14 -15 -5\n5.55 12 -8 -4 0 10 2\n6 -10 -14 -7 -12 18 5\n6.22 -10 -14 -7 -12 18 5\n7 -6 15 12 -9 -24 -10\n7.6 -6 15 12 -9 -24 -10\n8 6 10 7 -4 -15 -5\n9 3 -15 -9 -8 18 5\n10 8 14 9 -4 -18 -6\n11 3 -12 -8 -8 16 5\n12 -5 -12 -8 -18 18 6\n12.5 -8 6 2 -20 -8 -2\n13 2 16 9 -5 -20 -7\n13.35 2 16 9 -5 -20 -7\n13.5 8 -12 -7 0 15 5\n13.75 -6 12 7 -10 -16 -5\n14 8 -12 -7 0 15 5\n14.18 8 -12 -7 0 15 5\n14.5 -6 12 7 -10 -16 -5\n15 -5 0 0 -10 20 -8\n15.5 -5 0 0 -10 20 -8\n16 26 -12 -10 8 18 6\n16.65 20 12 10 4 -18 -6\n17 30 16 8 12 -20 -6\n17.5 12 5 2 -3 -8 -2\n18 -14 -10 -6 -18 14 4\n18.6 -8 -16 -10 -12 20 7\n19 5 12 8 -5 -16 -6\n19.6 10 0 0 0 0 0\n20 20 -5 -4 2 8 0\n20.18 20 -5 -4 2 8 0\n20.5 -15 12 8 -15 -18 -6\n20.75 -15 12 8 -15 -18 -6\n21 -6 -18 -12 -12 25 8\n21.2 -6 -18 -12 -12 25 8\n21.5 -6 18 12 -12 -25 -8\n21.7 -6 18 12 -12 -25 -8\n22 12 0 0 0 0 0\n22.25 -5 -16 -10 -10 20 7\n22.5 -5 16 10 -10 -20 -7\n23 -10 0 0 -16 0 0\n23.4 -10 0 0 -16 0 0\n24 8 -18 -5 -6 35 2\n24.5 3 8 3 -8 25 -2\n25 0 8 3 -8 20 -2\n25.5 6 4 0 -8 10 0\n26 -5 -12 -9 -12 20 6\n26.35 -5 -12 -9 -12 20 6\n27 -3 -8 -6 -8 15 4\n27.7 -3 -8 -6 -8 15 4\n");
   private static final Track FEET = FarexAnimation.Track.of(13, "-.56 0 0 0 0 0  0 0 0 0 0  0 0 0\n0 -8 -8 8 20 0  -5 8 -8 15 0  0 0 0\n.5 -18 12 6 28 1.5  0 -8 -4 12 0  1 0 .2\n1 0 -12 12 15 0  -10 12 -12 25 0  2 0 0\n1.3 0 -12 12 15 0  -10 12 -12 25 0  2 0 0\n2 -12 -12 10 28 0  0 12 -10 15 0  -2 0 0\n2.3 -12 -12 10 28 0  0 12 -10 15 0  -2 0 0\n3 0 -10 10 12 0  -22 10 -6 35 2  1 0 .2\n3.5 -12 -10 12 30 0  -12 10 -12 30 0  0 -1 0\n4 -12 -15 14 30 0  -4 12 -12 18 0  0 -1.8 0\n4.2 -12 -15 14 30 0  -4 12 -12 18 0  0 -1.8 0\n5 -2 -15 14 18 0  -24 8 -8 38 2.5  1 1.2 0\n5.18 -2 -15 14 18 0  -24 8 -8 38 2.5  1 1.2 0\n5.55 -15 -12 12 32 0  -10 12 -12 24 0  0 -1 0\n6 -28 -8 8 42 2.8  0 15 -14 18 0  -1 1.3 0\n6.22 -28 -8 8 42 2.8  0 15 -14 18 0  -1 1.3 0\n7 -2 -18 16 18 0  -2 18 -16 18 0  -1 .3 0\n7.6 -2 -18 16 18 0  -2 18 -16 18 0  -1 .3 0\n8 -18 18 6 30 1.8  0 -12 -6 15 0  2 0 .15\n8.5 10 -18 8 12 0  -6 15 -8 18 0  2.5 -.8 0\n9 0 10 6 15 0  -28 -15 -4 45 2.6  1.2 0 .3\n9.5 -6 -15 8 18 0  12 18 -8 12 0  -1.2 .8 0\n10 -32 15 4 48 2.5  0 -10 -6 15 0  -2 0 .4\n10.5 12 -18 8 12 0  -8 15 -8 20 0  -2 -.8 0\n11 0 12 6 15 0  -20 -15 -6 32 1.7  -.8 0 .15\n11.5 -5 -12 8 18 0  8 18 -8 10 0  .8 .5 0\n12 -10 -15 14 25 0  -10 15 -14 25 0  0 0 0\n12.5 -2 -10 8 10 0  -26 10 -4 40 2  1 0 .3\n13 -12 -15 14 28 0  -8 15 -14 20 0  2 0 0\n13.35 -12 -15 14 28 0  -8 15 -14 20 0  2 0 0\n13.5 -16 -12 12 35 0  -5 12 -12 16 0  -1 0 0\n13.75 -5 -12 12 16 0  -16 12 -12 35 0  1 0 0\n14 -16 -12 12 35 0  -5 12 -12 16 0  -1 0 0\n14.18 -16 -12 12 35 0  -5 12 -12 16 0  -1 0 0\n14.5 -5 -12 12 16 0  -16 12 -12 35 0  1 0 0\n15 -2 -5 4 10 0  -35 8 -4 55 3.5  0 0 0\n15.5 -2 -5 4 10 0  -35 8 -4 55 3.5  0 0 0\n16 -32 -18 22 70 0  -25 18 -22 60 0  -2 0 0\n16.65 -24 -18 22 58 0  -34 18 -22 72 0  2 0 0\n17 -28 -18 20 65 0  -28 18 -20 65 0  1 -1 0\n17.5 -18 -15 16 42 0  -18 15 -16 42 0  0 0 0\n18 -3 -12 12 15 0  -3 12 -12 15 0  -1 1 0\n18.6 -5 -10 10 15 0  -20 12 -6 30 1.5  -2 0 .2\n19 -24 -10 8 38 2  0 15 -10 15 0  1 0 0\n19.6 -12 -12 12 28 0  -12 12 -12 28 0  0 -.5 0\n20 -15 -18 18 36 0  -5 15 -14 20 0  0 -2 0\n20.18 -15 -18 18 36 0  -5 15 -14 20 0  0 -2 0\n20.5 0 -15 16 15 0  -40 8 -6 60 4  1 1.5 .25\n20.75 0 -15 16 15 0  -40 8 -6 60 4  1 1.5 .25\n21 -5 -18 18 16 0  -12 18 -18 30 0  -2 0 0\n21.2 -5 -18 18 16 0  -12 18 -18 30 0  -2 0 0\n21.5 -12 -18 18 30 0  -5 18 -18 16 0  2 0 0\n21.7 -12 -18 18 30 0  -5 18 -18 16 0  2 0 0\n22 -20 -12 12 45 0  -20 12 -12 45 0  0 0 0\n22.25 -8 -18 18 20 0  -20 18 -14 38 1  -1 0 .1\n22.5 -22 -18 14 40 1  -8 18 -18 20 0  1 0 .1\n23 -4 -20 20 18 0  -4 20 -20 18 0  0 0 0\n23.4 -4 -20 20 18 0  -4 20 -20 18 0  0 0 0\n24 -14 12 5 32 0  -10 -12 -5 25 0  0 0 0\n24.5 -28 -10 3 42 2.5  0 8 -3 12 0  0 0 .3\n25 0 -8 3 12 0  -28 10 -3 42 2.5  0 0 .3\n25.5 -15 -12 10 30 0  -15 12 -10 30 0  0 0 0\n26 -4 -18 18 15 0  -12 18 -14 28 0  -1 0 0\n26.35 -4 -18 18 15 0  -12 18 -14 28 0  -1 0 0\n27 -3 -12 12 14 0  -3 12 -12 14 0  0 0 0\n27.7 -3 -12 12 14 0  -3 12 -12 14 0  0 0 0\n");
   private static final Track TURN = FarexAnimation.Track.of(1, "-.56 0\n23.4 0\n24 -25\n24.5 75\n25 220\n25.5 345\n26 360\n27.7 360\n");

   private FarexAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      if (Float.isFinite(seconds) && Float.isFinite(mix) && !(mix <= 0.0F)) {
         float k = Math.clamp(mix, 0.0F, 1.0F);
         float b = (Math.clamp(seconds, 0.0F, 13.2F) - 0.26F) * 128.4F / 60.0F;
         rotate(m.rightArm, RIGHT_ARM, 0, b, k);
         rotate(m.leftArm, LEFT_ARM, 0, b, k);
         rotate(m.body, UPPER, 0, b, k);
         rotate(m.head, UPPER, 3, b, k);
         rotate(m.rightLeg, FEET, 0, b, k);
         rotate(m.leftLeg, FEET, 5, b, k);
         float re = bend(m.rightArm, RIGHT_ARM.at(b, 3), k, true);
         float le = bend(m.leftArm, LEFT_ARM.at(b, 3), k, true);
         float rk = bend(m.rightLeg, FEET.at(b, 3), k, false);
         float lk = bend(m.leftLeg, FEET.at(b, 8), k, false);
         ArticulatedEmoteRig.bend(m, re, le, rk, lk);
         ModelPart var10000 = m.rightLeg;
         var10000.y -= FEET.at(b, 4) * k;
         var10000 = m.leftLeg;
         var10000.y -= FEET.at(b, 9) * k;
         float rx = m.body.xRot;
         float ry = m.body.yRot;
         float rz = m.body.zRot;
         followTorso(m.body, rx, ry, rz);
         followTorso(m.head, rx, ry, rz);
         followTorso(m.rightArm, rx, ry, rz);
         followTorso(m.leftArm, rx, ry, rz);
         ModelPart root = m.root();
         root.x += FEET.at(b, 10) * k;
         root.z += FEET.at(b, 11) * k;
         float turn = TURN.at(b, 0);
         root.yRot += (b >= 26.0F ? turn - 360.0F : turn) * ((float)Math.PI / 180F) * k;
         float floor = Math.max(footBottom(m.rightLeg, rk), footBottom(m.leftLeg, lk));
         root.y += 24.0F - floor - FEET.at(b, 12) * k;
      }
   }

   private static void rotate(ModelPart part, Track track, int c, float beat, float k) {
      part.xRot += (track.at(beat, c) * ((float)Math.PI / 180F) - part.xRot) * k;
      part.yRot += (track.at(beat, c + 1) * ((float)Math.PI / 180F) - part.yRot) * k;
      part.zRot += (track.at(beat, c + 2) * ((float)Math.PI / 180F) - part.zRot) * k;
   }

   private static float bend(ModelPart part, float degrees, float k, boolean arm) {
      float angle = degrees * ((float)Math.PI / 180F) * k;
      part.xRot -= (float)Math.atan2((double)(6.0F * sin(angle)), (double)((float)(arm ? 4 : 6) + 6.0F * cos(angle)));
      return angle;
   }

   private static void followTorso(ModelPart part, float rx, float ry, float rz) {
      float x = part.x;
      float y = part.y - 12.0F;
      float z = part.z;
      float y1 = y * cos(rx) - z * sin(rx);
      float z1 = y * sin(rx) + z * cos(rx);
      float x2 = x * cos(ry) + z1 * sin(ry);
      float z2 = -x * sin(ry) + z1 * cos(ry);
      part.x = x2 * cos(rz) - y1 * sin(rz);
      part.y = 12.0F + x2 * sin(rz) + y1 * cos(rz);
      part.z = z2;
   }

   private static float footBottom(ModelPart leg, float knee) {
      float low = -Float.MAX_VALUE;

      for(int corner = 0; corner < 8; ++corner) {
         float x = (corner & 1) == 0 ? -2.0F : 2.0F;
         float y = (corner & 2) == 0 ? 0.0F : 6.0F;
         float z = (corner & 4) == 0 ? -2.0F : 2.0F;
         float bentY = y * cos(knee) - z * sin(knee);
         z = y * sin(knee) + z * cos(knee);
         y = 6.0F + bentY;
         float y1 = y * cos(leg.xRot) - z * sin(leg.xRot);
         float z1 = y * sin(leg.xRot) + z * cos(leg.xRot);
         float x2 = x * cos(leg.yRot) + z1 * sin(leg.yRot);
         low = Math.max(low, leg.y + x2 * sin(leg.zRot) + y1 * cos(leg.zRot));
      }

      return low;
   }

   private static float sin(float a) {
      return (float)Math.sin((double)a);
   }

   private static float cos(float a) {
      return (float)Math.cos((double)a);
   }

   private static final class Track {
      private final float[][] keys;
      private final float[][] slopes;

      private Track(float[][] keys) {
         this.keys = keys;
         this.slopes = new float[keys.length][keys[0].length];

         for(int i = 1; i < keys.length - 1; ++i) {
            float before = keys[i][0] - keys[i - 1][0];
            float after = keys[i + 1][0] - keys[i][0];

            for(int c = 1; c < keys[i].length; ++c) {
               float a = (keys[i][c] - keys[i - 1][c]) / before;
               float b = (keys[i + 1][c] - keys[i][c]) / after;
               if (!(a * b <= 0.0F)) {
                  float w1 = 2.0F * after + before;
                  float w2 = after + 2.0F * before;
                  this.slopes[i][c] = (w1 + w2) / (w1 / a + w2 / b);
               }
            }
         }

      }

      static Track of(int channels, String data) {
         String[] lines = data.strip().split("\\R");
         float[][] keys = new float[lines.length][channels + 1];

         for(int i = 0; i < lines.length; ++i) {
            String[] cells = lines[i].strip().split("\\s+");
            if (cells.length != channels + 1) {
               throw new IllegalArgumentException("Farex key width: " + lines[i]);
            }

            for(int c = 0; c < cells.length; ++c) {
               keys[i][c] = Float.parseFloat(cells[c]);
               if (!Float.isFinite(keys[i][c])) {
                  throw new IllegalArgumentException("Nonfinite Farex key");
               }
            }

            if (i > 0 && keys[i][0] <= keys[i - 1][0]) {
               throw new IllegalArgumentException("Unordered Farex keys");
            }
         }

         return new Track(keys);
      }

      float at(float t, int channel) {
         int c = channel + 1;
         int last = this.keys.length - 1;
         if (t <= this.keys[0][0]) {
            return this.keys[0][c];
         } else if (t >= this.keys[last][0]) {
            return this.keys[last][c];
         } else {
            int lo = 0;
            int hi = last;

            while(hi - lo > 1) {
               int mid = lo + hi >>> 1;
               if (this.keys[mid][0] <= t) {
                  lo = mid;
               } else {
                  hi = mid;
               }
            }

            float dt = this.keys[hi][0] - this.keys[lo][0];
            float u = (t - this.keys[lo][0]) / dt;
            float u2 = u * u;
            float u3 = u2 * u;
            return (2.0F * u3 - 3.0F * u2 + 1.0F) * this.keys[lo][c] + (u3 - 2.0F * u2 + u) * dt * this.slopes[lo][c] + (-2.0F * u3 + 3.0F * u2) * this.keys[hi][c] + (u3 - u2) * dt * this.slopes[hi][c];
         }
      }
   }
}
