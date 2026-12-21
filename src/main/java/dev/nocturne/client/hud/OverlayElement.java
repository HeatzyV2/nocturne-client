package dev.nocturne.client.hud;

import dev.nocturne.client.hud.Canvas;
import dev.nocturne.client.hud.compat.Module;
import dev.nocturne.client.hud.compat.ModuleManager;
import dev.nocturne.client.hud.compat.ModuleSetting;

public abstract class OverlayElement {
   public final String id;
   public final String label;
   private final String moduleId;

   protected OverlayElement(String id, String label) {
      this.id = id;
      this.label = label;
      this.moduleId = "hud_" + id;
   }

   public String moduleId() {
      return this.moduleId;
   }

   public abstract int width(Canvas c, HudData d);

   public abstract int height(Canvas c);

   public int height(Canvas c, HudData d) {
      return this.height(c);
   }

   public abstract void draw(Canvas c, HudData d, int x, int y);

   public String icon() {
      return "gear";
   }

   public String[] previewLines() {
      return new String[]{this.label};
   }

   public boolean drawsWithoutData() {
      return false;
   }

   public int[] previewSize(Canvas c) {
      String[] lines = this.previewLines();
      int w = 0;

      for (String s : lines) {
         w = Math.max(w, c.textWidth(s));
      }

      return new int[]{w + 17, lines.length * (c.lineHeight() + 2) + 7};
   }

   /** Sample of the element shown in the chat editor while it has nothing to display. */
   public void drawPreview(Canvas c, int x, int y) {
      String[] lines = this.previewLines();
      int[] size = this.previewSize(c);
      c.card(x, y, size[0], size[1], 0x700C0E13, 0x30FFFFFF, 1, 8.0F);
      int yy = y + 4;
      for (String s : lines) {
         c.text(s, x + 9, yy, 0xB0FFFFFF, true);
         yy += c.lineHeight() + 2;
      }
   }

   protected ModuleSetting setting(String settingId) {
      Module m = ModuleManager.byId(this.moduleId());
      return m == null ? null : m.setting(settingId);
   }

   protected boolean opt(String settingId, boolean def) {
      ModuleSetting s = this.setting(settingId);
      return s == null ? def : s.boolValue();
   }

   protected double optValue(String settingId, double def) {
      ModuleSetting s = this.setting(settingId);
      return s == null ? def : s.value();
   }

   protected int optCycle(String settingId, int def) {
      ModuleSetting s = this.setting(settingId);
      return s == null ? def : s.cycleIndex();
   }

   protected int optColor(String settingId, int def) {
      ModuleSetting s = this.setting(settingId);
      return s == null ? def : s.colorValue();
   }

   protected static int chipW(Canvas c, String... lines) {
      int w = 0;

      for (String s : lines) {
         w = Math.max(w, c.textWidth(s));
      }

      return w + 17;
   }

   protected static int chipH(Canvas c, int n) {
      return n * (c.lineHeight() + 2) + 7;
   }

   /** A bare plate for elements that lay out their own content: translucent, rounded, with a thin accent tab. */
   protected static void plate(Canvas c, int x, int y, int w, int h) {
      c.card(x, y, w, h, 0x900C0E13, 0x1EFFFFFF, 1, 8.0F);
      c.roundRect(x + 4, y + 5, 2, h - 10, 1.0F, dev.nocturne.client.hud.compat.Platform.accent());
   }

   /** The plate every simple HUD readout is drawn on: see through, so the game stays visible behind it. */
   protected static void chip(Canvas c, int x, int y, String... lines) {
      int w = chipW(c, lines);
      int h = chipH(c, lines.length);
      plate(c, x, y, w, h);
      int yy = y + 4;

      for (String s : lines) {
         c.text(s, x + 9, yy, -1, true);
         yy += c.lineHeight() + 2;
      }
   }
}
