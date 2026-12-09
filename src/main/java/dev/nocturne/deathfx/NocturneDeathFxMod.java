package dev.nocturne.deathfx;

import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.keybind.KeybindManager;
import dev.nocturne.deathfx.render.corpse.DeadPlayerManager;
import main.walksy.lib.core.WalksyLib;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.style.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

public final class NocturneDeathFxMod implements ClientModInitializer {
   public static final String MOD_ID = "nocturne_fx";
   private static boolean enforcedUiDefaults = false;

   public void onInitializeClient() {
      enforceDarkUiAndSuppressToasts();
      DeathAnimationsConfig.getInstance();
      KeybindManager.register();
      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         if (!enforcedUiDefaults) {
            enforceDarkUiAndSuppressToasts();
            if (WalksyLib.getInstanceOrNull() != null) {
               enforcedUiDefaults = true;
            }
         }

         KeybindManager.tick(client);
         DeadPlayerManager.getInstance().tickClient(client);
      });
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> DeadPlayerManager.getInstance().clearAll());
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> DeadPlayerManager.getInstance().clearAll());
   }

   private static void enforceDarkUiAndSuppressToasts() {
      WalksyLibPanelScreen.THEME = Theme.DARK;
      WalksyLib lib = WalksyLib.getInstanceOrNull();
      if (lib != null) {
         lib.getAppearancePage().setLightMode(false);
         lib.getModUpdates().stopChecking();
      }
   }
}
