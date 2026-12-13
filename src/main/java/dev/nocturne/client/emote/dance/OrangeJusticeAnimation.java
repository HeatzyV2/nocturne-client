package dev.nocturne.client.emote.dance;

import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.minecraft.client.model.HumanoidModel;

public final class OrangeJusticeAnimation {
   public static final long DURATION_MILLIS = 29433L;
   public static final float BPM = 121.6F;

   private OrangeJusticeAnimation() {
   }

   public static void prepare() {
      Objects.requireNonNull(OrangeJusticeAnimation.Data.TRACK);
   }

   public static void apply(HumanoidModel<?> model, float seconds, float mix) {
      Track track = OrangeJusticeAnimation.Data.TRACK;
      float frame = Math.clamp(seconds * (float)track.fps, 0.0F, (float)track.frames.length - 1.0F);
      int from = (int)frame;
      ((EmoteRigAccess)model).nocturne$orangeJusticeRig().apply(track.frames[from], track.frames[Math.min(from + 1, track.frames.length - 1)], frame - (float)from, mix);
   }

   private static Track load() {
      try {
         InputStream stream = (InputStream)Objects.requireNonNull(OrangeJusticeAnimation.class.getResourceAsStream("/assets/nocturne/emotes/orange_justice.json"));

         Track var16;
         try {
            InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);

            try {
               Track track = (Track)(new Gson()).fromJson(reader, Track.class);
               if (track.format != 1 || track.fps != 30 || track.frames.length != 883) {
                  throw new IllegalStateException("Invalid Orange justice reference timeline");
               }

               for(float[] frame : track.frames) {
                  if (frame.length != 43) {
                     throw new IllegalStateException("Invalid Orange justice pose");
                  }

                  for(float value : frame) {
                     if (!Float.isFinite(value)) {
                        throw new IllegalStateException("Non-finite Orange justice pose");
                     }
                  }
               }

               var16 = track;
            } catch (Throwable var13) {
               try {
                  reader.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }

               throw var13;
            }

            reader.close();
         } catch (Throwable var14) {
            if (stream != null) {
               try {
                  stream.close();
               } catch (Throwable var11) {
                  var14.addSuppressed(var11);
               }
            }

            throw var14;
         }

         if (stream != null) {
            stream.close();
         }

         return var16;
      } catch (Exception e) {
         throw new IllegalStateException("Could not load Orange justice choreography", e);
      }
   }

   private static record Track(int format, int fps, float[][] frames) {
   }

   private static final class Data {
      private static final Track TRACK = OrangeJusticeAnimation.load();
   }
}
