package dev.nocturne.client.hud.compat;

public final class ModuleManager {
   private ModuleManager() {
   }

   public static boolean active(String moduleId) {
      HudConfig cfg = HudConfig.get();
      return moduleId.startsWith("hud_") ? cfg.masterEnabled() && cfg.enabled(moduleId) : false;
   }

   public static Module byId(String moduleId) {
      return new Module(moduleId);
   }
}
