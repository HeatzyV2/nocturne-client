package dev.nocturne.client.hud.elements;

import dev.nocturne.client.hud.Canvas;
import dev.nocturne.client.hud.HudData;
import dev.nocturne.client.hud.OverlayElement;
import dev.nocturne.client.hud.compat.ModuleManager;
import dev.nocturne.client.hud.compat.Tr;

/** "[Sprinting (Toggled)]": what Toggle Sprint / Toggle Sneak are doing right now. */
public final class ToggleStatusElement extends OverlayElement {
   public ToggleStatusElement() {
      super("togglestatus", "Toggle Sneak/Sprint");
   }

   @Override
   public String icon() {
      return "togglesprint";
   }

   private String text(HudData d) {
      if (d.sneaking()) {
         return "[" + Tr.of(ModuleManager.active("togglesneak") ? "nocturne.hud.sneaking_toggled" : "nocturne.hud.sneaking") + "]";
      } else if (d.sprinting()) {
         return "[" + Tr.of(ModuleManager.active("togglesprint") ? "nocturne.hud.sprinting_toggled" : "nocturne.hud.sprinting") + "]";
      } else {
         return "";
      }
   }

   @Override
   public int width(Canvas c, HudData d) {
      String t = this.text(d);
      return t.isEmpty() ? 0 : c.textWidth(t) + 4;
   }

   @Override
   public int height(Canvas c) {
      return c.lineHeight() + 2;
   }

   @Override
   public void draw(Canvas c, HudData d, int x, int y) {
      String t = this.text(d);
      if (!t.isEmpty()) {
         c.text(t, x + 2, y + 1, this.optColor("color", -1), true);
      }
   }

   @Override
   public String[] previewLines() {
      return new String[]{"[Sprinting (Toggled)]"};
   }
}
