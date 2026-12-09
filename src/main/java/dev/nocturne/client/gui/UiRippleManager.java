package dev.nocturne.client.gui;

import java.util.ArrayList;
import java.util.List;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.utils.ColorUtils;

public final class UiRippleManager {
   private static final long DURATION_NS = 420000000L;
   private static final List<UiRippleManager.Ripple> RIPPLES = new ArrayList<>();

   private UiRippleManager() {
   }

   public static void spawn(float x, float y, int accentArgb) {
      long now = System.nanoTime();
      RIPPLES.add(new UiRippleManager.Ripple(x, y, accentArgb, now));

      while (RIPPLES.size() > 8) {
         RIPPLES.remove(0);
      }
   }

   public static void clear() {
      RIPPLES.clear();
   }

   public static void render(WLGraphics2D graphics, float uiScale) {
      if (!RIPPLES.isEmpty()) {
         long now = System.nanoTime();
         RIPPLES.removeIf(rx -> now - rx.startNanos >= 420000000L);
         if (!RIPPLES.isEmpty()) {
            for (UiRippleManager.Ripple r : RIPPLES) {
               float t = Math.max(0.0F, Math.min(1.0F, (float)(now - r.startNanos) / 4.2E8F));
               float ease = 1.0F - (float)Math.pow(1.0F - t, 3.0);
               float fade = (1.0F - t) * (1.0F - t);
               float rad1 = (5.0F + ease * 36.0F) * uiScale;
               float alpha1 = 0.28F * fade;
               drawWaveRing(graphics, r.x, r.y, rad1, r.accentArgb, alpha1);
               if (t > 0.1F) {
                  float t2 = Math.min(1.0F, (t - 0.1F) / 0.9F);
                  float ease2 = 1.0F - (float)Math.pow(1.0F - t2, 2.6);
                  float rad2 = (3.0F + ease2 * 22.0F) * uiScale;
                  float alpha2 = 0.18F * (1.0F - t2) * (1.0F - t2);
                  drawWaveRing(graphics, r.x, r.y, rad2, -1, alpha2);
               }
            }
         }
      }
   }

   private static void drawWaveRing(WLGraphics2D graphics, float cx, float cy, float radius, int rgb, float alpha) {
      if (!(alpha <= 0.005F) && !(radius <= 1.0F)) {
         int col = ColorUtils.withAlpha(rgb, alpha);
         int inner = ColorUtils.withAlpha(rgb, alpha * 0.18F);
         graphics.fillRoundedGradient(cx - radius, cy - radius, cx + radius, cy + radius, col, inner, inner, col, radius);
      }
   }

   private record Ripple(float x, float y, int accentArgb, long startNanos) {
   }
}
