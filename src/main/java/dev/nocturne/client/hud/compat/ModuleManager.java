package dev.nocturne.client.hud.compat;

public final class ModuleManager {
   private ModuleManager() {
   }

   public static boolean active(String moduleId) {
      return HudConfig.get().active(moduleId);
   }

   public static Module byId(String moduleId) {
      return new Module(moduleId);
   }
}
