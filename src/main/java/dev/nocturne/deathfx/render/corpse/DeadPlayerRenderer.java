package dev.nocturne.deathfx.render.corpse;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.render.prop.PropRenderer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class DeadPlayerRenderer {
   private static final DeadPlayerRenderer INSTANCE = new DeadPlayerRenderer();
   private static final ModelLayerLocation PLAYER_SLIM_LAYER = new ModelLayerLocation(Identifier.withDefaultNamespace("player_slim"), "main");
   private final PropRenderer propRenderer = new PropRenderer();
   private PlayerModel wideModel;
   private PlayerModel slimModel;
   private EntityModelSet cachedModels;

   private DeadPlayerRenderer() {
   }

   public static DeadPlayerRenderer getInstance() {
      return INSTANCE;
   }

   public void renderAll(PoseStack matrices, Vec3 cameraPos, SubmitNodeCollector queue) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.level != null) {
         List<DeadPlayerInstance> corpses = DeadPlayerManager.getInstance().stepAndSnapshot(client);
         if (!corpses.isEmpty()) {
            this.ensureModelsInitialized(client);
            if (this.wideModel != null && this.slimModel != null) {
               for (DeadPlayerInstance corpse : corpses) {
                  this.renderCorpse(corpse, matrices, cameraPos, queue, client);
               }
            }
         }
      }
   }

   private void renderCorpse(DeadPlayerInstance corpse, PoseStack matrices, Vec3 cameraPos, SubmitNodeCollector queue, Minecraft client) {
      SkeletonPose pose = corpse.sampleCurrentPose();
      int bodyColor = PropRenderer.bodyColorForPose(pose);
      boolean drawPlayer = bodyColor >>> 24 > 0;
      BlockPos lightPos = BlockPos.containing(corpse.getX(), corpse.getY() + 0.5, corpse.getZ());
      int light = LevelRenderer.getLightColor(client.level, lightPos);
      PlayerModel model = corpse.isSlimModel() ? this.slimModel : this.wideModel;
      matrices.pushPose();
      matrices.translate(corpse.getX() - cameraPos.x, corpse.getY() - cameraPos.y, corpse.getZ() - cameraPos.z);
      matrices.mulPose(Axis.YP.rotationDegrees(180.0F - corpse.getBodyYaw()));
      matrices.scale(-1.0F, -1.0F, 1.0F);
      matrices.pushPose();
      matrices.translate(0.0F, -1.501F, 0.0F);
      this.propRenderer.renderDetachedWorld(pose, matrices, queue, light);
      matrices.popPose();
      if (drawPlayer) {
         matrices.pushPose();
         pose.applyGlobalTransforms(matrices);
         matrices.translate(0.0F, -1.501F, 0.0F);
         RenderType layer = RenderTypes.entityTranslucent(corpse.getSkinTexture());
         queue.submitCustomGeometry(matrices, layer, (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            applyLayerVisibility(model, corpse);
            pose.applyToModel(model);
            model.renderToBuffer(local, buffer, light, OverlayTexture.NO_OVERLAY, bodyColor);
         });
         boolean hasAttachedGun = pose.gunProp().visible() && pose.gunProp().attachedToRightHand();
         boolean hasAttachedSword = pose.swordProp().visible() && pose.swordProp().attachedToRightHand();
         boolean hasAttachedCigar = pose.cigarProp().visible() && pose.cigarProp().attachedToRightHand();
         if (hasAttachedGun || hasAttachedSword || hasAttachedCigar) {
            applyLayerVisibility(model, corpse);
            pose.applyToModel(model);
            this.propRenderer.renderAttachedWorld(pose, model, matrices, queue, light);
         }

         matrices.popPose();
      }

      matrices.popPose();
   }

   private void ensureModelsInitialized(Minecraft client) {
      EntityModelSet current = client.getEntityModels();
      if (current != null) {
         if (this.wideModel == null || this.slimModel == null || this.cachedModels != current) {
            this.wideModel = new PlayerModel(current.bakeLayer(ModelLayers.PLAYER), false);
            this.slimModel = new PlayerModel(current.bakeLayer(PLAYER_SLIM_LAYER), true);
            this.cachedModels = current;
         }
      }
   }

   private static void applyLayerVisibility(PlayerModel model, DeadPlayerInstance corpse) {
      model.setAllVisible(true);
      model.hat.visible = corpse.isHatVisible();
      model.jacket.visible = corpse.isJacketVisible();
      model.leftSleeve.visible = corpse.isLeftSleeveVisible();
      model.rightSleeve.visible = corpse.isRightSleeveVisible();
      model.leftPants.visible = corpse.isLeftPantsVisible();
      model.rightPants.visible = corpse.isRightPantsVisible();
   }
}
