package dev.nocturne.client.emote.dance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;

public final class LushLifeAnimation {
   public static final float BPM = 98.0F;
   public static final long DURATION_MILLIS = 14419L;
   private static final float RAD = ((float)Math.PI / 180F);
   private static final Track RIGHT_ARM = LushLifeAnimation.Track.of(3, "0.000 -8 0 20\n0.400 -5 0 16\n0.767 -12 -4 20\n1.100 -6 0 14\n1.433 -4 0 12\n1.800 -12 -5 20\n2.000 -22 -8 27\n2.200 -48 -15 35\n2.433 -22 -8 20\n2.700 -58 -15 30\n2.933 -43 -8 28\n3.100 -27 -12 25\n3.333 -42 -15 42\n3.533 -18 -5 28\n3.733 -4 0 10\n4.067 -10 -5 18\n4.333 -12 -8 21\n4.600 -24 -10 64\n4.800 -22 -8 70\n5.000 -26 -10 66\n5.233 -24 -8 71\n5.533 -18 -8 55\n5.767 -12 -4 29\n6.067 -5 0 13\n6.233 -15 -10 8\n6.400 -65 -45 -8\n6.567 -115 -10 15\n6.733 -35 -8 12\n6.933 -8 0 13\n7.167 -12 -4 9\n7.400 -10 0 14\n7.633 -45 -20 10\n7.767 -95 -12 12\n7.933 -74 -34 -8\n8.033 -72 -28 12\n8.200 -139 -6 24\n8.400 -153 0 20\n8.667 -151 0 19\n9.100 -150 -3 22\n9.400 -151 0 18\n9.767 -148 -4 22\n10.133 -145 -4 22\n10.367 -131 -5 26\n10.567 -48 -8 25\n10.733 -28 -8 22\n10.933 -48 -15 37\n11.167 -45 -12 35\n11.400 -65 -10 20\n11.600 -56 -4 17\n11.800 -34 -10 13\n12.033 -93 -33 -6\n12.200 -83 -36 -8\n12.433 -40 -25 -8\n12.667 -30 -15 5\n12.867 -56 -5 12\n13.033 -100 -8 15\n13.200 -76 -5 15\n13.400 -8 0 17\n13.733 -14 -5 23\n14.067 -9 -5 20\n14.167 -38 -15 15\n14.300 -116 -8 25\n14.419 -122 -5 25\n");
   private static final Track LEFT_ARM = LushLifeAnimation.Track.of(3, "0.000 -10 0 -23\n0.400 -5 0 -16\n0.767 -4 0 -12\n1.100 -8 3 -16\n1.433 -7 0 -15\n1.800 -16 5 -22\n2.033 -36 12 -26\n2.200 -62 18 -30\n2.433 -35 10 -20\n2.700 -60 18 -35\n2.933 -36 10 -34\n3.100 -28 8 -33\n3.333 -46 14 -42\n3.567 -38 8 -22\n3.767 -4 0 -10\n4.067 -7 0 -16\n4.300 -18 5 -16\n4.433 -65 38 8\n4.600 -140 8 -25\n4.767 -82 12 -65\n4.933 -20 10 -35\n5.067 -66 38 8\n5.200 -138 8 -25\n5.400 -60 10 -58\n5.567 -15 5 -22\n5.700 -62 38 10\n5.867 -115 8 -16\n6.033 -73 10 -20\n6.167 -8 0 -15\n6.400 -14 8 -20\n6.667 -13 5 -22\n6.800 -53 12 -25\n7.000 -118 12 -18\n7.200 -80 43 10\n7.400 -90 5 -6\n7.633 -92 0 -6\n7.833 -93 2 -8\n8.000 -48 30 10\n8.233 -24 18 11\n8.500 -23 20 12\n8.900 -24 20 12\n9.300 -23 20 12\n9.467 -65 30 8\n9.633 -90 40 10\n9.767 -94 25 -8\n9.967 -57 4 -65\n10.100 -61 8 -53\n10.267 -90 42 10\n10.433 -55 10 -48\n10.633 -18 4 -20\n10.867 -30 8 -30\n11.067 -42 12 -40\n11.267 -48 8 -34\n11.467 -67 5 -20\n11.600 -55 4 -17\n11.800 -34 10 -13\n12.033 -93 33 6\n12.200 -83 36 8\n12.433 -40 25 8\n12.667 -30 15 -5\n12.867 -56 5 -12\n13.033 -100 8 -15\n13.200 -76 5 -15\n13.400 -8 0 -17\n13.733 -14 5 -23\n14.067 -9 5 -20\n14.167 -38 15 -15\n14.300 -116 8 -25\n14.419 -122 5 -25\n");
   private static final Track UPPER = LushLifeAnimation.Track.of(6, "0.000 0 0 -3 -4 -3 -12\n0.400 0 0 -1 -2 0 -3\n0.767 1 -2 3 -4 2 6\n1.100 0 0 0 -2 0 1\n1.433 1 2 -3 -2 -2 -4\n1.800 2 0 2 -3 2 4\n2.200 2 -3 -3 -5 2 -5\n2.433 1 0 0 -2 0 0\n2.700 2 3 2 -4 -2 4\n3.100 0 -2 -3 -5 3 -6\n3.433 1 2 3 -6 -3 6\n3.767 0 0 0 -3 0 0\n4.233 1 0 -1 -2 0 -2\n4.633 3 -6 -4 -5 4 -5\n4.933 2 4 4 -3 -4 3\n5.233 3 -5 -4 -4 4 -5\n5.533 2 5 4 -3 -3 5\n5.867 2 -5 -5 -5 5 -7\n6.167 1 0 0 -4 0 0\n6.533 1 7 6 -6 -5 7\n6.800 1 0 0 -3 0 0\n7.100 2 -7 -6 -5 4 -6\n7.433 3 -3 -3 -5 2 -4\n7.800 3 4 4 -6 -3 4\n8.233 -2 -4 -3 -8 3 -5\n8.533 -3 -6 -5 -6 -15 -5\n8.767 -4 -8 -6 -5 -25 -6\n9.067 0 -5 -3 -4 -24 -5\n9.300 -4 -8 -6 -6 -24 -6\n9.633 -1 -5 -3 -5 -22 -4\n9.933 -4 -7 -5 -6 -24 -6\n10.267 -1 -5 -2 -4 -21 -3\n10.467 1 0 0 -3 -12 0\n10.667 2 5 1 -3 16 0\n10.933 3 8 2 -4 20 2\n11.167 2 6 1 -4 22 2\n11.400 1 3 -2 -5 15 -4\n11.600 1 0 0 -4 0 0\n12.033 -3 -2 -2 -7 2 -4\n12.300 5 0 2 -1 0 2\n12.600 5 0 0 1 0 0\n12.967 -2 0 -2 -5 0 -3\n13.267 2 0 2 -2 0 4\n13.500 1 -3 -4 -4 3 -7\n13.833 1 3 4 -4 -3 5\n14.067 0 0 0 -3 0 0\n14.300 3 0 1 -5 0 1\n14.419 2 0 0 -4 0 0\n");
   private static final Track FEET = LushLifeAnimation.Track.of(10, "0.000 0 -3 1 0 3 -1 0 0 0 0\n0.400 -3 -2 0 2 2 0 0 0 -0.2 0\n0.767 2 -2 0 -3 2 0 0 0 0.2 0\n1.100 -2 -2 0 1 2 0 0 0 0 0\n1.433 0 -3 1 -12 4 -3 0 0.9 -0.3 0\n1.667 -8 -3 2 0 3 -1 0.5 0 0.2 0\n1.900 0 -3 0 -6 3 -1 0 0.4 -0.2 0\n2.200 -5 -4 2 1 4 -2 0.2 0 -0.2 0\n2.433 1 -3 1 -4 3 -1 0 0.2 0.2 0\n2.700 -3 -3 1 1 3 -1 0 0 0 0\n3.100 1 -3 1 -3 3 -1 0 0 0.2 0\n3.433 -3 -3 1 1 3 -1 0 0 -0.2 0\n3.767 0 -3 1 0 3 -1 0 0 0 0\n4.267 0 -4 2 -4 5 -3 0 0.3 0 0\n4.567 0 -5 3 -14 7 -17 0 1.2 0.3 0\n4.800 -7 -8 9 -2 8 -14 0 0 0.7 0\n5.033 -3 -8 13 -8 8 -9 0 0 -0.5 0\n5.300 -9 -8 8 -2 8 -14 0 0 0.6 0\n5.600 -2 -8 14 -8 8 -9 0 0 -0.5 0\n5.900 -8 -8 9 -2 8 -14 0 0 0.6 0\n6.200 -2 -8 13 -7 8 -9 0 0 -0.5 0\n6.500 -8 -8 9 -2 8 -14 0 0 0.6 0\n6.800 -2 -6 10 -8 6 -10 0 0 -0.3 0\n7.033 0 -4 4 -17 5 -8 0 1.4 0.2 0\n7.267 -8 -3 1 -2 3 -1 0.4 0 0 0\n7.433 -3 -3 1 2 3 -1 0 0 -0.2 0\n7.767 2 -3 1 -4 3 -1 0 0 0.2 0\n8.067 -3 -3 1 0 3 -1 0 0 0 0\n8.333 -5 0 1 0 4 -1 0.2 0 0 0\n8.567 -13 -5 2 -8 4 -2 0 0 -0.5 0.5\n8.767 -21 -3 2 -15 5 -2 0 0 -0.8 0.8\n9.033 -8 -3 2 -5 5 -2 0 0 -0.3 0.4\n9.300 -22 -3 2 -16 5 -2 0 0 -0.8 0.8\n9.600 -9 -3 2 -6 5 -2 0 0 -0.3 0.4\n9.933 -22 -3 2 -16 5 -2 0 0 -0.8 0.8\n10.233 -9 -3 2 -6 5 -2 0 0 -0.3 0.4\n10.467 -6 -4 2 -10 5 -3 0 0.5 0 0.3\n10.733 -10 -8 3 8 8 -4 0.8 0 -0.4 0.6\n10.933 5 -5 2 23 6 -5 0 1.7 -0.3 1\n11.133 -10 -4 4 32 8 -6 0 2.1 0 1.6\n11.333 16 -5 3 -9 4 -3 1.2 0 0.3 2.1\n11.567 -4 -3 1 0 3 -1 0 0 0 2.5\n11.800 0 -3 1 9 3 -1 0 0.6 0.1 2.8\n12.033 11 -3 2 -5 3 -1 0.8 0 -0.2 3.3\n12.233 -6 -3 1 1 3 -1 0 0 0 3.8\n12.433 -4 -3 1 12 3 -2 0 0.9 0.2 4.3\n12.667 10 -3 2 -4 3 -1 0.7 0 -0.2 4.7\n12.867 -4 -3 1 8 3 -1 0 0.5 0.1 5\n13.067 -3 -3 1 0 3 -1 0 0 0 5.2\n13.267 -3 -5 5 -12 8 -16 0 1 0.4 5.2\n13.500 -7 -8 9 -2 8 -14 0 0 0.6 5.2\n13.800 -2 -8 14 -7 8 -9 0 0 -0.5 5.2\n14.067 -6 -8 10 -3 8 -13 0 0 0.4 5.2\n14.300 -8 -6 8 -8 6 -8 0 0 0 5.2\n14.419 -5 -6 8 -5 6 -8 0 0 0 5.2\n");
   private static final Track TURN = LushLifeAnimation.Track.of(1, "0.000 0\n8.267 0\n8.500 12\n8.733 36\n10.367 36\n10.533 50\n10.733 98\n10.933 172\n11.133 219\n11.333 287\n11.567 360\n14.419 360\n");
   private static final Track BENDS = LushLifeAnimation.Track.of(4, "0.000 -18 -20 8 8\n1.100 -15 -15 6 6\n1.433 -15 -15 5 20\n1.800 -20 -25 18 8\n2.200 -80 -90 12 8\n2.433 -50 -65 8 12\n2.700 -95 -95 10 10\n3.100 -65 -55 10 8\n3.333 -70 -75 8 10\n3.767 -12 -12 8 8\n4.333 -15 -35 10 10\n4.600 -22 -118 12 25\n4.800 -15 -55 18 10\n5.067 -18 -90 10 20\n5.200 -20 -118 18 10\n5.400 -18 -60 12 16\n5.567 -20 -25 10 20\n5.867 -20 -112 20 10\n6.167 -18 -18 10 16\n6.400 -95 -22 12 16\n6.567 -110 -20 18 10\n6.800 -20 -55 10 15\n7.033 -18 -112 8 28\n7.200 -20 -95 18 10\n7.433 -18 -18 10 10\n7.767 -75 -20 12 12\n7.933 -85 -40 12 12\n8.200 -112 -75 8 8\n8.500 -118 -70 18 15\n8.767 -118 -70 40 34\n9.033 -118 -70 18 16\n9.300 -118 -70 40 34\n9.600 -118 -50 18 16\n9.933 -116 -70 40 34\n10.233 -112 -40 18 16\n10.467 -95 -70 20 20\n10.733 -55 -40 24 18\n10.933 -70 -65 12 35\n11.133 -65 -60 15 45\n11.333 -75 -65 32 15\n11.600 -80 -80 12 12\n11.800 -65 -65 10 20\n12.033 -100 -100 22 12\n12.433 -80 -80 12 24\n12.667 -55 -55 22 12\n13.033 -100 -100 12 12\n13.400 -20 -20 15 20\n13.733 -20 -20 20 12\n14.067 -20 -20 12 20\n14.300 -108 -108 20 20\n14.419 -108 -108 15 15\n");

   private LushLifeAnimation() {
   }

   public static void apply(HumanoidModel<?> m, float seconds, float mix) {
      if (Float.isFinite(seconds) && Float.isFinite(mix) && !(mix <= 0.0F)) {
         float k = Math.clamp(mix, 0.0F, 1.0F);
         float t = Math.clamp(seconds, 0.0F, 14.419F);
         rotate(m.rightArm, RIGHT_ARM, 0, t, k);
         rotate(m.leftArm, LEFT_ARM, 0, t, k);
         rotate(m.body, UPPER, 0, t, k);
         rotate(m.head, UPPER, 3, t, k);
         rotate(m.rightLeg, FEET, 0, t, k);
         rotate(m.leftLeg, FEET, 3, t, k);
         float rightElbow = bend(m.rightArm, BENDS.at(t, 0), k, true);
         float leftElbow = bend(m.leftArm, BENDS.at(t, 1), k, true);
         float rightKnee = bend(m.rightLeg, BENDS.at(t, 2), k, false);
         float leftKnee = bend(m.leftLeg, BENDS.at(t, 3), k, false);
         ArticulatedEmoteRig.bend(m, rightElbow, leftElbow, rightKnee, leftKnee);
         ModelPart var10000 = m.rightLeg;
         var10000.y -= FEET.at(t, 6) * k;
         var10000 = m.leftLeg;
         var10000.y -= FEET.at(t, 7) * k;
         float rx = UPPER.at(t, 0) * ((float)Math.PI / 180F) * k;
         float ry = UPPER.at(t, 1) * ((float)Math.PI / 180F) * k;
         float rz = UPPER.at(t, 2) * ((float)Math.PI / 180F) * k;
         followTorso(m.body, rx, ry, rz);
         followTorso(m.head, rx, ry, rz);
         followTorso(m.rightArm, rx, ry, rz);
         followTorso(m.leftArm, rx, ry, rz);
         ModelPart root = m.root();
         root.x += FEET.at(t, 8) * k;
         root.z += FEET.at(t, 9) * k;
         root.yRot += (float)Math.IEEEremainder((double)TURN.at(t, 0), (double)360.0F) * ((float)Math.PI / 180F) * k;
         float floor = Math.max(footBottom(m.rightLeg, rightKnee), footBottom(m.leftLeg, leftKnee));
         root.y += (24.0F - floor) * k;
         float beat = (t - 0.5F) * 98.0F / 60.0F;
         float lift = (float)((double)1.0F - Math.cos((double)beat * Math.PI * (double)2.0F));
         root.y -= lift * (t < 4.4F ? 0.07F : 0.13F) * k;
      }
   }

   private static void rotate(ModelPart part, Track track, int channel, float t, float k) {
      part.xRot += (track.at(t, channel) * ((float)Math.PI / 180F) - part.xRot) * k;
      part.yRot += (track.at(t, channel + 1) * ((float)Math.PI / 180F) - part.yRot) * k;
      part.zRot += (track.at(t, channel + 2) * ((float)Math.PI / 180F) - part.zRot) * k;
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

   private static float bend(ModelPart part, float degrees, float k, boolean arm) {
      float angle = degrees * ((float)Math.PI / 180F) * k;
      float upperLength = arm ? 4.0F : 6.0F;
      part.xRot -= (float)Math.atan2((double)(6.0F * sin(angle)), (double)(upperLength + 6.0F * cos(angle)));
      return angle;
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
               throw new IllegalArgumentException("Lush life key width: " + lines[i]);
            }

            for(int c = 0; c < cells.length; ++c) {
               keys[i][c] = Float.parseFloat(cells[c]);
               if (!Float.isFinite(keys[i][c])) {
                  throw new IllegalArgumentException("Nonfinite Lush life key");
               }
            }

            if (i > 0 && keys[i][0] <= keys[i - 1][0]) {
               throw new IllegalArgumentException("Unordered Lush life keys");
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
