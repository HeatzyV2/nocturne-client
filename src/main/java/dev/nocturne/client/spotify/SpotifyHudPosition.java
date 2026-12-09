package dev.nocturne.client.spotify;

public enum SpotifyHudPosition {
   TOP_LEFT("top_left", "Top Left"),
   TOP_RIGHT("top_right", "Top Right"),
   BOTTOM_LEFT("bottom_left", "Bottom Left"),
   BOTTOM_RIGHT("bottom_right", "Bottom Right");

   private final String id;
   private final String displayName;

   SpotifyHudPosition(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public SpotifyHudPosition next() {
      SpotifyHudPosition[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static SpotifyHudPosition fromId(String id) {
      if (id == null) {
         return TOP_LEFT;
      }

      for (SpotifyHudPosition pos : values()) {
         if (pos.id.equalsIgnoreCase(id)) {
            return pos;
         }
      }

      return TOP_LEFT;
   }
}
