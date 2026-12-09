package dev.nocturne.client.outline;

import java.awt.Color;

public enum BlockOutlineColor {
   NOCTURNE_CRIMSON("crimson", "Crimson", -1693627, false),
   PURE_WHITE("white", "Pure White", -1, false),
   NEON_CYAN("cyan", "Neon Cyan", -12848897, false),
   AMETHYST("amethyst", "Amethyst", -4888833, false),
   SOLAR_GOLD("gold", "Solar Gold", -13755, false),
   EMERALD("emerald", "Emerald", -13703048, false),
   ROSE_PINK("rose", "Rose Pink", -41048, false),
   RAINBOW("rainbow", "RGB Rainbow (Anim)", -51104, true);

   private final String id;
   private final String displayName;
   private final int argb;
   private final boolean animated;

   BlockOutlineColor(String id, String displayName, int argb, boolean animated) {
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

      float hue = (float)(System.currentTimeMillis() / 1000.0 * 0.25 % 1.0);
      return 0xFF000000 | Color.HSBtoRGB(hue, 0.8F, 1.0F) & 16777215;
   }

   public BlockOutlineColor next() {
      BlockOutlineColor[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static BlockOutlineColor fromId(String id) {
      if (id == null) {
         return NOCTURNE_CRIMSON;
      }

      for (BlockOutlineColor c : values()) {
         if (c.id.equalsIgnoreCase(id)) {
            return c;
         }
      }

      return NOCTURNE_CRIMSON;
   }
}
