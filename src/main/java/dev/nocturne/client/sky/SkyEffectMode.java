package dev.nocturne.client.sky;

public enum SkyEffectMode {
   NONE("none", "None"),
   SHOOTING_STARS("shooting_stars", "Shooting Stars"),
   TWINKLING_STARS("twinkling_stars", "Twinkling Stars"),
   AURORA_RIBBONS("aurora_ribbons", "Aurora Ribbons"),
   ALL("all", "All Effects");

   private final String id;
   private final String displayName;

   SkyEffectMode(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public SkyEffectMode next() {
      SkyEffectMode[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static SkyEffectMode fromId(String id) {
      if (id == null) {
         return SHOOTING_STARS;
      }

      for (SkyEffectMode mode : values()) {
         if (mode.id.equalsIgnoreCase(id)) {
            return mode;
         }
      }

      return SHOOTING_STARS;
   }
}
