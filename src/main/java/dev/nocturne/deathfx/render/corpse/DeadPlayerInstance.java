package dev.nocturne.deathfx.render.corpse;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.audio.DeathSoundController;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class DeadPlayerInstance {
   private final UUID playerUuid;
   private final int entityId;
   private final Identifier skinTexture;
   private final boolean slimModel;
   private final boolean hatVisible;
   private final boolean jacketVisible;
   private final boolean leftSleeveVisible;
   private final boolean rightSleeveVisible;
   private final boolean leftPantsVisible;
   private final boolean rightPantsVisible;
   private final DeathAnimation animation;
   private final AnimationContext context;
   private final float speedMultiplier;
   private final double x;
   private double y;
   private final double z;
   private double verticalVelocity;
   private final float bodyYaw;
   private float elapsedSeconds = 0.0F;
   private boolean fastFadeOut = false;
   private float fastFadeAlpha = 1.0F;

   public DeadPlayerInstance(AbstractClientPlayer player, DeathAnimation animation, AnimationContext context, float speedMultiplier) {
      this.playerUuid = player.getUUID();
      this.entityId = player.getId();
      PlayerSkin skin = player.getSkin();
      this.skinTexture = skin.body().texturePath();
      this.slimModel = skin.model() == PlayerModelType.SLIM;
      this.hatVisible = player.isModelPartShown(PlayerModelPart.HAT);
      this.jacketVisible = player.isModelPartShown(PlayerModelPart.JACKET);
      this.leftSleeveVisible = player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
      this.rightSleeveVisible = player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
      this.leftPantsVisible = player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
      this.rightPantsVisible = player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
      this.animation = animation;
      this.context = context;
      this.speedMultiplier = Math.max(0.25F, speedMultiplier);
      this.x = player.getX();
      this.y = player.getY();
      this.z = player.getZ();
      Vec3 vel = player.getDeltaMovement();
      this.verticalVelocity = Math.min(0.0, vel.y * 20.0);
      this.bodyYaw = player.getVisualRotationYInDegrees();
   }

   public void update(float realDeltaSeconds, ClientLevel world) {
      float clampedDt = Math.max(0.0F, Math.min(0.05F, realDeltaSeconds));
      float prevElapsed = this.elapsedSeconds;
      this.elapsedSeconds = this.elapsedSeconds + clampedDt * this.speedMultiplier;
      if (world != null && !this.fastFadeOut) {
         DeathSoundController.playCues(this.animation.getType(), prevElapsed, this.elapsedSeconds, world, this.x, this.y, this.z);
      }

      if (this.fastFadeOut) {
         this.fastFadeAlpha = Math.max(0.0F, this.fastFadeAlpha - clampedDt * 4.5F);
      }

      if (world != null && !this.animation.isLevitating()) {
         double groundY = findGroundBelow(world, this.x, this.y, this.z);
         if (this.y > groundY + 0.001) {
            this.verticalVelocity -= 24.0 * clampedDt;
            this.y = this.y + this.verticalVelocity * clampedDt;
            if (this.y <= groundY) {
               this.y = groundY;
               this.verticalVelocity = 0.0;
            }
         } else {
            this.y = groundY;
            this.verticalVelocity = 0.0;
         }
      }
   }

   public SkeletonPose sampleCurrentPose() {
      SkeletonPose pose = this.animation.sample(this.elapsedSeconds, this.context);
      return this.fastFadeOut && this.fastFadeAlpha < 1.0F ? pose.toBuilder().alpha(pose.alpha() * this.fastFadeAlpha).build() : pose;
   }

   public boolean isFinished() {
      return this.elapsedSeconds >= this.animation.getDurationSeconds() || this.fastFadeOut && this.fastFadeAlpha <= 0.005F;
   }

   public void triggerFastFadeOut() {
      this.fastFadeOut = true;
   }

   public boolean isFastFadingOut() {
      return this.fastFadeOut;
   }

   public float getElapsedSeconds() {
      return this.elapsedSeconds;
   }

   public DeathAnimation getAnimation() {
      return this.animation;
   }

   public UUID getPlayerUuid() {
      return this.playerUuid;
   }

   public int getEntityId() {
      return this.entityId;
   }

   public Identifier getSkinTexture() {
      return this.skinTexture;
   }

   public boolean isSlimModel() {
      return this.slimModel;
   }

   public boolean isHatVisible() {
      return this.hatVisible;
   }

   public boolean isJacketVisible() {
      return this.jacketVisible;
   }

   public boolean isLeftSleeveVisible() {
      return this.leftSleeveVisible;
   }

   public boolean isRightSleeveVisible() {
      return this.rightSleeveVisible;
   }

   public boolean isLeftPantsVisible() {
      return this.leftPantsVisible;
   }

   public boolean isRightPantsVisible() {
      return this.rightPantsVisible;
   }

   public double getX() {
      return this.x;
   }

   public double getY() {
      return this.y;
   }

   public double getZ() {
      return this.z;
   }

   public float getBodyYaw() {
      return this.bodyYaw;
   }

   private static double findGroundBelow(ClientLevel world, double px, double py, double pz) {
      int bx = Mth.floor(px);
      int bz = Mth.floor(pz);
      int startY = Mth.floor(py + 0.15);
      int minY = Math.max(world.getMinY(), startY - 8);
      double bestY = py - 8.0;
      MutableBlockPos mutable = new MutableBlockPos();

      for (int dx = -1; dx <= 1; dx++) {
         for (int dz = -1; dz <= 1; dz++) {
            double distSq = (px - (bx + dx + 0.5)) * (px - (bx + dx + 0.5)) + (pz - (bz + dz + 0.5)) * (pz - (bz + dz + 0.5));
            if (!(distSq > 0.72)) {
               for (int by = startY; by >= minY; by--) {
                  mutable.set(bx + dx, by, bz + dz);
                  BlockState state = world.getBlockState(mutable);
                  if (!state.isAir()) {
                     VoxelShape shape = state.getCollisionShape(world, mutable);
                     if (!shape.isEmpty()) {
                        double top = by + shape.max(Axis.Y);
                        if (top <= py + 0.2 && top > bestY) {
                           bestY = top;
                        }
                        break;
                     }
                  }
               }
            }
         }
      }

      return bestY < py - 7.5 ? py : bestY;
   }
}
