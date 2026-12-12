package dev.nocturne.client;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.ChatHudEditor;
import dev.nocturne.client.module.ModuleRegistry;
import dev.nocturne.client.module.NocturneModule;
import dev.nocturne.client.spotify.SpotifyHudRenderer;
import main.walksy.lib.api.event.WalksyLibEvents;
import main.walksy.lib.core.WalksyLib;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.style.Theme;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NocturneClientMod implements ClientModInitializer {
   public static final String MOD_ID = "nocturne";
   public static final String CLIENT_NAME = "Nocturne Client";
   public static final String CLIENT_VERSION = "1.1";
   public static final Logger LOGGER = LoggerFactory.getLogger("Nocturne Client");
   private static boolean enforcedUiDefaults = false;

   public void onInitializeClient() {
      enforceDarkUiAndSuppressToasts();
      NocturneClientConfig.getInstance();
      ModuleRegistry registry = ModuleRegistry.getInstance();
      registry.registerDefaults();

      for (NocturneModule module : registry.getModules()) {
         module.init();
      }

      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         dev.nocturne.client.module.ported.PortedSync.onClientTick();
         if (!enforcedUiDefaults) {
            enforceDarkUiAndSuppressToasts();
            if (WalksyLib.getInstanceOrNull() != null) {
               enforcedUiDefaults = true;
            }
         }

         for (NocturneModule modulex : registry.getModules()) {
            modulex.onClientTick(client);
         }
      });
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
         for (NocturneModule modulex : registry.getModules()) {
            modulex.onWorldJoin(client);
         }
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         for (NocturneModule modulex : registry.getModules()) {
            modulex.onWorldDisconnect(client);
         }
      });
      ChatHudEditor.init();
      dev.nocturne.client.online.ServerAttest.register();
      dev.nocturne.client.hud.NocturneHud.init();
      WalksyLibEvents.RENDER_HUD.register((graphics, deltaTracker) -> {
         boolean chat = ChatHudEditor.isEditing();
         dev.nocturne.client.hud.NocturneHud.render(graphics);
         SpotifyHudRenderer.render(graphics, chat);
         if (chat) {
            ChatHudEditor.renderOverlay(graphics);
         }
      });
      LOGGER.info("[Nocturne Client] Initialized with {} modules.", registry.countFeatureModules());
   }

   private static void enforceDarkUiAndSuppressToasts() {
      WalksyLibPanelScreen.THEME = Theme.DARK;
      WalksyLib lib = WalksyLib.getInstanceOrNull();
      if (lib != null) {
         lib.getAppearancePage().setLightMode(false);
         try {
            // No WalksyLib update checks or "new version" toasts: Nocturne ships its own copy of the library.
            if (Boolean.TRUE.equals(lib.getAppearancePage().updateChecksOption().getValue())) {
               lib.getAppearancePage().updateChecksOption().setValue(false);
            }
         } catch (RuntimeException | LinkageError e) {
            LOGGER.warn("Could not switch off WalksyLib update checks", e);
         }
         lib.getModUpdates().stopChecking();
      }
   }
}
