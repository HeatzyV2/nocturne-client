package dev.nocturne.client.emote;

import dev.nocturne.client.emote.dance.Dance;
import dev.nocturne.client.emote.dance.Dance.Animation;

public enum EmoteType {
   NONE("none", "None"),
   MOTORCYCLE("motorcycle", "80s Chopper Bike"),
   WHEELCHAIR("wheelchair", "Wheelchair"),
   ELECTRIC_SCOOTER("electric_scooter", "Electric Scooter"),
   CASH_THRONE("cash_throne", "The Cash Throne"),
   RUSSIAN_ROULETTE("russian_roulette", "Russian Roulette"),
   // Dances ported from 67Client. Songs taken from real tracks are not shipped: those dances play silently.
   TAKE_THE_L("take_the_l", "Take the L", Dance.of(Animation.TAKE_THE_L, 150.0F, 25267L, false, null)),
   HOPPIN_DIH("hoppin_dih", "Hoppin dih", Dance.of(Animation.HOPPIN_DIH, 146.0F, 15045L, true, null)),
   WIZOX_BAN("wizox_ban", "Wizox ban this guy", Dance.of(Animation.WIZOX_BAN, 136.6F, 32000L, false, "sidewave")),
   FAREX_PULL_MY_PEARL("farex_pull_my_pearl", "Farex pull my pearl", Dance.of(Animation.FAREX_PULL_MY_PEARL, 128.4F, 13200L, false, "pulse_pop")),
   TWERKING("twerking", "Twerking", Dance.of(Animation.TWERKING, 145.0F, 14371L, false, null)),
   JERKING_OFF("jerking_off", "Jerking off", Dance.of(Animation.JERKING_OFF, 78.0F, 12000L, false, "confetti_buildup")),
   ORANGE_JUSTICE("orange_justice", "Orange justice", Dance.of(Animation.ORANGE_JUSTICE, 121.6F, 29433L, false, null)),
   PASSINHO_DO_JAMAL("passinho_do_jamal", "Passinho do jamal", Dance.of(Animation.PASSINHO_DO_JAMAL, 170.0F, 11433L, false, null)),
   LUSH_LIFE("lush_life", "Lush life", Dance.of(Animation.LUSH_LIFE, 98.0F, 14419L, false, null)),
   WHOLESOME_SHUFFLE("wholesome_shuffle", "Drdonutt wholesome moment", Dance.of(Animation.SHUFFLE, 124.0F, 38900L, true, "neon_shuffle")),
   // Two-player emotes, played by DuoEmotes.
   HIGH_FIVE("high_five", "High five"),
   FIST_BUMP("fist_bump", "Fist bump"),
   DUO_DANCE("duo_dance", "Waltz"),
   DUO_HUG("duo_hug", "Hug"),
   PIGGYBACK("piggyback", "Piggyback"),
   ROCK_PAPER_SCISSORS("rock_paper_scissors", "Rock paper scissors");

   private final String id;
   private final String displayName;
   private final Dance dance;

   EmoteType(String id, String displayName) {
      this(id, displayName, null);
   }

   EmoteType(String id, String displayName, Dance dance) {
      this.id = id;
      this.displayName = displayName;
      this.dance = dance;
   }

   /** The dance this emote plays, or null for vehicle and prop emotes. */
   public Dance dance() {
      return this.dance;
   }

   /** Needs a second player: never played alone, see DuoEmotes. */
   public boolean duo() {
      return this.ordinal() >= HIGH_FIVE.ordinal();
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
