package dev.nocturne.client.hud.compat;

import dev.nocturne.client.hud.Canvas;

public final class Px {
   private Px() {
   }

   public static void segBar(Canvas c, int x, int y, int w, int h, float frac, int color, int segs) {
      float r = h / 2.0F;
      c.roundRect(x, y, w, h, r, 0xB01A1F2B);
      int fw = Math.round(w * Math.max(0.0F, Math.min(1.0F, frac)));
      if (fw > 0) {
         c.roundRect(x, y, Math.max(h, fw), h, r, color);
      }
   }
}
