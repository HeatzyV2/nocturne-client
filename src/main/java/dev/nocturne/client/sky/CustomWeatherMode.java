package dev.nocturne.client.sky;

public enum CustomWeatherMode {
   SERVER("default", "Server Default"),
   CLEAR("clear", "Clear"),
   RAIN("rain", "Rain"),
   THUNDER("thunder", "Thunderstorm"),
   SNOW("snow", "Snow"),
   BLIZZARD("blizzard", "Blizzard"),
   EMBERS("embers", "Embers"),
   PETALS("petals", "Cherry Petals"),
   FIREFLIES("fireflies", "Fireflies");

   private final String id;
   private final String displayName;

   CustomWeatherMode(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public CustomWeatherMode next() {
      CustomWeatherMode[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CustomWeatherMode fromId(String id) {
      if (id == null) {
         return SERVER;
      }

      for (CustomWeatherMode mode : values()) {
         if (mode.id.equalsIgnoreCase(id)) {
            return mode;
         }
      }

      return SERVER;
   }
}
