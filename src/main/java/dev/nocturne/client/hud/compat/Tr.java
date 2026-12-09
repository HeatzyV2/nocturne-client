package dev.nocturne.client.hud.compat;

import java.util.Map;

/** French labels of the HUD readouts. */
public final class Tr {
   private static final Map<String, String> FR = Map.ofEntries(
      Map.entry("nocturne.hud.armor_points", "armure"),
      Map.entry("nocturne.hud.no_combo", "Pas de combo"),
      Map.entry("nocturne.hud.combo", "Combo %s"),
      Map.entry("nocturne.hud.combo_one", "%s coup"),
      Map.entry("nocturne.hud.playtime", "Temps de jeu %s"),
      Map.entry("nocturne.hud.reach", "Portée %s"),
      Map.entry("nocturne.hud.singleplayer", "Solo"),
      Map.entry("nocturne.hud.sprinting", "Sprint"),
      Map.entry("nocturne.hud.sprinting_toggled", "Sprint (toggle)"),
      Map.entry("nocturne.hud.sneaking", "Accroupi"),
      Map.entry("nocturne.hud.sneaking_toggled", "Accroupi (toggle)"),
      Map.entry("nocturne.perf.advice.low_fps", "FPS bas : baisse les réglages vidéo"),
      Map.entry("nocturne.perf.advice.stutter", "Saccades : ferme les applis, donne plus de RAM"),
      Map.entry("nocturne.perf.advice.far_view", "FPS bas : baisse la distance de rendu")
   );

   private Tr() {
   }

   static String lookup(String key, Object... args) {
      String t = FR.get(key);
      if (t == null) {
         return null;
      }
      try {
         return args == null || args.length == 0 ? t : String.format(t, args);
      } catch (RuntimeException e) {
         return t;
      }
   }

   public static String of(String key, Object... args) {
      // Follow the client's selected language when Nocturne knows the key.
      if (dev.nocturne.client.i18n.Lang.has(key)) {
         return dev.nocturne.client.i18n.Lang.t(key, args);
      }
      String t = lookup(key, args);
      return t == null ? key : t;
   }

   public static String orDefault(String key, String fallback) {
      String t = lookup(key);
      return t == null ? fallback : t;
   }
}
