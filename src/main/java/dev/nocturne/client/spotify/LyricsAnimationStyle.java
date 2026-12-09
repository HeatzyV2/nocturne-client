package dev.nocturne.client.spotify;

public enum LyricsAnimationStyle {
   SLIDE_UP("slide_up", "Slide Up"),
   BOUNCE_POP("bounce_pop", "Bounce Pop"),
   WAVE_DRIFT("wave_drift", "Wave Drift"),
   ZOOM_GLOW("zoom_glow", "Zoom Glow"),
   TYPEWRITER("typewriter", "Typewriter"),
   IMPACT("impact", "Impact"),
   RAINBOW("rainbow", "Rainbow"),
   DISTORTION("distortion", "Jelly Bubble"),
   WORD_PER_WORD("word_per_word", "Word per Word"),
   WAVY("wavy", "Wavy"),
   WORD_SCATTER("word_scatter", "Word Scatter"),
   WAVE_CASCADE("wave_cascade", "Wave Cascade"),
   SWAY_FLOAT("sway_float", "Sway & Float"),
   PULSE_BEAT("pulse_beat", "Pulse Beat");

   private final String id;
   private final String displayName;

   LyricsAnimationStyle(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public LyricsAnimationStyle next() {
      LyricsAnimationStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static LyricsAnimationStyle fromId(String id) {
      if (id == null) {
         return SLIDE_UP;
      }

      for (LyricsAnimationStyle style : values()) {
         if (style.id.equalsIgnoreCase(id)) {
            return style;
         }
      }

      return SLIDE_UP;
   }
}
