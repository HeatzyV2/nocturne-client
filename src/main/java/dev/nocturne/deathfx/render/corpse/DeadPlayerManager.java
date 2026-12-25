package dev.nocturne.deathfx.render.corpse;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.AnimationRegistry;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.PartPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.client.module.Hooks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class DeadPlayerManager {
   private static final DeadPlayerManager INSTANCE = new DeadPlayerManager();
   private final List<DeadPlayerInstance> activeCorpses = new ArrayList<>();
   private final Map<Integer, Boolean> trackedDeadEntities = new HashMap<>();
   private final Random random = new Random();
   private long lastFrameNs = System.nanoTime();

   private DeadPlayerManager() {
   }

   public static DeadPlayerManager getInstance() {
      return INSTANCE;
   }

   public synchronized void onPlayerDeath(AbstractClientPlayer player) {
      // Cosmos: the players you kill leave in their execution instead.
      if (player != null && (Hooks.cosmos == null || !Hooks.cosmos.takes(player))) {
         DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
         if (config.isEnabled()) {
            int entityId = player.getId();
            if (!this.trackedDeadEntities.containsKey(entityId)) {
               for (DeadPlayerInstance existing : this.activeCorpses) {
                  if (existing.getPlayerUuid().equals(player.getUUID())) {
                     if (!existing.isFastFadingOut() && existing.getElapsedSeconds() < 0.65F) {
                        double dx = player.getX() - existing.getX();
                        double dy = player.getY() - existing.getY();
                        double dz = player.getZ() - existing.getZ();
                        if (dx * dx + dy * dy + dz * dz < 2.25) {
                           this.trackedDeadEntities.put(entityId, Boolean.TRUE);
                           return;
                        }
                     }

                     existing.triggerFastFadeOut();
                  }
               }

               DeathAnimationType type = config.resolveAnimationToPlay(this.random);
               DeathAnimation animation = AnimationRegistry.get(type);
               if (animation.isVanillaClassic()) {
                  this.trackedDeadEntities.put(entityId, Boolean.FALSE);
               } else {
                  this.trackedDeadEntities.put(entityId, Boolean.TRUE);
                  AnimationContext context = this.captureContext(player);
                  DeadPlayerInstance corpse = new DeadPlayerInstance(player, animation, context, config.getAnimationSpeed());
                  this.activeCorpses.add(corpse);
               }
            }
         }
      }
   }

   public synchronized boolean shouldSuppressVanillaPlayer(AbstractClientPlayer player) {
      if (player != null && DeathAnimationsConfig.getInstance().isEnabled()) {
         int entityId = player.getId();
         Boolean tracked = this.trackedDeadEntities.get(entityId);
         if (tracked != null) {
            return tracked;
         }

         boolean deadNow = player.isDeadOrDying() || player.getHealth() <= 0.0F || player.deathTime > 0;
         if (!deadNow) {
            return false;
         }

         this.onPlayerDeath(player);
         return Boolean.TRUE.equals(this.trackedDeadEntities.get(entityId));
      } else {
         return false;
      }
   }

   public synchronized void tickClient(Minecraft client) {
      if (client != null && client.level != null) {
         for (AbstractClientPlayer player : client.level.players()) {
            int entityId = player.getId();
            boolean deadNow = player.isDeadOrDying() || player.getHealth() <= 0.0F || player.deathTime > 0;
            if (deadNow) {
               if (!this.trackedDeadEntities.containsKey(entityId)) {
                  this.onPlayerDeath(player);
               }
            } else {
               if (!this.hasActiveCorpseForEntity(entityId, 0.55F)) {
                  this.trackedDeadEntities.remove(entityId);
               }

               for (DeadPlayerInstance corpse : this.activeCorpses) {
                  if (corpse.getPlayerUuid().equals(player.getUUID()) && corpse.getElapsedSeconds() > 0.25F) {
                     double dx = player.getX() - corpse.getX();
                     double dy = player.getY() - corpse.getY();
                     double dz = player.getZ() - corpse.getZ();
                     if (dx * dx + dy * dy + dz * dz < 1.44) {
                        corpse.triggerFastFadeOut();
                     }
                  }
               }
            }
         }
      } else {
         this.clearAll();
      }
   }

   private boolean hasActiveCorpseForEntity(int entityId, float maxElapsedSeconds) {
      for (DeadPlayerInstance corpse : this.activeCorpses) {
         if (corpse.getEntityId() == entityId && corpse.getElapsedSeconds() < maxElapsedSeconds) {
            return true;
         }
      }

      return false;
   }

   public synchronized List<DeadPlayerInstance> stepAndSnapshot(Minecraft client) {
      long now = System.nanoTime();
      float dt = Math.max(0.0F, Math.min(0.05F, (float)(now - this.lastFrameNs) / 1.0E9F));
      this.lastFrameNs = now;
      if (client != null && client.level != null) {
         Iterator<DeadPlayerInstance> it = this.activeCorpses.iterator();

         while (it.hasNext()) {
            DeadPlayerInstance corpse = it.next();
            corpse.update(dt, client.level);
            if (corpse.isFinished()) {
               it.remove();
            }
         }

         return this.activeCorpses.isEmpty() ? List.of() : new ArrayList<>(this.activeCorpses);
      } else {
         this.clearAll();
         return List.of();
      }
   }

   public synchronized List<DeadPlayerInstance> getActiveCorpsesSnapshot() {
      return this.activeCorpses.isEmpty() ? List.of() : new ArrayList<>(this.activeCorpses);
   }

   public synchronized void clearAll() {
      this.activeCorpses.clear();
      this.trackedDeadEntities.clear();
      this.lastFrameNs = System.nanoTime();
   }

   private AnimationContext captureContext(AbstractClientPlayer player) {
      float limbPos = player.walkAnimation.position(1.0F);
      float limbAmp = Math.min(1.0F, player.walkAnimation.speed(1.0F));
      float swingRad = Mth.cos(limbPos * 0.6662F) * 1.4F * limbAmp;
      float armSwingRad = Mth.cos(limbPos * 0.6662F + (float) Math.PI) * 2.0F * limbAmp * 0.5F;
      float relHeadYaw = Mth.wrapDegrees(player.getYHeadRot() - player.getVisualRotationYInDegrees());
      SkeletonPose initial = SkeletonPose.builder()
         .head(player.getXRot(), relHeadYaw, 0.0F)
         .leftArm(PartPose.angles((float)Math.toDegrees(-armSwingRad), 0.0F, 0.0F))
         .rightArm(PartPose.angles((float)Math.toDegrees(armSwingRad), 0.0F, 0.0F))
         .leftLeg(PartPose.angles((float)Math.toDegrees(-swingRad), 0.0F, 0.0F))
         .rightLeg(PartPose.angles((float)Math.toDegrees(swingRad), 0.0F, 0.0F))
         .build();
      Vec3 vel = player.getDeltaMovement();
      double yawRad = Math.toRadians(player.getVisualRotationYInDegrees());
      double forwardX = -Math.sin(yawRad);
      double forwardZ = Math.cos(yawRad);
      double leftX = Math.cos(yawRad);
      double leftZ = Math.sin(yawRad);
      float localLeft = (float)(vel.x * leftX + vel.z * leftZ);
      float localForward = (float)(vel.x * forwardX + vel.z * forwardZ);
      return new AnimationContext(initial, localLeft, (float)vel.y, localForward, player.getUUID().getLeastSignificantBits() ^ System.nanoTime(), false);
   }
}
