package dev.nocturne.client.aura;

public enum AuraStyle {
   GLOWING_ORBS("floating_orbs", "Glowing Orbs"),
   GALAXY_VORTEX("galaxy_roblox", "Galaxy Vortex"),
   HOLO_WINGS("holo_wings", "Holographic Wings"),
   LUMINOUS_HALO("luminous_halo", "Luminous Halo"),
   CELESTIAL_RIBBON("celestial_ribbon", "Celestial Ribbon"),
   SAKURA_SLASH("sakura_slash", "Sakura & Slash");

   private final String id;
   private final String displayName;

   AuraStyle(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public AuraStyle next() {
      AuraStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static AuraStyle fromId(String id) {
      if (id == null) {
         return GLOWING_ORBS;
      }

      for (AuraStyle s : values()) {
         if (s.id.equalsIgnoreCase(id)) {
            return s;
         }
      }

      return GLOWING_ORBS;
   }
}
