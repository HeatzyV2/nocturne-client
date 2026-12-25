package dev.nocturne.client.emote;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.emote.dance.Dances;
import java.security.SecureRandom;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class EmoteManager {
   private static final EmoteManager INSTANCE = new EmoteManager();
   private static final long HEARTBEAT_MS = 25000L;
   private static final long REMOTE_TIMEOUT_MS = 60000L;
   public static final long ROULETTE_DURATION_MS = 6400L;
   private final SecureRandom secureRng = new SecureRandom();
   private final EmoteSyncClient syncClient = new EmoteSyncClient();
   private final Map<UUID, EmoteManager.PlayerEmoteState> statesByUuid = new ConcurrentHashMap<>();
   private final Map<String, EmoteManager.PlayerEmoteState> statesByName = new ConcurrentHashMap<>();
   private final Map<Integer, EmoteManager.PlayerEmoteState> statesByEntityId = new ConcurrentHashMap<>();
   private EmoteType localEmote = EmoteType.NONE;
   private boolean localOutcomeFlag = false;
   private Vec3 throneAnchor = null;
   private long lastHeartbeatMs = 0L;

   private EmoteManager() {
   }

   public static EmoteManager getInstance() {
      return INSTANCE;
   }

   public EmoteType getLocalEmote() {
      return this.localEmote;
   }

   public boolean isSyncConnected() {
      return this.syncClient.isConnected();
   }

   /** Sends a two-player invitation or its answer; the callback runs on the client thread. */
   void sendDuo(EmoteType type, UUID to, String action, java.util.function.Consumer<dev.nocturne.client.online.Backend.Response> done) {
      this.syncClient.sendDuo(type, to, action, done);
   }

   /** Forgets what a player was playing without telling the others: a two-player emote takes over for everyone. */
   void endQuietly(UUID uuid) {
      this.statesByUuid.remove(uuid);
      this.statesByName.values().removeIf(st -> st.uuid.equals(uuid));
      this.statesByEntityId.values().removeIf(st -> st.uuid.equals(uuid));
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getUUID().equals(uuid) && this.localEmote != EmoteType.NONE) {
         this.localEmote = EmoteType.NONE;
         this.throneAnchor = null;
         Dances.onLocalEmote(EmoteType.NONE);
      }
   }

   public void setLocalEmote(EmoteType type) {
      EmoteType safe = type == null || type.duo() ? EmoteType.NONE : type;
      this.localEmote = safe;
      this.throneAnchor = null;
      boolean outcome = safe == EmoteType.RUSSIAN_ROULETTE && this.secureRng.nextInt(6) == 0;
      this.localOutcomeFlag = outcome;
      Dances.onLocalEmote(safe);
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null) {
         UUID selfId = mc.player.getUUID();
         DuoEmotes.stop(selfId);
         if (safe == EmoteType.NONE) {
            this.statesByUuid.remove(selfId);
            this.statesByEntityId.remove(mc.player.getId());
         } else {
            EmoteManager.PlayerEmoteState st = new EmoteManager.PlayerEmoteState(selfId, safe, System.currentTimeMillis(), true, outcome);
            st.lastX = mc.player.getX();
            st.lastZ = mc.player.getZ();
            st.lastYaw = mc.player.getVisualRotationYInDegrees();
            this.statesByUuid.put(selfId, st);
            this.statesByEntityId.put(mc.player.getId(), st);
            if (safe == EmoteType.CASH_THRONE) {
               this.throneAnchor = mc.player.position();
            }
         }

         this.lastHeartbeatMs = System.currentTimeMillis();
         this.syncClient.broadcast(selfId, mc.player.getName().getString(), safe, outcome);
      }
   }

   public void toggleLocalEmote(EmoteType type) {
      if (this.localEmote == type && type != EmoteType.RUSSIAN_ROULETTE) {
         this.setLocalEmote(EmoteType.NONE);
      } else {
         this.setLocalEmote(type);
      }
   }

   public void onWorldJoin(Minecraft mc) {
      Dances.onLocalEmote(EmoteType.NONE);
      DuoEmotes.clear();
      this.statesByUuid.clear();
      this.statesByName.clear();
      this.statesByEntityId.clear();
      this.localEmote = EmoteType.NONE;
      this.localOutcomeFlag = false;
      this.throneAnchor = null;
      String serverKey = "singleplayer";
      if (mc != null) {
         ServerData entry = mc.getCurrentServer();
         if (entry != null && entry.ip != null && !entry.ip.isBlank()) {
            serverKey = roomKey(entry.ip);
         }
      }

      this.syncClient.connectForServer(serverKey, this::onRemoteEmoteReceived);
   }

   /**
    * The same server typed differently ("Play.Example.com.", "play.example.com:25565") must give the same room,
    * or players on it never see each other's emotes.
    */
   static String roomKey(String address) {
      net.minecraft.client.multiplayer.resolver.ServerAddress parsed = net.minecraft.client.multiplayer.resolver.ServerAddress.parseString(address.trim());
      String host = parsed.getHost().toLowerCase(Locale.ROOT);
      while (host.endsWith(".")) host = host.substring(0, host.length() - 1);
      if (host.isEmpty()) return address.trim().toLowerCase(Locale.ROOT);
      return parsed.getPort() == 25565 ? host : host + ":" + parsed.getPort();
   }

   public void onWorldDisconnect() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null && this.localEmote != EmoteType.NONE) {
         this.syncClient.broadcast(mc.player.getUUID(), mc.player.getName().getString(), EmoteType.NONE, false);
      }

      this.syncClient.disconnect();
      Dances.onLocalEmote(EmoteType.NONE);
      DuoEmotes.clear();
      this.statesByUuid.clear();
      this.statesByName.clear();
      this.statesByEntityId.clear();
      this.localEmote = EmoteType.NONE;
      this.localOutcomeFlag = false;
      this.throneAnchor = null;
   }

   private void onRemoteEmoteReceived(UUID uuid, String playerName, EmoteType type, boolean outcomeFlag) {
      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.player == null || !mc.player.getUUID().equals(uuid)) {
         String normName = playerName != null && !playerName.isBlank() ? playerName.toLowerCase(Locale.ROOT) : null;
         mc.execute(() -> DuoEmotes.stop(uuid));
         if (type == EmoteType.NONE || type.duo()) {
            this.statesByUuid.remove(uuid);
            if (normName != null) {
               this.statesByName.remove(normName);
            }
         } else {
            long now = System.currentTimeMillis();
            EmoteManager.PlayerEmoteState updated = this.statesByUuid.compute(uuid, (id, existing) -> {
               if (existing != null && existing.type == type && type != EmoteType.RUSSIAN_ROULETTE) {
                  existing.lastUpdateMs = now;
                  return (EmoteManager.PlayerEmoteState)existing;
               } else {
                  return new EmoteManager.PlayerEmoteState(uuid, type, now, false, outcomeFlag);
               }
            });
            if (normName != null && updated != null) {
               this.statesByName.put(normName, updated);
            }
         }
      }
   }

   public void tick(Minecraft mc) {
      if (mc != null && mc.level != null && mc.player != null) {
         long now = System.currentTimeMillis();
         Dances.tick(mc, this);
         DuoEmotes.tick(mc);
         if (this.localEmote != EmoteType.NONE && NocturneClientConfig.getInstance().isEmoteSneakToStop() && mc.player.isShiftKeyDown()) {
            this.setLocalEmote(EmoteType.NONE);
         }

         if (this.localEmote == EmoteType.CASH_THRONE && this.throneAnchor != null) {
            double distSq = mc.player.position().distanceToSqr(this.throneAnchor);
            if (distSq > 0.16 || !mc.player.onGround() && mc.player.getDeltaMovement().y > 0.15) {
               this.setLocalEmote(EmoteType.NONE);
            }
         }

         if (this.localEmote == EmoteType.RUSSIAN_ROULETTE) {
            EmoteManager.PlayerEmoteState selfSt = this.statesByUuid.get(mc.player.getUUID());
            if (selfSt != null && now - selfSt.startedAtMs >= 6400L) {
               this.setLocalEmote(EmoteType.NONE);
            }
         }

         if (this.localEmote != EmoteType.NONE && this.localEmote != EmoteType.RUSSIAN_ROULETTE && now - this.lastHeartbeatMs >= 25000L) {
            this.lastHeartbeatMs = now;
            this.syncClient.broadcast(mc.player.getUUID(), mc.player.getName().getString(), this.localEmote, this.localOutcomeFlag);
         }

         this.statesByUuid.entrySet().removeIf(e -> {
            EmoteManager.PlayerEmoteState stx = e.getValue();
            return stx.type == EmoteType.RUSSIAN_ROULETTE && now - stx.startedAtMs >= 6400L ? true : Dances.finished(stx, now) || !stx.isLocal && now - stx.lastUpdateMs > 60000L;
         });
         this.statesByName.entrySet().removeIf(e -> {
            EmoteManager.PlayerEmoteState stx = e.getValue();
            return stx.type == EmoteType.RUSSIAN_ROULETTE && now - stx.startedAtMs >= 6400L ? true : Dances.finished(stx, now) || !stx.isLocal && now - stx.lastUpdateMs > 60000L;
         });
         this.statesByEntityId.clear();

         for (AbstractClientPlayer player : mc.level.players()) {
            EmoteManager.PlayerEmoteState st = this.statesByUuid.get(player.getUUID());
            if (st == null && player.getName() != null) {
               st = this.statesByName.get(player.getName().getString().toLowerCase(Locale.ROOT));
            }

            if (st != null && st.type != EmoteType.NONE) {
               this.statesByEntityId.put(player.getId(), st);
               double dx = player.getX() - st.lastX;
               double dz = player.getZ() - st.lastZ;
               float dist = (float)Math.sqrt(dx * dx + dz * dz);
               st.wheelAngleRad += dist * 2.8F;
               float yaw = player.getVisualRotationYInDegrees();
               float yawDelta = Mth.wrapDegrees(yaw - st.lastYaw);
               float targetLean = Mth.clamp(yawDelta * 1.8F, -18.0F, 18.0F);
               st.leanDeg = st.leanDeg + (targetLean - st.leanDeg) * 0.25F;
               boolean canWheelie = st.type == EmoteType.MOTORCYCLE || st.type == EmoteType.ELECTRIC_SCOOTER || st.type == EmoteType.WHEELCHAIR;
               boolean wheelieActive = canWheelie && NocturneClientConfig.getInstance().isEmoteWheelieEnabled() && player.isSprinting();
               float targetWheelie = wheelieActive ? 24.0F + (float)Math.sin(now * 0.012) * 2.0F : 0.0F;
               st.wheelieDeg = st.wheelieDeg + (targetWheelie - st.wheelieDeg) * (wheelieActive ? 0.22F : 0.18F);
               st.lastX = player.getX();
               st.lastZ = player.getZ();
               st.lastYaw = yaw;
               if (st.type == EmoteType.RUSSIAN_ROULETTE) {
                  tickRouletteAudio(mc, player, st, now);
               } else {
                  tickVehicleAndPropAudio(player, st, dist, now);
               }
            }
         }
      }
   }

   private static void tickVehicleAndPropAudio(AbstractClientPlayer player, EmoteManager.PlayerEmoteState st, float moveDist, long now) {
      if (st.soundStage == 0) {
         st.soundStage = 1;
         st.lastLoopSfxMs = now + 900L;
         switch (st.type) {
            case MOTORCYCLE:
               player.playSound(EmoteSounds.CHOPPER_START, 0.72F, 1.0F);
               break;
            case WHEELCHAIR:
               player.playSound(EmoteSounds.WHEELCHAIR_OPEN, 0.68F, 1.0F);
               break;
            case ELECTRIC_SCOOTER:
               player.playSound(EmoteSounds.SCOOTER_ON, 0.62F, 1.0F);
               break;
            case CASH_THRONE:
               player.playSound(EmoteSounds.CASH_STACK, 0.85F, 1.0F);
         }
      }

      if (st.type == EmoteType.MOTORCYCLE) {
         boolean moving = moveDist > 0.015F;
         long interval = moving ? Math.max(260L, Math.round(480.0F - moveDist * 380.0F)) : 520L;
         if (now - st.lastLoopSfxMs >= interval) {
            st.lastLoopSfxMs = now;
            float pitch = moving ? Mth.clamp(0.95F + moveDist * 0.95F, 0.95F, 1.48F) : 0.86F;
            float vol = moving ? 0.42F : 0.22F;
            player.playSound(EmoteSounds.CHOPPER_RUMBLE, vol, pitch);
         }
      } else if (st.type == EmoteType.WHEELCHAIR && moveDist > 0.012F) {
         long interval = Math.max(320L, Math.round(520.0F - moveDist * 320.0F));
         if (now - st.lastLoopSfxMs >= interval) {
            st.lastLoopSfxMs = now;
            player.playSound(EmoteSounds.WHEELCHAIR_ROLL, 0.36F, Mth.clamp(0.95F + moveDist * 0.5F, 0.95F, 1.25F));
         }
      } else if (st.type == EmoteType.ELECTRIC_SCOOTER && moveDist > 0.015F) {
         long interval = Math.max(280L, Math.round(440.0F - moveDist * 260.0F));
         if (now - st.lastLoopSfxMs >= interval) {
            st.lastLoopSfxMs = now;
            float pitch = Mth.clamp(0.92F + moveDist * 1.15F, 0.92F, 1.65F);
            player.playSound(EmoteSounds.SCOOTER_HUM, 0.32F, pitch);
         }
      }
   }

   private static void tickRouletteAudio(Minecraft mc, AbstractClientPlayer player, EmoteManager.PlayerEmoteState st, long now) {
      long elapsed = now - st.startedAtMs;
      if (elapsed >= 300L && st.soundStage < 1) {
         st.soundStage = 1;
         player.playSound(EmoteSounds.REVOLVER_LOAD, 0.85F, 1.0F);
      }

      if (elapsed >= 1300L && st.soundStage < 2) {
         st.soundStage = 2;
         player.playSound(EmoteSounds.REVOLVER_SPIN, 0.9F, 1.0F);
      }

      if (elapsed >= 4000L && st.soundStage < 3) {
         st.soundStage = 3;
         if (st.rouletteBang) {
            player.playSound(EmoteSounds.REVOLVER_BANG, 1.05F, 1.0F);
         } else {
            player.playSound(EmoteSounds.REVOLVER_CLICK, 0.95F, 1.0F);
         }
      }
   }

   public EmoteManager.PlayerEmoteState getStateByEntityId(int entityId) {
      return this.statesByEntityId.get(entityId);
   }

   public EmoteType getEmoteByEntityId(int entityId) {
      EmoteManager.PlayerEmoteState st = this.statesByEntityId.get(entityId);
      return st != null ? st.type : EmoteType.NONE;
   }

   public EmoteManager.PlayerEmoteState getState(UUID uuid) {
      return this.statesByUuid.get(uuid);
   }

   public Collection<EmoteManager.PlayerEmoteState> getActiveStates() {
      return this.statesByUuid.values();
   }

   public static final class PlayerEmoteState {
      public final UUID uuid;
      public final EmoteType type;
      public final long startedAtMs;
      public final boolean isLocal;
      public final boolean rouletteBang;
      public long lastUpdateMs;
      public double lastX;
      public double lastZ;
      public float lastYaw;
      public float wheelAngleRad;
      public float leanDeg;
      public float wheelieDeg;
      public int soundStage = 0;
      public long lastSpinClickMs = 0L;
      public long lastLoopSfxMs = 0L;

      public PlayerEmoteState(UUID uuid, EmoteType type, long nowMs, boolean isLocal, boolean rouletteBang) {
         this.uuid = uuid;
         this.type = type;
         this.startedAtMs = nowMs;
         this.lastUpdateMs = nowMs;
         this.isLocal = isLocal;
         this.rouletteBang = rouletteBang;
      }
   }
}
