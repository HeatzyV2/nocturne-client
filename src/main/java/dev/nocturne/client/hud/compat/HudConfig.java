package dev.nocturne.client.hud.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;

/** Key/value store of the HUD layer: element toggles, positions, scales and element options. */
public final class HudConfig {
   private static final HudConfig INSTANCE = new HudConfig();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   /** Elements shown on a fresh install. */
   // FPS, coordinates, keystrokes, armour, effects and CPS already exist as Nocturne modules: off by default here.
   private static final Set<String> DEFAULT_ON = Set.of();
   private final Map<String, String> values = new TreeMap<>();
   /** {@link #active} answers, asked for every element on every frame; emptied when a value changes. */
   private final Map<String, Boolean> active = new HashMap<>();
   private boolean loaded;
   private boolean dirty;

   private HudConfig() {
   }

   public static HudConfig get() {
      INSTANCE.ensureLoaded();
      return INSTANCE;
   }

   private Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("nocturne-hud.json");
   }

   private void ensureLoaded() {
      if (!this.loaded) {
         this.loaded = true;
         Path f = this.file();
         if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f, StandardCharsets.UTF_8)) {
               Map<String, String> m = GSON.fromJson(r, new TypeToken<Map<String, String>>() {}.getType());
               if (m != null) {
                  this.values.putAll(m);
               }
            } catch (Exception ignored) {
            }
         }
      }
   }

   public String getConfig(String key, String def) {
      String v = this.values.get(key);
      return v == null ? def : v;
   }

   public boolean has(String key) {
      return this.values.containsKey(key);
   }

   public void setConfig(String key, String value) {
      this.active.clear();
      if (value == null) {
         this.dirty |= this.values.remove(key) != null;
      } else if (!value.equals(this.values.put(key, value))) {
         this.dirty = true;
      }
   }

   public boolean enabled(String moduleId) {
      String v = this.values.get("enabled." + moduleId);
      return v == null ? DEFAULT_ON.contains(moduleId) : Boolean.parseBoolean(v);
   }

   public void setEnabled(String moduleId, boolean on) {
      this.setConfig("enabled." + moduleId, Boolean.toString(on));
   }

   public boolean active(String moduleId) {
      Boolean known = this.active.get(moduleId);
      if (known == null) {
         known = moduleId.startsWith("hud_") && this.masterEnabled() && this.enabled(moduleId);
         this.active.put(moduleId, known);
      }
      return known;
   }

   public boolean masterEnabled() {
      return Boolean.parseBoolean(this.getConfig("master", "true"));
   }

   public void setMasterEnabled(boolean on) {
      this.setConfig("master", Boolean.toString(on));
   }

   public void save() {
      if (this.dirty) {
         this.dirty = false;
         try {
            Files.createDirectories(this.file().getParent());
            try (Writer w = Files.newBufferedWriter(this.file(), StandardCharsets.UTF_8)) {
               GSON.toJson(this.values, w);
            }
         } catch (Exception ignored) {
         }
      }
   }

   public String translate(String key, Object... args) {
      return Tr.lookup(key, args);
   }
}
