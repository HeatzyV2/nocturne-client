package dev.nocturne.tags.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.model.TagIcon;
import dev.nocturne.tags.sync.CloudSyncManager;
import dev.nocturne.tags.sync.HierarchySyncManager;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public class NocturneTagsConfig {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static NocturneTagsConfig instance;
   private boolean enabled = true;
   private boolean capesEnabled = true;
   private boolean forceSelfThirdPersonNameTag = true;
   private boolean cloudSyncEnabled = true;
   private String cloudSyncApiUrl = "https://mantledb.sh/v2/nocturne_tags";
   private String hierarchyUrl = "https://gist.githubusercontent.com/TahaVFX/dca5af45020109516517ca38161e1cc3/raw/hierarchy.json";
   private String bracketPrefix = "[";
   private String bracketSuffix = "]";
   private List<CustomTag> tags = new ArrayList<>();

   public NocturneTagsConfig() {
      this.initDefaultTags();
   }

   public static NocturneTagsConfig getInstance() {
      if (instance == null) {
         instance = load();
      }

      return instance;
   }

   public void initDefaultTags() {
      this.tags.clear();
   }

   public static Path getConfigFilePath() {
      return FabricLoader.getInstance().getConfigDir().resolve("nocturne_tags").resolve("config.json");
   }

   public static NocturneTagsConfig load() {
      Path path = getConfigFilePath();
      if (Files.exists(path)) {
         try (Reader reader = Files.newBufferedReader(path)) {
            NocturneTagsConfig loaded = (NocturneTagsConfig)GSON.fromJson(reader, NocturneTagsConfig.class);
            if (loaded != null) {
               if (loaded.tags == null || loaded.tags.isEmpty()) {
                  loaded.initDefaultTags();
               }

               return loaded;
            }
         } catch (Exception e) {
            System.err.println("[NocturneTags] Failed to load config: " + e.getMessage());
         }
      }

      NocturneTagsConfig cfg = new NocturneTagsConfig();
      cfg.save();
      return cfg;
   }

   public void save() {
      Path path = getConfigFilePath();

      try {
         if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
         }

         try (Writer writer = Files.newBufferedWriter(path)) {
            GSON.toJson(this, writer);
         }

         CloudSyncManager.getInstance().publishLocalTags();
      } catch (Exception e) {
         System.err.println("[NocturneTags] Failed to save config: " + e.getMessage());
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      this.enabled = enabled;
   }

   public boolean isCapesEnabled() {
      return this.capesEnabled;
   }

   public void setCapesEnabled(boolean capesEnabled) {
      this.capesEnabled = capesEnabled;
   }

   public boolean isForceSelfThirdPersonNameTag() {
      return this.forceSelfThirdPersonNameTag;
   }

   public void setForceSelfThirdPersonNameTag(boolean forceSelfThirdPersonNameTag) {
      this.forceSelfThirdPersonNameTag = forceSelfThirdPersonNameTag;
   }

   public String getBracketPrefix() {
      return this.bracketPrefix;
   }

   public void setBracketPrefix(String bracketPrefix) {
      this.bracketPrefix = bracketPrefix != null ? bracketPrefix : "";
   }

   public String getBracketSuffix() {
      return this.bracketSuffix;
   }

   public void setBracketSuffix(String bracketSuffix) {
      this.bracketSuffix = bracketSuffix != null ? bracketSuffix : "";
   }

   public List<CustomTag> getTags() {
      return this.tags;
   }

   public void setTags(List<CustomTag> tags) {
      this.tags = tags != null ? tags : new ArrayList<>();
   }

   public void addTag(String name, int color, TagIcon icon) {
      this.tags.add(CustomTag.createCustomTag(name, color, icon));
      this.save();
   }

   public void removeTag(String id) {
      this.tags.removeIf(tag -> tag.getId().equals(id));
      this.save();
   }

   public void moveUp(int index) {
      if (index > 0 && index < this.tags.size()) {
         CustomTag temp = this.tags.get(index);
         this.tags.set(index, this.tags.get(index - 1));
         this.tags.set(index - 1, temp);
         this.save();
      }
   }

   public void moveDown(int index) {
      if (index >= 0 && index < this.tags.size() - 1) {
         CustomTag temp = this.tags.get(index);
         this.tags.set(index, this.tags.get(index + 1));
         this.tags.set(index + 1, temp);
         this.save();
      }
   }

   public boolean isCloudSyncEnabled() {
      return this.cloudSyncEnabled;
   }

   public void setCloudSyncEnabled(boolean cloudSyncEnabled) {
      this.cloudSyncEnabled = cloudSyncEnabled;
   }

   public String getCloudSyncApiUrl() {
      return this.cloudSyncApiUrl != null ? this.cloudSyncApiUrl : "https://mantledb.sh/v2/nocturne_tags";
   }

   public void setCloudSyncApiUrl(String cloudSyncApiUrl) {
      this.cloudSyncApiUrl = cloudSyncApiUrl != null ? cloudSyncApiUrl.trim() : "https://mantledb.sh/v2/nocturne_tags";
   }

   public String getHierarchyUrl() {
      return this.hierarchyUrl != null ? this.hierarchyUrl : "https://gist.githubusercontent.com/TahaVFX/dca5af45020109516517ca38161e1cc3/raw/hierarchy.json";
   }

   public void setHierarchyUrl(String hierarchyUrl) {
      this.hierarchyUrl = hierarchyUrl != null
         ? hierarchyUrl.trim()
         : "https://gist.githubusercontent.com/TahaVFX/dca5af45020109516517ca38161e1cc3/raw/hierarchy.json";
   }

   public Component buildDisplayNameWithTags(Component originalDisplayName, List<CustomTag> activeTags) {
      if (activeTags != null && !activeTags.isEmpty()) {
         MutableComponent compound = Component.empty();

         for (int i = 0; i < activeTags.size(); i++) {
            CustomTag tag = activeTags.get(i);
            compound.append(tag.toFormattedText(this.bracketPrefix, this.bracketSuffix));
            boolean isLast = i == activeTags.size() - 1;
            if (isLast) {
               if (originalDisplayName != null) {
                  if (tag.isIconOnly()) {
                     compound.append(Component.literal(" "));
                  } else {
                     compound.append(Component.literal(" "));
                  }
               }
            } else {
               compound.append(Component.literal(" "));
            }
         }

         if (originalDisplayName != null) {
            compound.append(originalDisplayName);
         }

         return compound;
      } else {
         return originalDisplayName;
      }
   }

   public Component buildFullPlayerDisplayName(Component originalDisplayName) {
      if (!this.enabled) {
         return originalDisplayName;
      }

      CustomTag factionTag = HierarchySyncManager.getInstance().getLocalFactionTag();
      return factionTag == null ? originalDisplayName : this.buildDisplayNameWithTags(originalDisplayName, List.of(factionTag));
   }
}
