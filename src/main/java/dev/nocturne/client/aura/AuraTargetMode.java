package dev.nocturne.client.aura;

public enum AuraTargetMode {
   SELF("self", "Self Only"),
   OTHERS("others", "Other Players"),
   ALL("all", "Self & Others");

   private final String id;
   private final String displayName;

   AuraTargetMode(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public boolean includesSelf() {
      return this == SELF || this == ALL;
   }

   public boolean includesOthers() {
      return this == OTHERS || this == ALL;
   }

   public AuraTargetMode next() {
      AuraTargetMode[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static AuraTargetMode fromId(String id) {
      if (id == null) {
         return SELF;
      }

      for (AuraTargetMode m : values()) {
         if (m.id.equalsIgnoreCase(id)) {
            return m;
         }
      }

      return SELF;
   }
}
