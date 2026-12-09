package dev.nocturne.client.hud.compat;

import dev.nocturne.client.config.NocturneClientConfig;

public final class Platform {
   private Platform() {
   }

   public static HudConfig game() {
      return HudConfig.get();
   }

   /** The client accent colour, used for the HUD plates' tab and default element colours. */
   public static int accent() {
      try {
         return NocturneClientConfig.getInstance().getAccent().getArgb() | 0xFF000000;
      } catch (Throwable t) {
         return 0xFF6FE3FF;
      }
   }
}
