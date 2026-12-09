package dev.nocturne.deathfx.gui;

import java.util.IdentityHashMap;
import java.util.Map;
import main.walksy.lib.core.render.gpu.WLTexture;
import main.walksy.lib.core.render.preview.PreviewEntityBlit;

public final class PreviewBlitBridge {
   private static final int MAX_PENDING = 16;
   private static final Map<Object, PreviewEntityBlit> PENDING = new IdentityHashMap<>();

   private PreviewBlitBridge() {
   }

   public static void register(Object state, PreviewEntityBlit blit) {
      if (state != null && blit != null) {
         if (PENDING.size() >= 16) {
            PENDING.clear();
         }

         PENDING.put(state, blit);
      }
   }

   public static boolean isPending(Object state) {
      return state != null && PENDING.containsKey(state);
   }

   public static boolean capture(Object state, WLTexture texture) {
      if (state == null) {
         return false;
      }

      PreviewEntityBlit blit = PENDING.remove(state);
      if (blit == null) {
         return false;
      }

      blit.texture(texture);
      return true;
   }

   public static void clear() {
      PENDING.clear();
   }
}
