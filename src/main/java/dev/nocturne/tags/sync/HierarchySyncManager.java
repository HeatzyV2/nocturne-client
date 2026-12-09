package dev.nocturne.tags.sync;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.suggestion.Suggestion;
import com.mojang.brigadier.suggestion.Suggestions;
import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.model.TagIcon;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.phys.AABB;

public class HierarchySyncManager {
   private static final long REFRESH_INTERVAL_SECONDS = 60L;
   private static HierarchySyncManager instance;
   private final Gson gson = new Gson();
   private final HttpClient httpClient;
   private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread t = new Thread(r, "Nocturne-HierarchySync");
      t.setDaemon(true);
      return t;
   });
   private final Map<String, HierarchySyncManager.FactionMember> uuidToMember = new ConcurrentHashMap<>();
   private final Map<String, HierarchySyncManager.FactionMember> usernameToMember = new ConcurrentHashMap<>();
   private final Map<String, HierarchySyncManager.FactionRole> roles = new ConcurrentHashMap<>();
   private static final Texture CAPE_BLACK = new ResourceTexture(
      Identifier.fromNamespaceAndPath("nocturne_tags", "cape_black"), Identifier.fromNamespaceAndPath("nocturne_tags", "textures/capes/cape_black.png")
   );
   private static final Texture CAPE_PURPLE = new ResourceTexture(
      Identifier.fromNamespaceAndPath("nocturne_tags", "cape_purple"), Identifier.fromNamespaceAndPath("nocturne_tags", "textures/capes/cape_purple.png")
   );
   private static final Texture CAPE_RED = new ResourceTexture(
      Identifier.fromNamespaceAndPath("nocturne_tags", "cape_red"), Identifier.fromNamespaceAndPath("nocturne_tags", "textures/capes/cape_red.png")
   );
   private static final int PROBE_ID_MIN = 77700;
   private static final int PROBE_ID_MAX = 77999;
   private static final long PROBE_ONLINE_TTL_MS = 25000L;
   private final Map<String, Long> probedOnlineMembers = new ConcurrentHashMap<>();
   private final Map<String, Long> disconnectedCooldownUntil = new ConcurrentHashMap<>();
   private final Map<Integer, String> pendingProbePrefixes = new ConcurrentHashMap<>();
   private final Map<String, PlayerInfo> syntheticTabEntries = new ConcurrentHashMap<>();
   private int probeTickCounter = 0;
   private int probeStepIndex = 0;
   private int verifyOnlineIndex = 0;
   private int joinCooldownTicks = 100;
   private int nextProbeCompletionId = 77700;

   public HierarchySyncManager() {
      this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).followRedirects(Redirect.NORMAL).build();
      this.loadBundledDefaultHierarchy();
      this.scheduler.scheduleAtFixedRate(this::fetchLatestFromRemote, 5L, 60L, TimeUnit.SECONDS);
   }

   public static synchronized HierarchySyncManager getInstance() {
      if (instance == null) {
         instance = new HierarchySyncManager();
      }

      return instance;
   }

   private void loadBundledDefaultHierarchy() {
      try (InputStream is = this.getClass().getResourceAsStream("/assets/nocturne_tags/hierarchy.json")) {
         if (is != null) {
            try (InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
               JsonObject root = (JsonObject)this.gson.fromJson(reader, JsonObject.class);
               this.parseHierarchyData(root);
            }
         }
      } catch (Exception var9) {
      }
   }

   public void fetchLatestFromRemote() {
      NocturneTagsConfig config = NocturneTagsConfig.getInstance();
      String url = config.getHierarchyUrl();
      if (url != null && !url.isBlank() && !url.startsWith("bundled://")) {
         try {
            String fetchUrl = url.trim();
            if (!fetchUrl.contains("?")) {
               fetchUrl = fetchUrl + "?t=" + System.currentTimeMillis();
            } else {
               fetchUrl = fetchUrl + "&t=" + System.currentTimeMillis();
            }

            HttpRequest request = HttpRequest.newBuilder()
               .uri(URI.create(fetchUrl))
               .header("Accept", "application/json")
               .header("Cache-Control", "no-cache, no-store, must-revalidate")
               .header("Pragma", "no-cache")
               .header("User-Agent", "NocturneTags-Fabric/1.0")
               .timeout(Duration.ofSeconds(6L))
               .GET()
               .build();
            this.httpClient.sendAsync(request, BodyHandlers.ofString(StandardCharsets.UTF_8)).thenAccept(response -> {
               if (response.statusCode() == 200) {
                  try {
                     String body = response.body().trim();
                     body = this.sanitizeJson(body);
                     JsonObject root = (JsonObject)this.gson.fromJson(body, JsonObject.class);
                     this.parseHierarchyData(root);
                  } catch (Exception e) {
                     System.err.println("[Nocturne] JSON parse error: " + e.getMessage());
                  }
               }
            }).exceptionally(ex -> null);
         } catch (Exception var5) {
         }
      }
   }

   private String sanitizeJson(String body) {
      if (body == null) {
         return "{}";
      }

      body = body.trim();
      int firstOpen = body.indexOf(123);
      if (firstOpen == -1) {
         return body;
      }

      int openCount = 0;
      int closeIndex = -1;
      boolean inQuotes = false;
      boolean escape = false;

      for (int i = firstOpen; i < body.length(); i++) {
         char c = body.charAt(i);
         if (escape) {
            escape = false;
         } else if (c == '\\') {
            escape = true;
         } else if (c == '"') {
            inQuotes = !inQuotes;
         } else if (!inQuotes) {
            if (c == '{') {
               openCount++;
            } else if (c == '}') {
               if (--openCount == 0) {
                  closeIndex = i;
                  break;
               }
            }
         }
      }

      return closeIndex != -1 ? body.substring(firstOpen, closeIndex + 1) : body;
   }

   private void parseHierarchyData(JsonObject root) {
      if (root != null) {
         if (root.has("roles") && root.get("roles").isJsonObject()) {
            JsonObject rolesObj = root.getAsJsonObject("roles");

            for (Entry<String, JsonElement> entry : rolesObj.entrySet()) {
               String roleId = entry.getKey();
               if (entry.getValue().isJsonObject()) {
                  JsonObject r = entry.getValue().getAsJsonObject();
                  String tagText = r.has("tagText") ? r.get("tagText").getAsString() : roleId;
                  int color = r.has("color") ? r.get("color").getAsInt() : 16755200;
                  String iconName = r.has("icon") ? r.get("icon").getAsString() : "MOON";
                  String cape = r.has("cape") ? r.get("cape").getAsString().trim() : null;
                  TagIcon icon = TagIcon.fromName(iconName);
                  String upperKey = roleId.toUpperCase(Locale.ROOT);
                  HierarchySyncManager.FactionRole factionRole = new HierarchySyncManager.FactionRole(roleId, tagText, color, icon, cape);
                  this.roles.put(upperKey, factionRole);
                  if (upperKey.equals("CONFRERE")) {
                     this.roles.putIfAbsent("CONFRERES", factionRole);
                  } else if (upperKey.equals("CONFRERES")) {
                     this.roles.putIfAbsent("CONFRERE", factionRole);
                  }
               }
            }
         }

         if (root.has("members") && root.get("members").isJsonObject()) {
            JsonObject membersObj = root.getAsJsonObject("members");
            Map<String, HierarchySyncManager.FactionMember> newUuidMap = new HashMap<>();
            Map<String, HierarchySyncManager.FactionMember> newNameMap = new HashMap<>();

            for (Entry<String, JsonElement> entry : membersObj.entrySet()) {
               String rawKey = entry.getKey().trim();
               if (entry.getValue().isJsonObject()) {
                  JsonObject m = entry.getValue().getAsJsonObject();
                  String username = m.has("username") ? m.get("username").getAsString().trim() : "";
                  String roleId = m.has("role") ? m.get("role").getAsString().trim().toUpperCase(Locale.ROOT) : "";
                  String cape = m.has("cape") ? m.get("cape").getAsString().trim() : null;
                  HierarchySyncManager.FactionMember member = new HierarchySyncManager.FactionMember(rawKey, username, roleId, cape);
                  String normalizedUuid = rawKey.replace("-", "").toLowerCase(Locale.ROOT);
                  newUuidMap.put(normalizedUuid, member);
                  newUuidMap.put(rawKey.toLowerCase(Locale.ROOT), member);
                  if (!username.isEmpty()) {
                     newNameMap.put(username.toLowerCase(Locale.ROOT), member);
                  }
               }
            }

            this.uuidToMember.clear();
            this.uuidToMember.putAll(newUuidMap);
            this.usernameToMember.clear();
            this.usernameToMember.putAll(newNameMap);
         }
      }
   }

   public CustomTag getFactionTag(UUID uuid, String username) {
      HierarchySyncManager.FactionMember member = null;
      if (uuid != null) {
         String uuidStr = uuid.toString().toLowerCase(Locale.ROOT);
         String rawUuid = uuidStr.replace("-", "");
         member = this.uuidToMember.get(uuidStr);
         if (member == null) {
            member = this.uuidToMember.get(rawUuid);
         }
      }

      if (member == null && username != null && !username.isBlank()) {
         member = this.usernameToMember.get(username.trim().toLowerCase(Locale.ROOT));
      }

      if (member == null) {
         return null;
      }

      HierarchySyncManager.FactionRole role = this.roles.get(member.roleId.toUpperCase(Locale.ROOT));
      if (role == null) {
         role = new HierarchySyncManager.FactionRole(member.roleId, member.roleId, 16755200, TagIcon.MOON);
      }

      return CustomTag.createCustomTag(role.tagText(), role.color(), role.icon());
   }

   public CustomTag getLocalFactionTag() {
      Minecraft client = Minecraft.getInstance();
      return client != null && client.player != null ? this.getFactionTag(client.player.getUUID(), client.player.getScoreboardName()) : null;
   }

   public Texture getCapeTextureAsset(UUID uuid, String username) {
      HierarchySyncManager.FactionMember member = this.resolveMember(uuid, username, null);
      if (member != null && member.roleId() != null) {
         String roleKey = member.roleId().toUpperCase(Locale.ROOT);
         String customCape = member.cape();
         if (customCape == null || customCape.isEmpty()) {
            HierarchySyncManager.FactionRole role = this.roles.get(roleKey);
            if (role != null && role.cape() != null && !role.cape().isEmpty()) {
               customCape = role.cape();
            }
         }

         if (customCape != null && !customCape.isEmpty()) {
            return switch (customCape.toUpperCase(Locale.ROOT)) {
               case "BLACK", "NOIR" -> CAPE_BLACK;
               case "PURPLE", "VIOLET" -> CAPE_PURPLE;
               case "RED", "ROUGE" -> CAPE_RED;
               case "NONE", "AUCUNE" -> null;
               default -> null;
            };
         } else {
            return switch (roleKey) {
               case "PARRAIN", "CONSIGLIERE", "VICE_CONSI", "SEGUNDO" -> CAPE_BLACK;
               case "CAPO" -> CAPE_PURPLE;
               case "SOLDAT" -> CAPE_RED;
               default -> null;
            };
         }
      } else {
         return null;
      }
   }

   public HierarchySyncManager.FactionMember resolveMember(UUID uuid, String username, Component displayName) {
      HierarchySyncManager.FactionMember member = null;
      if (uuid != null) {
         String uuidStr = uuid.toString().toLowerCase(Locale.ROOT);
         String rawUuid = uuidStr.replace("-", "");
         member = this.uuidToMember.get(uuidStr);
         if (member == null) {
            member = this.uuidToMember.get(rawUuid);
         }
      }

      if (member == null && username != null && !username.isBlank()) {
         member = this.usernameToMember.get(username.trim().toLowerCase(Locale.ROOT));
      }

      if (member == null && displayName != null) {
         String clean = stripLegacyCodes(displayName.getString());
         if (!clean.isBlank()) {
            for (Entry<String, HierarchySyncManager.FactionMember> entry : this.usernameToMember.entrySet()) {
               String mName = entry.getValue().username();
               if (mName != null && !mName.isEmpty() && containsUsernameToken(clean, mName)) {
                  member = entry.getValue();
                  break;
               }
            }
         }
      }

      return member;
   }

   public int getMemberPriority(UUID uuid, String username, Component displayName) {
      HierarchySyncManager.FactionMember member = this.resolveMember(uuid, username, displayName);
      if (member != null && member.roleId() != null) {
         return switch (member.roleId().toUpperCase(Locale.ROOT)) {
            case "PARRAIN" -> 1;
            case "CONSIGLIERE" -> 2;
            case "SEGUNDO" -> 3;
            case "VICE_CONSI" -> 4;
            case "CAPO" -> 5;
            case "SOLDAT" -> 6;
            case "TRUSTED" -> 7;
            case "CONFRERE", "CONFRERES" -> 8;
            default -> 50;
         };
      } else {
         return 1000;
      }
   }

   public CustomTag getFactionTagForTab(UUID uuid, String username, Component displayName) {
      HierarchySyncManager.FactionMember member = this.resolveMember(uuid, username, displayName);
      if (member == null) {
         return null;
      }

      HierarchySyncManager.FactionRole role = this.roles.get(member.roleId().toUpperCase(Locale.ROOT));
      if (role == null) {
         role = new HierarchySyncManager.FactionRole(member.roleId(), member.roleId(), 16755200, TagIcon.MOON);
      }

      return CustomTag.createCustomTag(role.tagText(), role.color(), role.icon());
   }

   public void resetOnlineTracking() {
      this.probedOnlineMembers.clear();
      this.disconnectedCooldownUntil.clear();
      this.pendingProbePrefixes.clear();
      this.probeTickCounter = 0;
      this.probeStepIndex = 0;
      this.verifyOnlineIndex = 0;
      this.joinCooldownTicks = 100;
      this.nextProbeCompletionId = 77700;
   }

   public void onPlayerDisconnected(UUID uuid, String username) {
      long cooldownUntil = System.currentTimeMillis() + 8000L;
      HierarchySyncManager.FactionMember member = this.resolveMember(uuid, username, null);
      if (member != null && member.username() != null) {
         String lower = member.username().toLowerCase(Locale.ROOT);
         this.probedOnlineMembers.remove(lower);
         this.disconnectedCooldownUntil.put(lower, cooldownUntil);
      }

      if (username != null && !username.isEmpty()) {
         String lower = username.toLowerCase(Locale.ROOT);
         this.probedOnlineMembers.remove(lower);
         this.disconnectedCooldownUntil.put(lower, cooldownUntil);
      }
   }

   public void onSystemChatMessage(String rawMessage) {
      if (rawMessage != null && !rawMessage.isEmpty()) {
         String clean = stripLegacyCodes(rawMessage);
         String lowerMsg = clean.toLowerCase(Locale.ROOT);
         if (lowerMsg.contains("left the game") || lowerMsg.contains("disconnected") || lowerMsg.contains("quitté")) {
            long cooldownUntil = System.currentTimeMillis() + 8000L;

            for (HierarchySyncManager.FactionMember member : this.usernameToMember.values()) {
               String mName = member.username();
               if (mName != null && !mName.isEmpty() && containsUsernameToken(clean, mName)) {
                  String lower = mName.toLowerCase(Locale.ROOT);
                  this.probedOnlineMembers.remove(lower);
                  this.disconnectedCooldownUntil.put(lower, cooldownUntil);
               }
            }
         }
      }
   }

   public void tickOnlineMemberProbe(Minecraft client) {
      if (client != null && client.player != null && client.player.connection != null) {
         if (NocturneTagsConfig.getInstance().isEnabled()) {
            if (this.joinCooldownTicks > 0) {
               this.joinCooldownTicks--;
            } else if (client.player.connection.getListedOnlinePlayers().size() < 50) {
               this.probedOnlineMembers.clear();
            } else if (!(client.screen instanceof ChatScreen)) {
               this.probeTickCounter++;
               boolean tabHeld = client.options != null && client.options.keyPlayerList.isDown();
               int interval = tabHeld ? 8 : 14;
               if (this.probeTickCounter >= interval) {
                  this.probeTickCounter = 0;
                  String command = null;
                  String queriedPrefix = null;
                  if (!this.probedOnlineMembers.isEmpty() && this.probeStepIndex % 2 == 1) {
                     List<String> currentOnline = new ArrayList<>(this.probedOnlineMembers.keySet());
                     if (!currentOnline.isEmpty()) {
                        String targetMember = currentOnline.get(this.verifyOnlineIndex % currentOnline.size());
                        this.verifyOnlineIndex++;
                        int len = Math.min(3, targetMember.length());
                        queriedPrefix = targetMember.substring(0, len).toLowerCase(Locale.ROOT);
                        command = "/pay " + queriedPrefix;
                     }
                  }

                  if (command == null) {
                     List<String> prefixes = new ArrayList<>();
                     Set<String> seenPrefixes = new LinkedHashSet<>();

                     for (HierarchySyncManager.FactionMember m : this.usernameToMember.values()) {
                        String u = m.username();
                        if (u != null && !u.isEmpty()) {
                           int len = Math.min(2, u.length());
                           String p = u.substring(0, len).toLowerCase(Locale.ROOT);
                           seenPrefixes.add(p);
                        }
                     }

                     prefixes.addAll(seenPrefixes);
                     int totalSteps = 2 + prefixes.size() * 2;
                     if (totalSteps <= 0) {
                        return;
                     }

                     int step = this.probeStepIndex / 2 % totalSteps;
                     if (step == 0) {
                        command = "/pay ";
                        queriedPrefix = "";
                     } else if (step == 1) {
                        command = "/msg ";
                        queriedPrefix = "";
                     } else {
                        int idx = step - 2;
                        if (idx < prefixes.size()) {
                           queriedPrefix = prefixes.get(idx);
                           command = "/pay " + queriedPrefix;
                        } else {
                           queriedPrefix = prefixes.get(idx - prefixes.size());
                           command = "/msg " + queriedPrefix;
                        }
                     }
                  }

                  this.probeStepIndex++;
                  int completionId = this.nextProbeCompletionId++;
                  if (this.nextProbeCompletionId > 77999) {
                     this.nextProbeCompletionId = 77700;
                  }

                  this.pendingProbePrefixes.put(completionId, queriedPrefix);
                  client.player.connection.send(new ServerboundCommandSuggestionPacket(completionId, command));
               }
            }
         }
      }
   }

   public boolean onCommandSuggestionsReceived(int completionId, Suggestions suggestions) {
      long now = System.currentTimeMillis();
      Set<String> matchedMembersInPacket = new HashSet<>();
      if (suggestions != null && suggestions.getList() != null) {
         for (Suggestion s : suggestions.getList()) {
            if (s != null && s.getText() != null) {
               String text = stripLegacyCodes(s.getText()).trim();
               if (!text.isEmpty()) {
                  int lastSpace = text.lastIndexOf(32);
                  if (lastSpace != -1 && lastSpace + 1 < text.length()) {
                     text = text.substring(lastSpace + 1).trim();
                  }

                  String lower = text.toLowerCase(Locale.ROOT);
                  Long cooldown = this.disconnectedCooldownUntil.get(lower);
                  if ((cooldown == null || now >= cooldown) && this.usernameToMember.containsKey(lower)) {
                     this.probedOnlineMembers.put(lower, now);
                     matchedMembersInPacket.add(lower);
                  }
               }
            }
         }
      }

      if (completionId >= 77700 && completionId <= 77999) {
         String prefix = this.pendingProbePrefixes.remove(completionId);
         if (prefix != null && !prefix.isEmpty() && suggestions != null) {
            for (Entry<String, HierarchySyncManager.FactionMember> entry : this.usernameToMember.entrySet()) {
               String memberLower = entry.getKey();
               if (memberLower.startsWith(prefix) && !matchedMembersInPacket.contains(memberLower)) {
                  this.probedOnlineMembers.remove(memberLower);
               }
            }
         }

         return true;
      } else {
         return false;
      }
   }

   public List<PlayerInfo> collectTabEntriesWithOnlineHierarchy(Minecraft client) {
      ClientPacketListener networkHandler = client.player.connection;
      Collection<PlayerInfo> listed = networkHandler.getListedOnlinePlayers();
      List<PlayerInfo> combined = new ArrayList<>(listed);
      Set<UUID> presentUuids = new HashSet<>();
      Set<String> presentLowerNames = new HashSet<>();

      for (PlayerInfo entry : listed) {
         if (entry.getProfile() != null) {
            if (entry.getProfile().id() != null) {
               presentUuids.add(entry.getProfile().id());
            }

            if (entry.getProfile().name() != null) {
               presentLowerNames.add(entry.getProfile().name().toLowerCase(Locale.ROOT));
            }
         }

         HierarchySyncManager.FactionMember resolved = this.resolveMember(
            entry.getProfile() != null ? entry.getProfile().id() : null,
            entry.getProfile() != null ? entry.getProfile().name() : null,
            entry.getTabListDisplayName()
         );
         if (resolved != null && resolved.username() != null) {
            presentLowerNames.add(resolved.username().toLowerCase(Locale.ROOT));
         }
      }

      Set<UUID> worldUuids = new HashSet<>();
      Set<String> worldLowerNames = new HashSet<>();
      if (client.level != null) {
         for (AbstractClientPlayer p : client.level.players()) {
            if (p.getUUID() != null) {
               worldUuids.add(p.getUUID());
            }

            String n = p.getScoreboardName();
            if (n != null) {
               worldLowerNames.add(n.toLowerCase(Locale.ROOT));
            }
         }
      }

      long now = System.currentTimeMillis();

      for (HierarchySyncManager.FactionMember member : this.usernameToMember.values()) {
         if (member.username() != null && !member.username().isEmpty()) {
            String lowerName = member.username().toLowerCase(Locale.ROOT);
            UUID memberUuid = this.parseUuidSafe(member.uuid(), member.username());
            if (!presentLowerNames.contains(lowerName) && (memberUuid == null || !presentUuids.contains(memberUuid))) {
               Long cooldown = this.disconnectedCooldownUntil.get(lowerName);
               if (cooldown == null || now >= cooldown) {
                  PlayerInfo unlistedEntry = memberUuid != null ? networkHandler.getPlayerInfo(memberUuid) : null;
                  if (unlistedEntry == null) {
                     unlistedEntry = networkHandler.getPlayerInfoIgnoreCase(member.username());
                  }

                  boolean isLocalPlayer = memberUuid != null && memberUuid.equals(client.player.getUUID())
                     || member.username().equalsIgnoreCase(client.player.getScoreboardName());
                  boolean inPlayerList = unlistedEntry != null;
                  boolean inWorld = memberUuid != null && worldUuids.contains(memberUuid) || worldLowerNames.contains(lowerName);
                  Long probeTime = this.probedOnlineMembers.get(lowerName);
                  boolean inCommandProbe = probeTime != null && now - probeTime <= 25000L;
                  if (isLocalPlayer || inPlayerList || inWorld || inCommandProbe) {
                     PlayerInfo entryToUse = unlistedEntry;
                     if (entryToUse == null && memberUuid != null && networkHandler.getSeenPlayers() != null) {
                        entryToUse = networkHandler.getSeenPlayers().get(memberUuid);
                     }

                     if (entryToUse == null) {
                        UUID finalUuid = memberUuid != null
                           ? memberUuid
                           : UUID.nameUUIDFromBytes(("OfflinePlayer:" + member.username()).getBytes(StandardCharsets.UTF_8));
                        entryToUse = this.syntheticTabEntries
                           .computeIfAbsent(lowerName, k -> new PlayerInfo(new GameProfile(finalUuid, member.username()), false));
                     }

                     combined.add(entryToUse);
                     presentLowerNames.add(lowerName);
                     if (memberUuid != null) {
                        presentUuids.add(memberUuid);
                     }
                  }
               }
            }
         }
      }

      return combined;
   }

   private UUID parseUuidSafe(String rawUuid, String fallbackUsername) {
      if (rawUuid != null && !rawUuid.isBlank()) {
         String trimmed = rawUuid.trim();

         try {
            if (trimmed.contains("-")) {
               return UUID.fromString(trimmed);
            }

            if (trimmed.length() == 32) {
               String dashed = trimmed.substring(0, 8)
                  + "-"
                  + trimmed.substring(8, 12)
                  + "-"
                  + trimmed.substring(12, 16)
                  + "-"
                  + trimmed.substring(16, 20)
                  + "-"
                  + trimmed.substring(20, 32);
               return UUID.fromString(dashed);
            }
         } catch (Exception var5) {
         }
      }

      return UUID.nameUUIDFromBytes(("OfflinePlayer:" + fallbackUsername).getBytes(StandardCharsets.UTF_8));
   }

   public boolean hasCustomServerPlaqueAbove(Entity player) {
      if (player != null && player.level() != null) {
         String playerName = player.getScoreboardName();
         if (playerName != null && !playerName.isEmpty()) {
            AABB searchBox = player.getBoundingBox().inflate(1.5, 3.0, 1.5);

            for (Entity other : player.level().getEntities(player, searchBox)) {
               if (other instanceof TextDisplay textDisplay) {
                  Component t = textDisplay.getText();
                  if (t != null && containsUsernameToken(stripLegacyCodes(t.getString()), playerName)) {
                     return true;
                  }
               } else if (other.hasCustomName()
                  && other.getCustomName() != null
                  && containsUsernameToken(stripLegacyCodes(other.getCustomName().getString()), playerName)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public Component applyFactionTagToText(Component originalText) {
      if (originalText == null) {
         return null;
      }

      NocturneTagsConfig config = NocturneTagsConfig.getInstance();
      if (!config.isEnabled()) {
         return originalText;
      }

      String raw = originalText.getString();
      if (raw != null && !raw.isBlank()) {
         if (raw.indexOf(57345) == -1 && raw.indexOf(57346) == -1 && raw.indexOf(57347) == -1 && raw.indexOf(57348) == -1) {
            String clean = stripLegacyCodes(raw);
            String[] lines = clean.split("\n", -1);
            int matchedLineIdx = -1;
            CustomTag matchedTag = null;

            for (int i = 0; i < lines.length; i++) {
               String line = lines[i].trim();
               if (!line.isEmpty() && line.length() <= 64) {
                  CustomTag tag = this.findTagForLine(line);
                  if (tag != null) {
                     matchedLineIdx = i;
                     matchedTag = tag;
                     break;
                  }
               }
            }

            if (matchedTag != null && matchedLineIdx != -1) {
               MutableComponent tagFormatted = matchedTag.toFormattedText(config.getBracketPrefix(), config.getBracketSuffix());
               MutableComponent prefix = Component.empty().append(tagFormatted).append(Component.literal(matchedTag.isIconOnly() ? " " : " "));
               if (matchedLineIdx == 0) {
                  return Component.empty().append(prefix).append(originalText);
               }

               MutableComponent rebuilt = Component.empty();
               int targetNewlines = matchedLineIdx;
               int[] newlineCounter = new int[]{0};
               boolean[] inserted = new boolean[]{false};
               originalText.visit((style, part) -> {
                  if (part == null || part.isEmpty()) {
                     return Optional.empty();
                  }

                  if (inserted[0]) {
                     rebuilt.append(Component.literal(part).setStyle(style));
                     return Optional.empty();
                  }

                  int searchFrom = 0;

                  while (searchFrom < part.length()) {
                     int nlPos = part.indexOf(10, searchFrom);
                     if (nlPos == -1) {
                        rebuilt.append(Component.literal(part.substring(searchFrom)).setStyle(style));
                        break;
                     }

                     rebuilt.append(Component.literal(part.substring(searchFrom, nlPos + 1)).setStyle(style));
                     newlineCounter[0]++;
                     searchFrom = nlPos + 1;
                     if (newlineCounter[0] == targetNewlines && !inserted[0]) {
                        rebuilt.append(prefix);
                        inserted[0] = true;
                        if (searchFrom < part.length()) {
                           rebuilt.append(Component.literal(part.substring(searchFrom)).setStyle(style));
                        }
                        break;
                     }
                  }

                  return Optional.empty();
               }, Style.EMPTY);
               return rebuilt;
            } else {
               return originalText;
            }
         } else {
            return originalText;
         }
      } else {
         return originalText;
      }
   }

   private CustomTag findTagForLine(String line) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.level != null) {
         for (AbstractClientPlayer p : client.level.players()) {
            String liveName = p.getScoreboardName();
            if (liveName != null && !liveName.isEmpty() && containsUsernameToken(line, liveName)) {
               CustomTag tag = this.getFactionTag(p.getUUID(), liveName);
               if (tag != null) {
                  return tag;
               }
            }
         }
      }

      for (Entry<String, HierarchySyncManager.FactionMember> entry : this.usernameToMember.entrySet()) {
         HierarchySyncManager.FactionMember member = entry.getValue();
         String memberName = member.username();
         if (memberName != null && !memberName.isEmpty() && containsUsernameToken(line, memberName)) {
            HierarchySyncManager.FactionRole role = this.roles.get(member.roleId().toUpperCase(Locale.ROOT));
            if (role == null) {
               role = new HierarchySyncManager.FactionRole(member.roleId(), member.roleId(), 16755200, TagIcon.MOON);
            }

            return CustomTag.createCustomTag(role.tagText(), role.color(), role.icon());
         }
      }

      return null;
   }

   public static boolean containsUsernameToken(String line, String username) {
      if (line != null && username != null && !username.isEmpty() && line.length() >= username.length()) {
         String lowerLine = line.toLowerCase(Locale.ROOT);
         String lowerUser = username.toLowerCase(Locale.ROOT);
         int fromIndex = 0;

         while (fromIndex <= lowerLine.length() - lowerUser.length()) {
            int idx = lowerLine.indexOf(lowerUser, fromIndex);
            if (idx == -1) {
               return false;
            }

            int end = idx + lowerUser.length();
            boolean beforeOk = idx == 0 || !isMcUsernameChar(lowerLine.charAt(idx - 1));
            boolean afterOk = end == lowerLine.length() || !isMcUsernameChar(lowerLine.charAt(end));
            boolean isChatColon = end < lowerLine.length() && lowerLine.charAt(end) == ':';
            if (beforeOk && afterOk && !isChatColon) {
               return true;
            }

            fromIndex = idx + 1;
         }

         return false;
      } else {
         return false;
      }
   }

   private static boolean isMcUsernameChar(char c) {
      return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_';
   }

   private static String stripLegacyCodes(String input) {
      if (input != null && input.indexOf(167) != -1) {
         StringBuilder sb = new StringBuilder(input.length());

         for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == 167 && i + 1 < input.length()) {
               i++;
            } else {
               sb.append(c);
            }
         }

         return sb.toString();
      } else {
         return input != null ? input : "";
      }
   }

   public record FactionMember(String uuid, String username, String roleId, String cape) {
      public FactionMember(String uuid, String username, String roleId) {
         this(uuid, username, roleId, null);
      }
   }

   public record FactionRole(String id, String tagText, int color, TagIcon icon, String cape) {
      public FactionRole(String id, String tagText, int color, TagIcon icon) {
         this(id, tagText, color, icon, null);
      }
   }
}
