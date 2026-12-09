package dev.nocturne.client.spotify;

public final class LyricMotion {
   private LyricMotion() {
   }

   public static long introMs(LyricMotion.Appear appear, long windowMs) {
      long cap = appear != LyricMotion.Appear.WAVE && appear != LyricMotion.Appear.WAVE_DOWN ? 600L : 900L;
      return Math.min(cap, Math.max(120L, (long)(windowMs * 0.35)));
   }

   public static long outroMs(LyricMotion.Disappear disappear, long windowMs) {
      long cap = disappear == LyricMotion.Disappear.DRIFT ? 800L : 500L;
      return Math.min(cap, Math.max(120L, (long)(windowMs * 0.3)));
   }

   public static long typeMs(long windowMs) {
      return Math.min(1800L, Math.max(300L, (long)(windowMs * 0.65)));
   }

   public static float idleScale(LyricMotion.Idle idle, long nowMs, float strength) {
      return idle != LyricMotion.Idle.PULSE ? 1.0F : 1.0F + (float)Math.sin((Math.PI * 2) * nowMs / 1100.0) * 0.06F * strength;
   }

   public static float idleLift(LyricMotion.Idle idle, long nowMs, float strength) {
      return idle != LyricMotion.Idle.FLOAT ? 0.0F : (float)Math.sin((Math.PI * 2) * nowMs / 2600.0) * 3.0F * strength;
   }

   public static float idleRotationDeg(LyricMotion.Idle idle, long nowMs, float strength) {
      return idle != LyricMotion.Idle.SWAY ? 0.0F : (float)Math.sin((Math.PI * 2) * nowMs / 2400.0) * 3.0F * strength;
   }

   public static void applyAppear(
      LyricMotion.Appear appear, LyricMotion.LetterTransform out, float linear, int letterIdx, int totalLetters, int wordIdx, int totalWords
   ) {
      float p = clamp01(linear);
      float shown = easeOut(p);
      switch (appear) {
         case WAVE: {
            float in = letterProgress(p, letterIdx, totalLetters);
            out.alpha = out.alpha * easeOut(in);
            out.dy = out.dy + 8.0F * (1.0F - backOut(in));
            break;
         }
         case WAVE_DOWN: {
            float in = letterProgress(p, letterIdx, totalLetters);
            out.alpha = out.alpha * easeOut(in);
            out.dy = out.dy - 8.0F * (1.0F - backOut(in));
            break;
         }
         case RISE:
            out.alpha *= shown;
            out.dy += 12.0F * (1.0F - shown);
            break;
         case DROP:
            out.alpha *= shown;
            out.dy -= 12.0F * (1.0F - shown);
            break;
         case POP:
            out.alpha *= shown;
            out.scale = out.scale * (0.5F + 0.5F * backOut(p));
            break;
         case WORDS:
            int count = Math.max(1, (int)Math.ceil(totalWords * shown));
            if (wordIdx >= count) {
               out.alpha = 0.0F;
            } else {
               float wStart = (float)wordIdx / Math.max(1, totalWords);
               float wp = clamp01((shown - wStart) * Math.max(1, totalWords));
               out.scale = out.scale * (1.0F + 0.15F * (1.0F - easeOut(wp)));
            }
            break;
         case TYPEWRITER:
            int visible = (int)Math.floor(p * (totalLetters + 0.999F));
            if (letterIdx >= visible) {
               out.alpha = 0.0F;
            }
            break;
         case NEON:
            if (p < 0.72F) {
               float f = (float)Math.sin(p * 42.0F + letterIdx * 1.7F);
               out.alpha *= f > -0.15F ? 0.35F + 0.65F * p : 0.12F;
            } else {
               out.alpha *= shown;
            }
            break;
         case FADE:
            out.alpha *= shown;
         case NONE:
      }
   }

   public static void applyIdle(LyricMotion.Idle idle, LyricMotion.LetterTransform out, long nowMs, float strength, int letterIdx, float pixelX) {
      switch (idle) {
         case WAVE:
            out.dy = out.dy + (float)Math.sin((Math.PI * 2) * nowMs / 1600.0 - pixelX * 0.09) * 2.2F * strength;
            break;
         case BOUNCE:
            double raw = nowMs / 1400.0 - pixelX * 0.012;
            double frac = raw - Math.floor(raw);
            if (frac < 0.22) {
               out.dy = out.dy - (float)Math.sin(frac / 0.22 * Math.PI) * 3.5F * strength;
            }
            break;
         case SHAKE:
            long step = nowMs / 45L;
            out.dx = out.dx + (noise(letterIdx, step, 17) - 0.5F) * 1.4F * strength;
            out.dy = out.dy + (noise(letterIdx, step, 53) - 0.5F) * 1.4F * strength;
      }
   }

   public static void applyDisappear(LyricMotion.Disappear disappear, LyricMotion.LetterTransform out, float linear, int letterIdx, int totalLetters) {
      if (!(linear <= 0.0F)) {
         float p = clamp01(linear);
         float gone = easeIn(p);
         switch (disappear) {
            case FADE:
               out.alpha *= 1.0F - gone;
               break;
            case FLOAT_UP:
               out.alpha *= 1.0F - p * p;
               out.dy = out.dy - 16.0F * easeOut(p);
               break;
            case WAVE: {
               float u = letterProgress(p, letterIdx, totalLetters);
               float e = easeIn(u);
               out.alpha *= 1.0F - e;
               out.dy -= 8.0F * e;
               break;
            }
            case WAVE_DOWN: {
               float u = letterProgress(p, letterIdx, totalLetters);
               float e = easeIn(u);
               out.alpha *= 1.0F - e;
               out.dy += 8.0F * e;
               break;
            }
            case DRIFT: {
               float u = letterProgress(p, letterIdx, totalLetters);
               float e = easeIn(u);
               out.dx = out.dx + 18.0F * e * (0.7F + 0.6F * noise(letterIdx, 7L, 101));
               out.dy = out.dy - 6.0F * e * (0.4F + 1.2F * noise(letterIdx, 13L, 211));
               out.alpha = out.alpha * (1.0F - easeOut(u));
               break;
            }
            case RISE:
               out.alpha *= 1.0F - gone;
               out.dy -= 12.0F * gone;
               break;
            case DROP:
               out.alpha *= 1.0F - gone;
               out.dy += 12.0F * gone;
               break;
            case POP:
               out.alpha *= 1.0F - gone;
               out.scale *= 1.0F - 0.4F * gone;
               break;
            case TYPEWRITER:
               int remaining = (int)Math.ceil((1.0F - p) * totalLetters);
               if (letterIdx >= remaining) {
                  out.alpha = 0.0F;
               }
               break;
            case NONE:
               if (p >= 1.0F) {
                  out.alpha = 0.0F;
               }
         }
      }
   }

   public static float letterProgress(float progress, int index, int total) {
      if (total <= 1) {
         return clamp01(progress);
      }

      float start = 0.6F * index / (total - 1);
      return clamp01((progress - start) / 0.4F);
   }

   public static float easeOut(float t) {
      float u = 1.0F - clamp01(t);
      return 1.0F - u * u * u;
   }

   public static float easeIn(float t) {
      float u = clamp01(t);
      return u * u * u;
   }

   public static float backOut(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = clamp01(t) - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   public static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   public static float noise(int a, long b, int salt) {
      long x = a * 374761393L ^ b * 668265263L ^ salt * 1442695041L;
      x = (x ^ x >>> 13) * 1274126177L;
      x ^= x >>> 16;
      return (float)(x & 65535L) / 65535.0F;
   }

   public enum Appear {
      WAVE("wave", "Wave"),
      WAVE_DOWN("wave_down", "Wave Down"),
      RISE("rise", "Rise"),
      DROP("drop", "Drop"),
      POP("pop", "Pop"),
      WORDS("words", "Words"),
      TYPEWRITER("typewriter", "Typewriter"),
      NEON("neon", "Neon Flicker"),
      FADE("fade", "Fade"),
      NONE("none", "None");

      private final String id;
      private final String displayName;

      Appear(String id, String displayName) {
         this.id = id;
         this.displayName = displayName;
      }

      public String getId() {
         return this.id;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public LyricMotion.Appear next() {
         LyricMotion.Appear[] all = values();
         return all[(this.ordinal() + 1) % all.length];
      }

      public static LyricMotion.Appear fromId(String id) {
         if (id == null) {
            return WAVE;
         }

         for (LyricMotion.Appear a : values()) {
            if (a.id.equalsIgnoreCase(id)) {
               return a;
            }
         }

         return WAVE;
      }
   }

   public enum Disappear {
      FADE("fade", "Fade"),
      FLOAT_UP("float_up", "Float Up"),
      WAVE("wave", "Wave"),
      WAVE_DOWN("wave_down", "Wave Down"),
      DRIFT("drift", "Drift"),
      RISE("rise", "Rise"),
      DROP("drop", "Drop"),
      POP("pop", "Pop"),
      TYPEWRITER("typewriter", "Typewriter"),
      NONE("none", "None");

      private final String id;
      private final String displayName;

      Disappear(String id, String displayName) {
         this.id = id;
         this.displayName = displayName;
      }

      public String getId() {
         return this.id;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public LyricMotion.Disappear next() {
         LyricMotion.Disappear[] all = values();
         return all[(this.ordinal() + 1) % all.length];
      }

      public static LyricMotion.Disappear fromId(String id) {
         if (id == null) {
            return FADE;
         }

         for (LyricMotion.Disappear d : values()) {
            if (d.id.equalsIgnoreCase(id)) {
               return d;
            }
         }

         return FADE;
      }
   }

   public enum Idle {
      WAVE("wave", "Wave"),
      BOUNCE("bounce", "Bounce"),
      FLOAT("float", "Float"),
      SWAY("sway", "Sway"),
      PULSE("pulse", "Pulse"),
      SHAKE("shake", "Shake"),
      NONE("none", "None");

      private final String id;
      private final String displayName;

      Idle(String id, String displayName) {
         this.id = id;
         this.displayName = displayName;
      }

      public String getId() {
         return this.id;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public LyricMotion.Idle next() {
         LyricMotion.Idle[] all = values();
         return all[(this.ordinal() + 1) % all.length];
      }

      public static LyricMotion.Idle fromId(String id) {
         if (id == null) {
            return WAVE;
         }

         for (LyricMotion.Idle i : values()) {
            if (i.id.equalsIgnoreCase(id)) {
               return i;
            }
         }

         return WAVE;
      }
   }

   public static final class LetterTransform {
      public float dx;
      public float dy;
      public float scale;
      public float alpha;

      public void reset() {
         this.dx = 0.0F;
         this.dy = 0.0F;
         this.scale = 1.0F;
         this.alpha = 1.0F;
      }
   }
}
