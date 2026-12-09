package dev.nocturne.deathfx.config;

import java.util.Locale;

public enum DeathAnimationType {
   CLASSIC("classic", "Classic"),
   GUNSHOT("gunshot", "Gunshot Death"),
   CRUCIFIXION("crucifixion", "Crucifixion"),
   COLLAPSE("collapse", "Collapse"),
   NETHERITE_SWORD("netherite_sword", "Netherite Sword"),
   RUBY_TREE("ruby_tree", "Ruby Tree"),
   BLACK_HOLE("black_hole", "Black Hole"),
   THUNDERSTORM("thunderstorm", "Thunderstorm"),
   REAPER("reaper", "Grim Reaper"),
   EVOKER("evoker", "Evoker Spell"),
   LAST_CIGAR("last_cigar", "The Last Cigar"),
   NOIR_EXECUTION("noir_execution", "Noir Execution"),
   GRAVEYARD("graveyard", "The Graveyard");

   private final String id;
   private final String displayName;

   DeathAnimationType(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public DeathAnimationType next() {
      DeathAnimationType[] values = values();
      int idx = (this.ordinal() + 1) % values.length;
      if (values[idx] == REAPER) {
         idx = (idx + 1) % values.length;
      }

      return values[idx];
   }

   public DeathAnimationType previous() {
      DeathAnimationType[] values = values();
      int idx = (this.ordinal() - 1 + values.length) % values.length;
      if (values[idx] == REAPER) {
         idx = (idx - 1 + values.length) % values.length;
      }

      return values[idx];
   }

   public static DeathAnimationType fromId(String id) {
      if (id != null && !id.isBlank()) {
         String normalized = id.trim().toLowerCase(Locale.ROOT);
         if ("reaper".equals(normalized)) {
            return GUNSHOT;
         }

         for (DeathAnimationType type : values()) {
            if (type != REAPER && (type.id.equals(normalized) || type.name().toLowerCase(Locale.ROOT).equals(normalized))) {
               return type;
            }
         }

         return GUNSHOT;
      } else {
         return GUNSHOT;
      }
   }
}
