package dev.nocturne.tags.sync;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.model.TagIcon;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class CloudSyncManager {
   private static final long CACHE_TTL_MS = 60000L;
   private static final long PUBLISH_DEBOUNCE_MS = 600L;
   private static CloudSyncManager instance;
   private final Gson gson = new Gson();
   private final HttpClient httpClient;
   private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "NocturneTags-CloudSync");
      t.setDaemon(true);
      return t;
   });
   private final Map<UUID, CloudSyncManager.CachedPlayerTags> cache = new ConcurrentHashMap<>();
   private final Set<UUID> pendingFetches = ConcurrentHashMap.newKeySet();
   private final AtomicBoolean publishScheduled = new AtomicBoolean(false);

   public CloudSyncManager() {
      this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).followRedirects(Redirect.NORMAL).build();
   }

   public static synchronized CloudSyncManager getInstance() {
      if (instance == null) {
         instance = new CloudSyncManager();
      }

      return instance;
   }

   public boolean isEnabled() {
      NocturneTagsConfig config = NocturneTagsConfig.getInstance();
      return config.isEnabled() && config.isCloudSyncEnabled();
   }

   public void clearCache() {
      this.cache.clear();
      this.pendingFetches.clear();
   }

   public void onJoinServer() {
      if (this.isEnabled()) {
         this.scheduler.schedule(this::publishLocalTagsNow, 2L, TimeUnit.SECONDS);
      }
   }

   public void publishLocalTags() {
      if (this.isEnabled()) {
         if (this.publishScheduled.compareAndSet(false, true)) {
            this.scheduler.schedule(() -> {
               this.publishScheduled.set(false);
               this.publishLocalTagsNow();
            }, 600L, TimeUnit.MILLISECONDS);
         }
      }
   }

   public void publishLocalTagsNow() {
      if (this.isEnabled()) {
         Minecraft client = Minecraft.getInstance();
         if (client != null && client.player != null) {
            UUID playerUuid = client.player.getUUID();
            if (playerUuid != null) {
               String playerName = client.player.getScoreboardName();
               NocturneTagsConfig config = NocturneTagsConfig.getInstance();
               String apiUrl = config.getCloudSyncApiUrl();
               if (apiUrl != null && !apiUrl.isBlank()) {
                  List<CustomTag> activeTags = config.getTags().stream().filter(CustomTag::isEnabled).toList();
                  JsonObject payload = new JsonObject();
                  payload.addProperty("uuid", playerUuid.toString());
                  payload.addProperty("username", playerName);
                  payload.addProperty("updatedAt", System.currentTimeMillis());
                  JsonArray tagsArray = new JsonArray();

                  for (CustomTag tag : activeTags) {
                     JsonObject tagObj = new JsonObject();
                     tagObj.addProperty("name", tag.getName());
                     tagObj.addProperty("color", tag.getColor());
                     tagObj.addProperty("icon", tag.getIcon().name());
                     tagObj.addProperty("enabled", tag.isEnabled());
                     tagsArray.add(tagObj);
                  }

                  payload.add("tags", tagsArray);
                  String jsonString = this.gson.toJson(payload);
                  String targetUrl = this.cleanUrl(apiUrl, playerUuid);

                  try {
                     HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(targetUrl))
                        .header("Content-Type", "application/json")
                        .header("User-Agent", "NocturneTags-Fabric/1.0")
                        .timeout(Duration.ofSeconds(6L))
                        .POST(BodyPublishers.ofString(jsonString, StandardCharsets.UTF_8))
                        .build();
                     this.httpClient.sendAsync(request, BodyHandlers.ofString()).thenAccept(response -> {
                        if (response.statusCode() >= 200 && response.statusCode() < 300) {
                           this.cache.put(playerUuid, new CloudSyncManager.CachedPlayerTags(activeTags, System.currentTimeMillis()));
                        }
                     }).exceptionally(ex -> null);
                  } catch (Exception var12) {
                  }
               }
            }
         }
      }
   }

   public List<CustomTag> getOrFetchTags(UUID playerUuid, String playerName) {
      if (this.isEnabled() && playerUuid != null) {
         Minecraft client = Minecraft.getInstance();
         if (client != null && client.player != null && playerUuid.equals(client.player.getUUID())) {
            return Collections.emptyList();
         }

         CloudSyncManager.CachedPlayerTags cached = this.cache.get(playerUuid);
         long now = System.currentTimeMillis();
         if (cached != null) {
            if (now - cached.timestamp > 60000L && !this.pendingFetches.contains(playerUuid)) {
               this.fetchRemoteTags(playerUuid, playerName);
            }

            return cached.tags;
         } else {
            if (!this.pendingFetches.contains(playerUuid)) {
               this.fetchRemoteTags(playerUuid, playerName);
            }

            return Collections.emptyList();
         }
      } else {
         return Collections.emptyList();
      }
   }

   private void fetchRemoteTags(UUID playerUuid, String playerName) {
      NocturneTagsConfig config = NocturneTagsConfig.getInstance();
      String apiUrl = config.getCloudSyncApiUrl();
      if (apiUrl != null && !apiUrl.isBlank()) {
         this.pendingFetches.add(playerUuid);
         String targetUrl = this.cleanUrl(apiUrl, playerUuid);

         try {
            HttpRequest request = HttpRequest.newBuilder()
               .uri(URI.create(targetUrl))
               .header("Accept", "application/json")
               .header("User-Agent", "NocturneTags-Fabric/1.0")
               .timeout(Duration.ofSeconds(5L))
               .GET()
               .build();
            this.httpClient.sendAsync(request, BodyHandlers.ofString()).thenAccept(response -> {
               this.pendingFetches.remove(playerUuid);
               if (response.statusCode() == 200) {
                  List<CustomTag> parsedTags = this.parseTagsJson(response.body());
                  this.cache.put(playerUuid, new CloudSyncManager.CachedPlayerTags(parsedTags, System.currentTimeMillis()));
               } else {
                  this.cache.put(playerUuid, new CloudSyncManager.CachedPlayerTags(Collections.emptyList(), System.currentTimeMillis()));
               }
            }).exceptionally(exx -> {
               this.pendingFetches.remove(playerUuid);
               this.cache.put(playerUuid, new CloudSyncManager.CachedPlayerTags(Collections.emptyList(), System.currentTimeMillis() - 60000L + 60000L));
               return null;
            });
         } catch (Exception ex) {
            this.pendingFetches.remove(playerUuid);
         }
      }
   }

   private List<CustomTag> parseTagsJson(String json) {
      if (json != null && !json.isBlank()) {
         try {
            JsonObject obj = (JsonObject)this.gson.fromJson(json, JsonObject.class);
            if (obj != null && obj.has("tags")) {
               JsonArray array = obj.getAsJsonArray("tags");
               List<CustomTag> result = new ArrayList<>();

               for (JsonElement el : array) {
                  if (el.isJsonObject()) {
                     JsonObject tagObj = el.getAsJsonObject();
                     String name = tagObj.has("name") ? tagObj.get("name").getAsString() : "";
                     int color = tagObj.has("color") ? tagObj.get("color").getAsInt() : 16777215;
                     String iconName = tagObj.has("icon") ? tagObj.get("icon").getAsString() : "NONE";
                     boolean enabled = !tagObj.has("enabled") || tagObj.get("enabled").getAsBoolean();
                     if (enabled) {
                        TagIcon icon = TagIcon.fromName(iconName);
                        result.add(CustomTag.createCustomTag(name, color, icon));
                     }
                  }
               }

               return result;
            } else {
               return Collections.emptyList();
            }
         } catch (Exception e) {
            return Collections.emptyList();
         }
      } else {
         return Collections.emptyList();
      }
   }

   private String cleanUrl(String base, UUID uuid) {
      String trimmed = base.trim();
      return trimmed.endsWith("/") ? trimmed + uuid.toString() : trimmed + "/" + uuid.toString();
   }

   public Component buildDisplayNameWithTags(Component originalDisplayName, List<CustomTag> tags) {
      return NocturneTagsConfig.getInstance().buildDisplayNameWithTags(originalDisplayName, tags);
   }

   private record CachedPlayerTags(List<CustomTag> tags, long timestamp) {
   }
}
