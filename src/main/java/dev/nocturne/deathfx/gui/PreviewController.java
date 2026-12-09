package dev.nocturne.deathfx.gui;

import dev.nocturne.deathfx.animation.engine.AnimationContext;
import dev.nocturne.deathfx.animation.engine.AnimationRegistry;
import dev.nocturne.deathfx.animation.engine.DeathAnimation;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.audio.DeathSoundController;
import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.render.prop.PropRenderer;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public final class PreviewController {
   private static final PreviewController INSTANCE = new PreviewController();
   private static final float HOLD_AFTER_END_SECONDS = 0.7F;
   private static final ModelLayerLocation PLAYER_SLIM_LAYER = new ModelLayerLocation(Identifier.withDefaultNamespace("player_slim"), "main");
   private final PropRenderer propRenderer = new PropRenderer();
   private PlayerModel widePreviewModel;
   private PlayerModel slimPreviewModel;
   private EntityModelSet cachedModels;
   private PlayerSkin resolvedSkin;
   private CompletableFuture<Optional<PlayerSkin>> pendingSkinFuture;
   private float cameraYaw = 28.0F;
   private float cameraPitch = -10.0F;
   private boolean playing = false;
   private float elapsedSeconds = 0.0F;
   private float postEndHold = 0.0F;
   private long previewSeed = 1337L;
   private AnimationContext activeContext = AnimationContext.preview(this.previewSeed);
   private SkeletonPose currentPose = SkeletonPose.STANDING;

   private PreviewController() {
   }

   public static PreviewController getInstance() {
      return INSTANCE;
   }

   public void onScreenOpened() {
      this.refreshSkin();
      this.resetToIdle();
   }

   public void playSelectedAnimation() {
      this.playing = true;
      this.elapsedSeconds = 0.0F;
      this.postEndHold = 0.0F;
      this.previewSeed = System.nanoTime();
      this.activeContext = AnimationContext.preview(this.previewSeed);
      DeathAnimation anim = AnimationRegistry.get(DeathAnimationsConfig.getInstance().getSelectedAnimation());
      this.currentPose = anim.sample(0.0F, this.activeContext);
   }

   public void resetToIdle() {
      this.playing = false;
      this.elapsedSeconds = 0.0F;
      this.postEndHold = 0.0F;
      this.currentPose = SkeletonPose.STANDING;
   }

   public void dragRotation(double deltaX, double deltaY) {
      this.cameraYaw = Mth.wrapDegrees(this.cameraYaw + (float)deltaX * 0.9F);
      this.cameraPitch = Mth.clamp(this.cameraPitch + (float)deltaY * 0.65F, -48.0F, 42.0F);
   }

   public void update(float realDeltaSeconds) {
      this.resolvePendingSkin();
      DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
      DeathAnimation anim = AnimationRegistry.get(config.getSelectedAnimation());
      if (!this.playing) {
         this.currentPose = SkeletonPose.STANDING;
      } else {
         float dt = Math.max(0.0F, Math.min(0.05F, realDeltaSeconds));
         float duration = anim.getDurationSeconds();
         if (this.elapsedSeconds < duration) {
            float prevElapsed = this.elapsedSeconds;
            this.elapsedSeconds = Math.min(duration, this.elapsedSeconds + dt * config.getAnimationSpeed());
            DeathSoundController.playPreviewCues(config.getSelectedAnimation(), prevElapsed, this.elapsedSeconds);
            this.currentPose = anim.sample(this.elapsedSeconds, this.activeContext);
         } else {
            this.currentPose = anim.sample(duration, this.activeContext);
            this.postEndHold += dt;
            if (this.postEndHold >= 0.7F) {
               this.resetToIdle();
            }
         }
      }
   }

   public PlayerModel getActiveModel(Minecraft client) {
      this.ensureModels(client);
      PlayerSkin skin = this.getSkinTextures(client);
      return skin.model() == PlayerModelType.SLIM ? this.slimPreviewModel : this.widePreviewModel;
   }

   public Identifier getSkinTexture(Minecraft client) {
      return this.getSkinTextures(client).body().texturePath();
   }

   public void applyPlayerLayerVisibility(PlayerModel model, Minecraft client) {
      model.setAllVisible(true);
      if (client != null && client.player != null) {
         model.hat.visible = client.player.isModelPartShown(PlayerModelPart.HAT);
         model.jacket.visible = client.player.isModelPartShown(PlayerModelPart.JACKET);
         model.leftSleeve.visible = client.player.isModelPartShown(PlayerModelPart.LEFT_SLEEVE);
         model.rightSleeve.visible = client.player.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE);
         model.leftPants.visible = client.player.isModelPartShown(PlayerModelPart.LEFT_PANTS_LEG);
         model.rightPants.visible = client.player.isModelPartShown(PlayerModelPart.RIGHT_PANTS_LEG);
      }
   }

   public boolean isPreviewModel(PlayerModel model) {
      return model != null && (model == this.widePreviewModel || model == this.slimPreviewModel);
   }

   public SkeletonPose getCurrentPose() {
      return this.currentPose;
   }

   public PropRenderer getPropRenderer() {
      return this.propRenderer;
   }

   public float getCameraYaw() {
      return this.cameraYaw;
   }

   public float getCameraPitch() {
      return this.cameraPitch;
   }

   public boolean isPlaying() {
      return this.playing;
   }

   public float getElapsedSeconds() {
      return this.playing ? this.elapsedSeconds : 0.0F;
   }

   public float getProgress() {
      if (!this.playing) {
         return 0.0F;
      }

      DeathAnimationType selected = DeathAnimationsConfig.getInstance().getSelectedAnimation();
      float duration = AnimationRegistry.get(selected).getDurationSeconds();
      return duration > 0.0F ? Mth.clamp(this.elapsedSeconds / duration, 0.0F, 1.0F) : 0.0F;
   }

   private void refreshSkin() {
      Minecraft client = Minecraft.getInstance();
      if (client != null) {
         if (client.player != null) {
            this.resolvedSkin = client.player.getSkin();
            this.pendingSkinFuture = null;
         } else {
            this.resolvedSkin = DefaultPlayerSkin.get(client.getGameProfile());
            this.pendingSkinFuture = client.getSkinManager().get(client.getGameProfile());
         }
      }
   }

   private void resolvePendingSkin() {
      if (this.pendingSkinFuture != null && this.pendingSkinFuture.isDone()) {
         try {
            this.pendingSkinFuture.getNow(Optional.empty()).ifPresent(skin -> this.resolvedSkin = skin);
         } catch (RuntimeException var2) {
         }

         this.pendingSkinFuture = null;
      }
   }

   private PlayerSkin getSkinTextures(Minecraft client) {
      if (client != null && client.player != null) {
         return client.player.getSkin();
      } else if (this.resolvedSkin != null) {
         return this.resolvedSkin;
      } else {
         return client != null ? DefaultPlayerSkin.get(client.getGameProfile()) : DefaultPlayerSkin.getDefaultSkin();
      }
   }

   private void ensureModels(Minecraft client) {
      if (client != null) {
         EntityModelSet current = client.getEntityModels();
         if (current != null) {
            if (this.widePreviewModel == null || this.slimPreviewModel == null || this.cachedModels != current) {
               this.widePreviewModel = new PlayerModel(current.bakeLayer(ModelLayers.PLAYER), false);
               this.slimPreviewModel = new PlayerModel(current.bakeLayer(PLAYER_SLIM_LAYER), true);
               this.cachedModels = current;
            }
         }
      }
   }
}
