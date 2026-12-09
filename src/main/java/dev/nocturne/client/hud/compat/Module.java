package dev.nocturne.client.hud.compat;

public final class Module {
   private final String id;

   Module(String id) {
      this.id = id;
   }

   /** The stored value of an element option, or null so the element keeps its default. */
   public ModuleSetting setting(String settingId) {
      String key = "opt." + this.id + "." + settingId;
      return HudConfig.get().has(key) ? new ModuleSetting(HudConfig.get().getConfig(key, "")) : null;
   }
}
