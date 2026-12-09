package dev.nocturne.client.module;

import dev.nocturne.client.module.impl.AssetsModule;
import dev.nocturne.client.module.impl.AuraModule;
import dev.nocturne.client.module.impl.BlockOutlineModule;
import dev.nocturne.client.module.impl.CrosshairModule;
import dev.nocturne.client.module.impl.CustomGlintModule;
import dev.nocturne.client.module.impl.CustomKnifeModule;
import dev.nocturne.client.module.impl.CustomSkyModule;
import dev.nocturne.client.module.impl.DeathAnimationsModule;
import dev.nocturne.client.module.impl.EmotesModule;
import dev.nocturne.client.module.impl.HudElementsModule;
import dev.nocturne.client.module.impl.SpotifyHudModule;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleRegistry {
   private static final ModuleRegistry INSTANCE = new ModuleRegistry();
   private final List<NocturneModule> modules = new ArrayList<>();
   private boolean initialized = false;

   private ModuleRegistry() {
   }

   public static ModuleRegistry getInstance() {
      return INSTANCE;
   }

   public synchronized void registerDefaults() {
      if (!this.initialized) {
         this.initialized = true;
         this.modules.add(new DeathAnimationsModule());
         this.modules.add(new HudElementsModule());
         this.modules.add(new SpotifyHudModule());
         this.modules.add(new CustomSkyModule());
         this.modules.add(new CustomGlintModule());
         this.modules.add(new EmotesModule());
         this.modules.add(new AuraModule());
         this.modules.add(new CustomKnifeModule());
         this.modules.add(new BlockOutlineModule());
         this.modules.add(new CrosshairModule());
         this.modules.add(new AssetsModule());
      }
   }

   public void register(NocturneModule module) {
      if (module != null && this.modules.stream().noneMatch(m -> m.id().equals(module.id()))) {
         this.modules.add(module);
      }
   }

   public List<NocturneModule> getModules() {
      return Collections.unmodifiableList(this.modules);
   }

   public NocturneModule findById(String id) {
      if (id != null) {
         for (NocturneModule module : this.modules) {
            if (module.id().equals(id)) {
               return module;
            }
         }
      }

      return this.modules.isEmpty() ? null : this.modules.get(0);
   }

   public int countFeatureModules() {
      int count = 0;

      for (NocturneModule module : this.modules) {
         if (module.hasMasterToggle()) {
            count++;
         }
      }

      return count;
   }

   public int countEnabledFeatureModules() {
      int count = 0;

      for (NocturneModule module : this.modules) {
         if (module.hasMasterToggle() && module.isEnabled()) {
            count++;
         }
      }

      return count;
   }
}
