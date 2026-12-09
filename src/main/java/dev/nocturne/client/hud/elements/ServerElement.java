package dev.nocturne.client.hud.elements;

import dev.nocturne.client.hud.Canvas;
import dev.nocturne.client.hud.HudData;
import dev.nocturne.client.hud.OverlayElement;
import dev.nocturne.client.hud.compat.Tr;

public final class ServerElement extends OverlayElement {
   public ServerElement() {
      super("server", "Server Address");
   }

   @Override
   public String icon() {
      return "globe";
   }

   private String text(HudData d) {
      String a = d.serverAddress();
      if (a == null || a.isEmpty()) {
         return this.opt("singleplayer", true) ? Tr.of("nocturne.hud.singleplayer") : "";
      } else {
         return a;
      }
   }

   @Override
   public int width(Canvas c, HudData d) {
      String t = this.text(d);
      return t.isEmpty() ? 0 : chipW(c, t) + (this.opt("icon", true) ? 12 : 0);
   }

   @Override
   public int height(Canvas c) {
      return chipH(c, 1);
   }

   @Override
   public void draw(Canvas c, HudData d, int x, int y) {
      String t = this.text(d);
      if (!t.isEmpty()) {
         boolean icon = this.opt("icon", true);
         plate(c, x, y, this.width(c, d), chipH(c, 1));
         if (icon) {
            c.icon("globe", x + 5, y + 3, 9, dev.nocturne.client.hud.compat.Platform.accent());
         }

         c.text(t, x + 9 + (icon ? 12 : 0), y + 4, -1, true);
      }
   }

   @Override
   public String[] previewLines() {
      return new String[]{"play.exemple.fr"};
   }
}
