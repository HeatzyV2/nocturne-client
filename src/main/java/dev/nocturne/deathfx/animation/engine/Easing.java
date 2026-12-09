package dev.nocturne.deathfx.animation.engine;

public enum Easing {
   LINEAR {
      @Override
      public float apply(float t) {
         return clamp01(t);
      }
   },
   EASE_IN_SINE {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return 1.0F - (float)Math.cos(x * Math.PI * 0.5);
      }
   },
   EASE_OUT_SINE {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return (float)Math.sin(x * Math.PI * 0.5);
      }
   },
   EASE_IN_OUT_SINE {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return (float)(-(Math.cos(Math.PI * x) - 1.0) * 0.5);
      }
   },
   EASE_IN_QUAD {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return x * x;
      }
   },
   EASE_OUT_QUAD {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         float inv = 1.0F - x;
         return 1.0F - inv * inv;
      }
   },
   EASE_IN_OUT_QUAD {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return x < 0.5F ? 2.0F * x * x : 1.0F - (float)Math.pow(-2.0 * x + 2.0, 2.0) * 0.5F;
      }
   },
   EASE_IN_CUBIC {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return x * x * x;
      }
   },
   EASE_OUT_CUBIC {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         float inv = 1.0F - x;
         return 1.0F - inv * inv * inv;
      }
   },
   EASE_IN_OUT_CUBIC {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return x < 0.5F ? 4.0F * x * x * x : 1.0F - (float)Math.pow(-2.0 * x + 2.0, 3.0) * 0.5F;
      }
   },
   EASE_OUT_BACK {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         float c1 = 1.70158F;
         float c3 = c1 + 1.0F;
         float xm1 = x - 1.0F;
         return 1.0F + c3 * xm1 * xm1 * xm1 + c1 * xm1 * xm1;
      }
   },
   EASE_OUT_BOUNCE {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         float n1 = 7.5625F;
         float d1 = 2.75F;
         if (x < 1.0F / d1) {
            return n1 * x * x;
         } else if (x < 2.0F / d1) {
            x -= 1.5F / d1;
            return n1 * x * x + 0.75F;
         } else if (x < 2.5F / d1) {
            x -= 2.25F / d1;
            return n1 * x * x + 0.9375F;
         } else {
            x -= 2.625F / d1;
            return n1 * x * x + 0.984375F;
         }
      }
   },
   SMOOTHSTEP {
      @Override
      public float apply(float t) {
         float x = clamp01(t);
         return x * x * (3.0F - 2.0F * x);
      }
   };

   public abstract float apply(float var1);

   protected static float clamp01(float t) {
      return !Float.isFinite(t) ? 0.0F : Math.max(0.0F, Math.min(1.0F, t));
   }
}
