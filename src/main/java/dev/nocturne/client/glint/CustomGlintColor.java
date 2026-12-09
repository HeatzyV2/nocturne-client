package dev.nocturne.client.glint;

public enum CustomGlintColor {
   CRIMSON("crimson", "Crimson", -1693627),
   RUBY("ruby", "Blood Ruby", -58827),
   VIOLET("violet", "Amethyst", -5219073),
   CYAN("cyan", "Neon Cyan", -13178113),
   EMERALD("emerald", "Emerald", -13834630),
   GOLD("gold", "Noir Gold", -16059),
   ROSE("rose", "Rose Pink", -41816),
   WHITE("white", "Pure White", -1);

   private final String id;
   private final String displayName;
   private final int argb;

   CustomGlintColor(String id, String displayName, int argb) {
      this.id = id;
      this.displayName = displayName;
      this.argb = argb;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getArgb() {
      return this.argb;
   }

   public CustomGlintColor next() {
      CustomGlintColor[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CustomGlintColor fromId(String id) {
      if (id == null) {
         return CRIMSON;
      }

      for (CustomGlintColor c : values()) {
         if (c.id.equalsIgnoreCase(id)) {
            return c;
         }
      }

      return CRIMSON;
   }
}
