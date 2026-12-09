package dev.nocturne.client.emote;

public enum EmoteType {
   NONE("none", "None"),
   MOTORCYCLE("motorcycle", "80s Chopper Bike"),
   WHEELCHAIR("wheelchair", "Wheelchair"),
   ELECTRIC_SCOOTER("electric_scooter", "Electric Scooter"),
   CASH_THRONE("cash_throne", "The Cash Throne"),
   RUSSIAN_ROULETTE("russian_roulette", "Russian Roulette");

   private final String id;
   private final String displayName;

   EmoteType(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public static EmoteType fromId(String id) {
      if (id == null) {
         return NONE;
      }

      for (EmoteType t : values()) {
         if (t.id.equalsIgnoreCase(id)) {
            return t;
         }
      }

      return NONE;
   }
}
