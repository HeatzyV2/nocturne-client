package dev.nocturne.client.spotify;

public enum LyricLayoutMode {
   LINE("line", "Single Line"),
   LYRICS_FLOW("lyrics_flow", "Chill"),
   WORD_BY_WORD("word_by_word", "Word by Word"),
   HERO_WORDS("hero_words", "Hero Words"),
   HERO_TILTED("hero_tilted", "Hero Tilted"),
   MAGAZINE_STACK("magazine_stack", "Magazine Stack"),
   SCATTER_3D("scatter_3d", "3D Scatter");

   private final String id;
   private final String displayName;

   LyricLayoutMode(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public LyricLayoutMode next() {
      LyricLayoutMode[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static LyricLayoutMode fromId(String id) {
      if (id == null) {
         return LINE;
      }

      for (LyricLayoutMode mode : values()) {
         if (mode.id.equalsIgnoreCase(id)) {
            return mode;
         }
      }

      return LINE;
   }
}
