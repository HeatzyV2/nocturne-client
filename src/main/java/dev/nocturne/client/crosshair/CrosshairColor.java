package dev.nocturne.client.crosshair;

import java.awt.Color;

public enum CrosshairColor {
   PURE_WHITE("white", "Pure White", -1, false),
   NOCTURNE_CRIMSON("crimson", "Crimson", -51115, false),
   NEON_CYAN("cyan", "Neon Cyan", -11799809, false),
   EMERALD_GREEN("emerald", "Emerald Green", -14094200, false),
   SOLAR_GOLD("gold", "Solar Gold", -11930, false),
   AMETHYST("amethyst", "Amethyst", -3830785, false),
   ROSE_PINK("rose", "Rose Pink", -37975, false),
   RAINBOW("rainbow", "Rainbow (Anim)", -51115, true);

   private final String id;
   private final String displayName;
   private final int argb;
   private final boolean animated;

   CrosshairColor(String id, String displayName, int argb, boolean animated) {
      this.id = id;
      this.displayName = displayName;
      this.argb = argb;
      this.animated = animated;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getArgb() {
      if (!this.animated) {
         return this.argb;
      }

      float hue = (float)(System.currentTimeMillis() % 4500L / 4500.0);
      return 0xFF000000 | Color.HSBtoRGB(hue, 0.78F, 1.0F) & 16777215;
   }

   public int getArgbWithOpacity(float opacity) {
      int a = Math.max(8, Math.min(255, Math.round(opacity * 255.0F)));
      return a << 24 | this.getArgb() & 16777215;
   }

   public CrosshairColor next() {
      CrosshairColor[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CrosshairColor fromId(String id) {
      if (id == null) {
         return PURE_WHITE;
      }

      for (CrosshairColor c : values()) {
         if (c.id.equalsIgnoreCase(id)) {
            return c;
         }
      }

      return PURE_WHITE;
   }
}
