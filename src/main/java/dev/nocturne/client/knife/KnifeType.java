package dev.nocturne.client.knife;

import net.minecraft.resources.Identifier;

public enum KnifeType {
   NOCTURNE_CRIMSON_FANG("nocturne_crimson_fang", "Crimson Fang", true),
   NOCTURNE_NOIR_STILETTO("nocturne_noir_stiletto", "Noir Stiletto", true),
   NOCTURNE_VOID_BALISONG("nocturne_void_balisong", "Void Balisong", true),
   KARAMBIT_EMERALD("karambit_emerald", "Karambit Emerald", false),
   KARAMBIT_RUBY("karambit_ruby", "Karambit Ruby", false),
   KARAMBIT_SAPPHIRE("karambit_sapphire", "Karambit Sapphire", false),
   BUTTERFLY_EMERALD("butterfly_emerald", "Butterfly Emerald", false),
   BUTTERFLY_RUBY("butterfly_ruby", "Butterfly Ruby", false),
   BUTTERFLY_SAPPHIRE("butterfly_sapphire", "Butterfly Sapphire", false),
   BUTTERFLY_MARBLE_FADE("butterfly_marble_fade", "Butterfly Marble Fade", false),
   M9_EMERALD("m9_emerald", "M9 Emerald", false),
   M9_RUBY("m9_ruby", "M9 Ruby", false),
   M9_SAPPHIRE("m9_sapphire", "M9 Sapphire", false),
   KARAMBIT("karambit", "Karambit", false),
   BUTTERFLY("butterfly", "Butterfly Knife", false),
   M9_BAYONET("m9", "M9 Bayonet", false),
   BAYONET("bayonet", "Bayonet", false),
   TALON("talon", "Talon Knife", false),
   SKELETON("skeleton", "Skeleton Knife", false),
   STILETTO("stiletto", "Stiletto Knife", false),
   FALCHION("falchion", "Falchion Knife", false),
   FLIP("flip", "Flip Knife", false),
   BOWIE("bowie", "Bowie Knife", false),
   KUKRI("kukri", "Kukri Knife", false),
   HUNTSMAN("tactical", "Huntsman Knife", false),
   CLASSIC("css", "Classic Knife", false),
   URSUS("ursus", "Ursus Knife", false),
   GUT("gut", "Gut Knife", false),
   SURVIVAL("canis", "Survival Knife", false),
   PARACORD("cord", "Paracord Knife", false),
   NOMAD("outdoor", "Nomad Knife", false),
   NAVAJA("navaja", "Navaja Knife", false),
   DEFAULT_CT("default_ct", "CT Knife", false),
   DEFAULT_T("default_t", "T Knife", false);

   private final String id;
   private final String displayName;
   private final boolean nocturneOriginal;
   private final Identifier geoId;
   private final Identifier animId;
   private final Identifier textureId;
   private final Identifier slotTextureId;

   KnifeType(String id, String displayName, boolean nocturneOriginal) {
      this.id = id;
      this.displayName = displayName;
      this.nocturneOriginal = nocturneOriginal;
      this.geoId = Identifier.fromNamespaceAndPath("nocturne", "knives/geo/" + id + ".json");
      this.animId = Identifier.fromNamespaceAndPath("nocturne", "knives/anim/" + id + ".json");
      this.textureId = Identifier.fromNamespaceAndPath("nocturne", "textures/knives/" + id + ".png");
      this.slotTextureId = Identifier.fromNamespaceAndPath("nocturne", "textures/knives/slot/" + id + ".png");
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public boolean isNocturneOriginal() {
      return this.nocturneOriginal;
   }

   public Identifier getGeoId() {
      return this.geoId;
   }

   public Identifier getAnimId() {
      return this.animId;
   }

   public Identifier getTextureId() {
      return this.textureId;
   }

   public Identifier getSlotTextureId() {
      return this.slotTextureId;
   }

   public KnifeType next() {
      KnifeType[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static KnifeType fromId(String id) {
      if (id == null) {
         return NOCTURNE_CRIMSON_FANG;
      }

      for (KnifeType k : values()) {
         if (k.id.equalsIgnoreCase(id)) {
            return k;
         }
      }

      return NOCTURNE_CRIMSON_FANG;
   }
}
