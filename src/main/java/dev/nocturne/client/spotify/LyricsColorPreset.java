package dev.nocturne.client.spotify;

import java.awt.Color;

public enum LyricsColorPreset {
   PURE_WHITE("white", "Pure White", -1, -4669232, false),
   NOCTURNE_CRIMSON("crimson", "Crimson", -51115, -5617062, false),
   NEON_CYAN("cyan", "Neon Cyan", -11799809, -11560280, false),
   SPOTIFY_GREEN("spotify_green", "Spotify Green", -14756000, -11624853, false),
   AMETHYST("amethyst", "Amethyst", -3830785, -8297560, false),
   SOLAR_GOLD("gold", "Solar Gold", -11930, -5402288, false),
   ROSE_PINK("rose", "Rose Pink", -37975, -5744259, false),
   RAINBOW_WAVE("rainbow_wave", "Rainbow Wave (Anim)", -45715, -6642763, true),
   CRIMSON_PULSE("crimson_pulse", "Crimson Pulse (Anim)", -57796, -6407606, true),
   CYBER_NEON("cyber_neon", "Cyber Neon (Anim)", -4891393, -10646872, true),
   SUNSET_FLOW("sunset_flow", "Sunset Flow (Anim)", -38070, -5738668, true),
   AURORA_GLOW("aurora_glow", "Aurora Glow (Anim)", -13697112, -11231608, true);

   private final String id;
   private final String displayName;
   private final int activeArgb;
   private final int idleArgb;
   private final boolean animated;

   LyricsColorPreset(String id, String displayName, int activeArgb, int idleArgb, boolean animated) {
      this.id = id;
      this.displayName = displayName;
      this.activeArgb = activeArgb;
      this.idleArgb = idleArgb;
      this.animated = animated;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public boolean isAnimated() {
      return this.animated;
   }

   public int getActiveArgb() {
      return 0xFF000000 | this.resolveActiveRgb(System.currentTimeMillis(), 0);
   }

   public int getActiveRgb() {
      return this.resolveActiveRgb(System.currentTimeMillis(), 0);
   }

   public int getIdleRgb() {
      return this.idleArgb & 16777215;
   }

   public int resolveActiveRgb(long nowMs, int wordIndex) {
      if (!this.animated) {
         return this.activeArgb & 16777215;
      }

      double t = nowMs / 1000.0;
      double phase = t * 2.2 + wordIndex * 0.45;

      return switch (this) {
         case RAINBOW_WAVE -> Color.HSBtoRGB((float)((t * 0.22 + wordIndex * 0.08) % 1.0), 0.72F, 1.0F) & 16777215;
         case CRIMSON_PULSE -> lerpRgb(16718390, 16748451, 0.5F + 0.5F * (float)Math.sin(phase));
         case CYBER_NEON -> lerpRgb(12606719, 2944767, 0.5F + 0.5F * (float)Math.sin(phase));
         case SUNSET_FLOW -> lerpRgb(16727660, 16764500, 0.5F + 0.5F * (float)Math.sin(phase));
         case AURORA_GLOW -> lerpRgb(3080104, 9399295, 0.5F + 0.5F * (float)Math.sin(phase));
         default -> this.activeArgb & 16777215;
      };
   }

   public LyricsColorPreset next() {
      LyricsColorPreset[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static LyricsColorPreset fromId(String id) {
      if (id == null) {
         return PURE_WHITE;
      }

      for (LyricsColorPreset preset : values()) {
         if (preset.id.equalsIgnoreCase(id)) {
            return preset;
         }
      }

      return PURE_WHITE;
   }

   private static int lerpRgb(int a, int b, float t) {
      int ar = a >>> 16 & 0xFF;
      int ag = a >>> 8 & 0xFF;
      int ab = a & 0xFF;
      int br = b >>> 16 & 0xFF;
      int bg = b >>> 8 & 0xFF;
      int bb = b & 0xFF;
      int r = Math.round(ar + (br - ar) * t);
      int g = Math.round(ag + (bg - ag) * t);
      int bl = Math.round(ab + (bb - ab) * t);
      return r << 16 | g << 8 | bl;
   }
}
