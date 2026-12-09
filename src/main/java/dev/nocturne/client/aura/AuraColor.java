package dev.nocturne.client.aura;

import dev.nocturne.client.config.NocturneClientConfig;
import java.awt.Color;

public enum AuraColor {
   CRIMSON("crimson", "Crimson", -53683),
   NEON_CYAN("neon_cyan", "Neon Cyan", -13178113),
   AMETHYST("amethyst", "Amethyst", -5219073),
   EMERALD("emerald", "Emerald", -13834630),
   NOIR_GOLD("noir_gold", "Noir Gold", -16059),
   ROSE_PINK("rose_pink", "Rose Pink", -41816),
   ICE_BLUE("ice_blue", "Ice Blue", -8731393),
   PURE_WHITE("pure_white", "Pure White", -1),
   RAINBOW("rainbow", "Rainbow (Chroma)", -43606),
   CUSTOM("custom", "Custom (RGB)", -16722689);

   private final String id;
   private final String displayName;
   private final int previewArgb;

   AuraColor(String id, String displayName, int previewArgb) {
      this.id = id;
      this.displayName = displayName;
      this.previewArgb = previewArgb;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getPreviewArgb() {
      if (this == CUSTOM) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         return 0xFF000000 | (cfg.getAuraCustomR() & 0xFF) << 16 | (cfg.getAuraCustomG() & 0xFF) << 8 | cfg.getAuraCustomB() & 0xFF;
      } else if (this == RAINBOW) {
         float hue = (float)(System.nanoTime() * 1.0E-9 * 0.22 % 1.0);
         return 0xFF000000 | Color.HSBtoRGB(hue, 0.85F, 1.0F) & 16777215;
      } else {
         return this.previewArgb;
      }
   }

   public int resolveRgb(NocturneClientConfig cfg, double timeSec, float phaseOffset) {
      if (this == CUSTOM) {
         return (cfg.getAuraCustomR() & 0xFF) << 16 | (cfg.getAuraCustomG() & 0xFF) << 8 | cfg.getAuraCustomB() & 0xFF;
      }

      if (this == RAINBOW) {
         float hue = (float)((timeSec * 0.18 + phaseOffset) % 1.0);
         if (hue < 0.0F) {
            hue++;
         }

         return Color.HSBtoRGB(hue, 0.85F, 1.0F) & 16777215;
      } else {
         return this.previewArgb & 16777215;
      }
   }

   public AuraColor next() {
      AuraColor[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static AuraColor fromId(String id) {
      if (id == null) {
         return CRIMSON;
      }

      for (AuraColor c : values()) {
         if (c.id.equalsIgnoreCase(id)) {
            return c;
         }
      }

      return CRIMSON;
   }
}
