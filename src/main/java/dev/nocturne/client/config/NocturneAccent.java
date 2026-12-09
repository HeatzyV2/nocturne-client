package dev.nocturne.client.config;

import java.awt.Color;

public enum NocturneAccent {
   LUNAR("lunar", "Lunar Tide", 0xFF6FE3FF, 0xFF8C6CFF, false),
   NEBULA("nebula", "Nebula Violet", 0xFF9D7BFF, 0xFF5B3FD9, false),
   CRIMSON("crimson", "Crimson", -4050876, -7398612, false),
   BLOOD_RUBY("blood_ruby", "Blood Ruby", -2546120, -6745310, false),
   AMETHYST("amethyst", "Amethyst", -6595099, -9751883, false),
   GLACIER("glacier", "Glacier Blue", -12941569, -14788419, false),
   GOLD("gold", "Noir Gold", -2513855, -6394338, false),
   BLOOD_PULSE("blood_pulse", "Blood Pulse (Anim)", -1696198, -9565672, true),
   CYBER_WAVE("cyber_wave", "Cyber Wave (Anim)", -5745161, -14494738, true),
   INFERNO_FLOW("inferno_flow", "Inferno Flow (Anim)", -53692, -20434, true),
   RGB_CHROMA("rgb_chroma", "RGB Chroma (Anim)", -50325, -12877066, true),
   PHANTOM_AURORA("phantom_aurora", "Aurora (Anim)", -15681151, -7643914, true),
   MOONRISE("moonrise", "Moonrise (Anim)", 0xFF6FE3FF, 0xFFB08CFF, true);

   private final String id;
   private final String displayName;
   private final int colorA;
   private final int colorB;
   private final boolean animated;

   NocturneAccent(String id, String displayName, int colorA, int colorB, boolean animated) {
      this.id = id;
      this.displayName = displayName;
      this.colorA = colorA;
      this.colorB = colorB;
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

   public int getArgb() {
      if (!this.animated) {
         return this.colorA;
      } else {
         double t = System.currentTimeMillis() / 1000.0;
         if (this == RGB_CHROMA) {
            float hue = (float)(t * 0.14 % 1.0);
            return 0xFF000000 | Color.HSBtoRGB(hue, 0.78F, 0.96F) & 16777215;
         } else {
            float wave = 0.5F + 0.5F * (float)Math.sin(t * 2.1);
            return lerpArgb(this.colorA, this.colorB, wave);
         }
      }
   }

   public int getDeepArgb() {
      if (!this.animated) {
         return this.colorB;
      } else {
         double t = System.currentTimeMillis() / 1000.0;
         if (this == RGB_CHROMA) {
            float hue = (float)((t * 0.14 + 0.18) % 1.0);
            return 0xFF000000 | Color.HSBtoRGB(hue, 0.8F, 0.78F) & 16777215;
         } else {
            float wave = 0.5F + 0.5F * (float)Math.sin(t * 2.1 + 1.4);
            return lerpArgb(this.colorB, this.colorA, wave);
         }
      }
   }

   public int getRgb() {
      return this.getArgb() & 16777215;
   }

   public NocturneAccent next() {
      NocturneAccent[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static NocturneAccent fromId(String id) {
      if (id == null) {
         return LUNAR;
      }

      for (NocturneAccent accent : values()) {
         if (accent.id.equalsIgnoreCase(id)) {
            return accent;
         }
      }

      return LUNAR;
   }

   private static int lerpArgb(int a, int b, float t) {
      int ar = a >>> 16 & 0xFF;
      int ag = a >>> 8 & 0xFF;
      int ab = a & 0xFF;
      int br = b >>> 16 & 0xFF;
      int bg = b >>> 8 & 0xFF;
      int bb = b & 0xFF;
      int r = Math.round(ar + (br - ar) * t);
      int g = Math.round(ag + (bg - ag) * t);
      int bl = Math.round(ab + (bb - ab) * t);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }
}
