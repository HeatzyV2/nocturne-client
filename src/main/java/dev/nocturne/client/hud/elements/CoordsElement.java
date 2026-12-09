package dev.nocturne.client.hud.elements;

import dev.nocturne.client.hud.Canvas;
import dev.nocturne.client.hud.HudData;
import dev.nocturne.client.hud.OverlayElement;

public final class CoordsElement extends OverlayElement {
   public CoordsElement() {
      super("coords", "Coordinates");
   }

   @Override
   public String icon() {
      return "pin";
   }

   private String text(HudData d) {
      String f = d.facing() != null && !d.facing().isEmpty() ? "  " + d.facing() : "";
      if (false) {
         return "XYZ  " + "***";
      }

      return "XYZ  " + (long)Math.floor(d.x()) + "  " + (long)Math.floor(d.y()) + "  " + (long)Math.floor(d.z()) + f;
   }

   @Override
   public int width(Canvas c, HudData d) {
      return chipW(c, new String[]{this.text(d)});
   }

   @Override
   public int height(Canvas c) {
      return chipH(c, 1);
   }

   @Override
   public void draw(Canvas c, HudData d, int x, int y) {
      chip(c, x, y, new String[]{this.text(d)});
   }

   @Override
   public String[] previewLines() {
      return new String[]{"XYZ  128  64  -512  North"};
   }
}
