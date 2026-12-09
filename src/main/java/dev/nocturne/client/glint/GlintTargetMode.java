package dev.nocturne.client.glint;

public enum GlintTargetMode {
   BOTH("both", "Items & Armor"),
   ITEMS("items", "Items Only"),
   ARMOR("armor", "Armor Only");

   private final String id;
   private final String displayName;

   GlintTargetMode(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public GlintTargetMode next() {
      GlintTargetMode[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static GlintTargetMode fromId(String id) {
      if (id == null) {
         return BOTH;
      }

      for (GlintTargetMode m : values()) {
         if (m.id.equalsIgnoreCase(id)) {
            return m;
         }
      }

      return BOTH;
   }
}
