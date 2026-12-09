package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.PropPose;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;

public final class PropRenderer {
   private final GunPropModel gunModel = new GunPropModel();
   private final CrossPropModel crossModel = new CrossPropModel();
   private final NetheriteSwordPropModel swordModel = new NetheriteSwordPropModel();
   private final RubyTreePropModel treeModel = new RubyTreePropModel();
   private final BlackHolePropModel blackHoleModel = new BlackHolePropModel();
   private final ThunderstormPropModel stormModel = new ThunderstormPropModel();
   private final ReaperPropModel reaperModel = new ReaperPropModel();
   private final EvokerPropModel evokerModel = new EvokerPropModel();
   private final CigarPropModel cigarModel = new CigarPropModel();
   private final NoirExecutionPropModel noirModel = new NoirExecutionPropModel();
   private final GraveyardPropModel graveyardModel = new GraveyardPropModel();

   public void renderAttachedWorld(SkeletonPose pose, PlayerModel playerModel, PoseStack matrices, SubmitNodeCollector queue, int light) {
      PropPose gun = pose.gunProp();
      if (gun.visible() && gun.attachedToRightHand()) {
         int color = colorWithAlpha(pose.alpha() * gun.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedGunTransform(playerModel, gun, matrices);
            RenderType layer = this.gunModel.getRenderLayer();
            queue.submitCustomGeometry(matrices, layer, (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.gunModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            float elapsed = pose.elapsedSeconds();
            float vfxAlpha = pose.alpha() * gun.alpha();
            queue.submitCustomGeometry(matrices, this.gunModel.getVfxRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.gunModel.renderAttachedVfx(local, buffer, elapsed, vfxAlpha);
            });
            matrices.popPose();
         }
      }

      PropPose sword = pose.swordProp();
      if (sword.visible() && sword.attachedToRightHand()) {
         int color = colorWithAlpha(pose.alpha() * sword.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedSwordTransform(playerModel, sword, matrices);
            RenderType layer = this.swordModel.getRenderLayer();
            queue.submitCustomGeometry(matrices, layer, (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.swordModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            matrices.popPose();
         }
      }

      PropPose cigar = pose.cigarProp();
      if (cigar.visible() && cigar.attachedToRightHand()) {
         float cigarAlpha = pose.alpha() * cigar.alpha();
         int color = colorWithAlpha(cigarAlpha);
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedCigarTransform(playerModel, cigar, matrices);
            queue.submitCustomGeometry(matrices, this.cigarModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.cigarModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            float elapsed = pose.elapsedSeconds();
            queue.submitCustomGeometry(matrices, this.cigarModel.getVfxRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.cigarModel.renderTipVfx(local, buffer, elapsed, cigarAlpha, false);
            });
            matrices.popPose();
         }
      }
   }

   public void renderDetachedWorld(SkeletonPose pose, PoseStack matrices, SubmitNodeCollector queue, int light) {
      PropPose gun = pose.gunProp();
      if (gun.visible() && !gun.attachedToRightHand()) {
         int color = colorWithAlpha(gun.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(gun, matrices);
            queue.submitCustomGeometry(matrices, this.gunModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.gunModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            matrices.popPose();
         }
      }

      if (gun.visible()) {
         float elapsed = pose.elapsedSeconds();
         float impactAlpha = Math.max(pose.alpha(), gun.alpha());
         queue.submitCustomGeometry(matrices, this.gunModel.getVfxRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.gunModel.renderImpactVfx(local, buffer, elapsed, impactAlpha);
         });
      }

      PropPose cross = pose.crossProp();
      if (cross.visible()) {
         int color = colorWithAlpha(cross.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(cross, matrices);
            queue.submitCustomGeometry(matrices, this.crossModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.crossModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            matrices.popPose();
         }
      }

      PropPose sword = pose.swordProp();
      if (sword.visible() && !sword.attachedToRightHand()) {
         int color = colorWithAlpha(sword.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(sword, matrices);
            queue.submitCustomGeometry(matrices, this.swordModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.swordModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            matrices.popPose();
         }
      }

      PropPose tree = pose.treeProp();
      if (tree.visible()) {
         int color = colorWithAlpha(tree.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyTreePropTransform(tree, matrices);
            float growthProgress = tree.pitch();
            float treeAlpha = tree.alpha();
            queue.submitCustomGeometry(matrices, this.treeModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.treeModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color, growthProgress, treeAlpha);
            });
            matrices.popPose();
         }
      }

      PropPose blackHole = pose.blackHoleProp();
      if (blackHole.visible() && blackHole.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(blackHole, matrices);
         float progress = blackHole.pitch();
         float bhAlpha = blackHole.alpha();
         queue.submitCustomGeometry(matrices, this.blackHoleModel.getRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.blackHoleModel.render(local, buffer, progress, bhAlpha);
         });
         matrices.popPose();
      }

      PropPose storm = pose.stormProp();
      if (storm.visible() && storm.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(storm, matrices);
         float progress = storm.pitch();
         float stormAlpha = storm.alpha();
         queue.submitCustomGeometry(matrices, this.stormModel.getWorldRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.stormModel.renderWorld(local, buffer, progress, stormAlpha);
         });
         matrices.popPose();
      }

      PropPose reaper = pose.reaperProp();
      if (reaper.visible() && reaper.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(reaper, matrices);
         float progress = reaper.pitch();
         float reaperAlpha = reaper.alpha();
         queue.submitCustomGeometry(matrices, this.reaperModel.getRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.reaperModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, reaperAlpha);
         });
         matrices.popPose();
      }

      PropPose evoker = pose.evokerProp();
      if (evoker.visible() && evoker.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(evoker, matrices);
         float progress = evoker.pitch();
         float evokerAlpha = evoker.alpha();
         queue.submitCustomGeometry(matrices, this.evokerModel.getEvokerRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.evokerModel.renderEvoker(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, evokerAlpha);
         });
         queue.submitCustomGeometry(matrices, this.evokerModel.getBookRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.evokerModel.renderBook(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, evokerAlpha);
         });
         queue.submitCustomGeometry(matrices, this.evokerModel.getMagicCircleRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.evokerModel.renderMagicCircle(local, buffer, progress, evokerAlpha);
         });
         matrices.popPose();
      }

      PropPose cigar = pose.cigarProp();
      if (cigar.visible() && !cigar.attachedToRightHand()) {
         float cigarAlpha = cigar.alpha();
         int color = colorWithAlpha(cigarAlpha);
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(cigar, matrices);
            queue.submitCustomGeometry(matrices, this.cigarModel.getRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.cigarModel.render(local, buffer, light, OverlayTexture.NO_OVERLAY, color);
            });
            float elapsed = pose.elapsedSeconds();
            queue.submitCustomGeometry(matrices, this.cigarModel.getVfxRenderLayer(), (entry, buffer) -> {
               PoseStack local = new PoseStack();
               local.last().set(entry);
               this.cigarModel.renderTipVfx(local, buffer, elapsed, cigarAlpha, true);
            });
            matrices.popPose();
         }
      }

      if (cigar.visible()) {
         float elapsed = pose.elapsedSeconds();
         float smokeAlpha = Math.max(pose.alpha(), cigar.alpha());
         queue.submitCustomGeometry(matrices, this.cigarModel.getVfxRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.cigarModel.renderExhaleSmokeVfx(local, buffer, elapsed, smokeAlpha);
         });
      }

      PropPose noir = pose.noirProp();
      if (noir.visible() && noir.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(noir, matrices);
         float progress = noir.pitch();
         float noirAlpha = noir.alpha();
         queue.submitCustomGeometry(matrices, this.noirModel.getMafiosoRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.noirModel.renderMafioso(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, noirAlpha);
         });
         queue.submitCustomGeometry(matrices, this.gunModel.getRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.noirModel.renderPistol(local, buffer, this.gunModel, light, OverlayTexture.NO_OVERLAY, progress, noirAlpha);
         });
         queue.submitCustomGeometry(matrices, this.gunModel.getVfxRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.noirModel.renderExecutionVfx(local, buffer, progress, noirAlpha);
         });
         matrices.popPose();
      }

      PropPose graveyard = pose.graveyardProp();
      if (graveyard.visible() && graveyard.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(graveyard, matrices);
         float progress = graveyard.pitch();
         float graveAlpha = graveyard.alpha();
         queue.submitCustomGeometry(matrices, this.graveyardModel.getGraveRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.graveyardModel.renderTombstones(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         });
         queue.submitCustomGeometry(matrices, this.graveyardModel.getZombieRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.graveyardModel.renderZombies(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         });
         queue.submitCustomGeometry(matrices, this.graveyardModel.getSkeletonRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.graveyardModel.renderSkeleton(local, buffer, light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         });
         queue.submitCustomGeometry(matrices, this.graveyardModel.getVfxRenderLayer(), (entry, buffer) -> {
            PoseStack local = new PoseStack();
            local.last().set(entry);
            this.graveyardModel.renderGraveVfx(local, buffer, progress, graveAlpha);
         });
         matrices.popPose();
      }
   }

   public void renderAttachedPreview(SkeletonPose pose, PlayerModel playerModel, PoseStack matrices, MultiBufferSource consumers, int light) {
      PropPose gun = pose.gunProp();
      if (gun.visible() && gun.attachedToRightHand()) {
         int color = colorWithAlpha(pose.alpha() * gun.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedGunTransform(playerModel, gun, matrices);
            this.gunModel.render(matrices, consumers.getBuffer(this.gunModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            this.gunModel
               .renderAttachedVfx(matrices, consumers.getBuffer(this.gunModel.getVfxRenderLayer()), pose.elapsedSeconds(), pose.alpha() * gun.alpha());
            matrices.popPose();
         }
      }

      PropPose sword = pose.swordProp();
      if (sword.visible() && sword.attachedToRightHand()) {
         int color = colorWithAlpha(pose.alpha() * sword.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedSwordTransform(playerModel, sword, matrices);
            this.swordModel.render(matrices, consumers.getBuffer(this.swordModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            matrices.popPose();
         }
      }

      PropPose cigar = pose.cigarProp();
      if (cigar.visible() && cigar.attachedToRightHand()) {
         float cigarAlpha = pose.alpha() * cigar.alpha();
         int color = colorWithAlpha(cigarAlpha);
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyAttachedCigarTransform(playerModel, cigar, matrices);
            this.cigarModel.render(matrices, consumers.getBuffer(this.cigarModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            this.cigarModel.renderTipVfx(matrices, consumers.getBuffer(this.cigarModel.getVfxRenderLayer()), pose.elapsedSeconds(), cigarAlpha, false);
            matrices.popPose();
         }
      }
   }

   public void renderDetachedPreview(SkeletonPose pose, PoseStack matrices, MultiBufferSource consumers, int light) {
      PropPose gun = pose.gunProp();
      if (gun.visible() && !gun.attachedToRightHand()) {
         int color = colorWithAlpha(gun.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(gun, matrices);
            this.gunModel.render(matrices, consumers.getBuffer(this.gunModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            matrices.popPose();
         }
      }

      if (gun.visible()) {
         this.gunModel
            .renderImpactVfx(matrices, consumers.getBuffer(this.gunModel.getVfxRenderLayer()), pose.elapsedSeconds(), Math.max(pose.alpha(), gun.alpha()));
      }

      PropPose cross = pose.crossProp();
      if (cross.visible()) {
         int color = colorWithAlpha(cross.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(cross, matrices);
            this.crossModel.render(matrices, consumers.getBuffer(this.crossModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            matrices.popPose();
         }
      }

      PropPose sword = pose.swordProp();
      if (sword.visible() && !sword.attachedToRightHand()) {
         int color = colorWithAlpha(sword.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(sword, matrices);
            this.swordModel.render(matrices, consumers.getBuffer(this.swordModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            matrices.popPose();
         }
      }

      PropPose tree = pose.treeProp();
      if (tree.visible()) {
         int color = colorWithAlpha(tree.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyTreePropTransform(tree, matrices);
            this.treeModel
               .render(matrices, consumers.getBuffer(this.treeModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color, tree.pitch(), tree.alpha());
            matrices.popPose();
         }
      }

      PropPose blackHole = pose.blackHoleProp();
      if (blackHole.visible() && blackHole.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(blackHole, matrices);
         this.blackHoleModel.render(matrices, consumers.getBuffer(this.blackHoleModel.getRenderLayer()), blackHole.pitch(), blackHole.alpha());
         matrices.popPose();
      }

      PropPose storm = pose.stormProp();
      if (storm.visible() && storm.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(storm, matrices);
         this.stormModel.renderPreview(matrices, consumers.getBuffer(this.stormModel.getPreviewRenderLayer()), storm.pitch(), storm.alpha(), light);
         matrices.popPose();
      }

      PropPose reaper = pose.reaperProp();
      if (reaper.visible() && reaper.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(reaper, matrices);
         this.reaperModel
            .render(matrices, consumers.getBuffer(this.reaperModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, reaper.pitch(), reaper.alpha());
         matrices.popPose();
      }

      PropPose evoker = pose.evokerProp();
      if (evoker.visible() && evoker.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(evoker, matrices);
         float progress = evoker.pitch();
         float evokerAlpha = evoker.alpha();
         this.evokerModel
            .renderEvoker(matrices, consumers.getBuffer(this.evokerModel.getEvokerRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, evokerAlpha);
         this.evokerModel
            .renderBook(matrices, consumers.getBuffer(this.evokerModel.getBookRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, evokerAlpha);
         this.evokerModel.renderMagicCircle(matrices, consumers.getBuffer(this.evokerModel.getMagicCircleRenderLayer()), progress, evokerAlpha);
         matrices.popPose();
      }

      PropPose cigar = pose.cigarProp();
      if (cigar.visible() && !cigar.attachedToRightHand()) {
         int color = colorWithAlpha(cigar.alpha());
         if (color >>> 24 != 0) {
            matrices.pushPose();
            applyWorldPropTransform(cigar, matrices);
            this.cigarModel.render(matrices, consumers.getBuffer(this.cigarModel.getRenderLayer()), light, OverlayTexture.NO_OVERLAY, color);
            this.cigarModel.renderTipVfx(matrices, consumers.getBuffer(this.cigarModel.getVfxRenderLayer()), pose.elapsedSeconds(), cigar.alpha(), true);
            matrices.popPose();
         }
      }

      if (cigar.visible()) {
         this.cigarModel
            .renderExhaleSmokeVfx(
               matrices, consumers.getBuffer(this.cigarModel.getVfxRenderLayer()), pose.elapsedSeconds(), Math.max(pose.alpha(), cigar.alpha())
            );
      }

      PropPose noir = pose.noirProp();
      if (noir.visible() && noir.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(noir, matrices);
         float progress = noir.pitch();
         float noirAlpha = noir.alpha();
         this.noirModel
            .renderMafioso(matrices, consumers.getBuffer(this.noirModel.getMafiosoRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, noirAlpha);
         this.noirModel
            .renderPistol(matrices, consumers.getBuffer(this.gunModel.getRenderLayer()), this.gunModel, light, OverlayTexture.NO_OVERLAY, progress, noirAlpha);
         this.noirModel.renderExecutionVfx(matrices, consumers.getBuffer(this.gunModel.getVfxRenderLayer()), progress, noirAlpha);
         matrices.popPose();
      }

      PropPose graveyard = pose.graveyardProp();
      if (graveyard.visible() && graveyard.alpha() > 0.004F) {
         matrices.pushPose();
         applyTreePropTransform(graveyard, matrices);
         float progress = graveyard.pitch();
         float graveAlpha = graveyard.alpha();
         this.graveyardModel
            .renderTombstones(matrices, consumers.getBuffer(this.graveyardModel.getGraveRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         this.graveyardModel
            .renderZombies(matrices, consumers.getBuffer(this.graveyardModel.getZombieRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         this.graveyardModel
            .renderSkeleton(matrices, consumers.getBuffer(this.graveyardModel.getSkeletonRenderLayer()), light, OverlayTexture.NO_OVERLAY, progress, graveAlpha);
         this.graveyardModel.renderGraveVfx(matrices, consumers.getBuffer(this.graveyardModel.getVfxRenderLayer()), progress, graveAlpha);
         matrices.popPose();
      }
   }

   private static void applyAttachedCigarTransform(PlayerModel playerModel, PropPose cigar, PoseStack matrices) {
      playerModel.rightArm.translateAndRotate(matrices);
      matrices.translate((-0.8F + cigar.x()) / 16.0F, (9.6F + cigar.y()) / 16.0F, (-1.4F + cigar.z()) / 16.0F);
      matrices.mulPose(Axis.XP.rotationDegrees(90.0F + cigar.pitch()));
      if (cigar.yaw() != 0.0F) {
         matrices.mulPose(Axis.YP.rotationDegrees(cigar.yaw()));
      }

      if (cigar.roll() != 0.0F) {
         matrices.mulPose(Axis.ZP.rotationDegrees(cigar.roll()));
      }

      if (cigar.scale() != 1.0F) {
         matrices.scale(cigar.scale(), cigar.scale(), cigar.scale());
      }
   }

   private static void applyAttachedGunTransform(PlayerModel playerModel, PropPose gun, PoseStack matrices) {
      playerModel.rightArm.translateAndRotate(matrices);
      matrices.translate((-0.8F + gun.x()) / 16.0F, (9.5F + gun.y()) / 16.0F, (-1.2F + gun.z()) / 16.0F);
      matrices.mulPose(Axis.XP.rotationDegrees(90.0F + gun.pitch()));
      if (gun.yaw() != 0.0F) {
         matrices.mulPose(Axis.YP.rotationDegrees(gun.yaw()));
      }

      if (gun.roll() != 0.0F) {
         matrices.mulPose(Axis.ZP.rotationDegrees(gun.roll()));
      }

      if (gun.scale() != 1.0F) {
         matrices.scale(gun.scale(), gun.scale(), gun.scale());
      }
   }

   private static void applyAttachedSwordTransform(PlayerModel playerModel, PropPose sword, PoseStack matrices) {
      playerModel.head.translateAndRotate(matrices);
      applyWorldPropTransform(sword, matrices);
   }

   private static void applyWorldPropTransform(PropPose prop, PoseStack matrices) {
      matrices.translate(prop.x() / 16.0F, prop.y() / 16.0F, prop.z() / 16.0F);
      if (prop.yaw() != 0.0F) {
         matrices.mulPose(Axis.YP.rotationDegrees(prop.yaw()));
      }

      if (prop.pitch() != 0.0F) {
         matrices.mulPose(Axis.XP.rotationDegrees(prop.pitch()));
      }

      if (prop.roll() != 0.0F) {
         matrices.mulPose(Axis.ZP.rotationDegrees(prop.roll()));
      }

      if (prop.scale() != 1.0F) {
         matrices.scale(prop.scale(), prop.scale(), prop.scale());
      }
   }

   private static void applyTreePropTransform(PropPose tree, PoseStack matrices) {
      matrices.translate(tree.x() / 16.0F, tree.y() / 16.0F, tree.z() / 16.0F);
      if (tree.yaw() != 0.0F) {
         matrices.mulPose(Axis.YP.rotationDegrees(tree.yaw()));
      }

      if (tree.scale() != 1.0F) {
         matrices.scale(tree.scale(), tree.scale(), tree.scale());
      }
   }

   public static int bodyColorForPose(SkeletonPose pose) {
      int a = Math.max(0, Math.min(255, Math.round(pose.alpha() * 255.0F)));
      PropPose tree = pose.treeProp();
      if (tree.visible()) {
         float t = Math.max(0.0F, Math.min(1.0F, (tree.pitch() - 0.2F) / 0.35F));
         int r = Math.round(255.0F + -20.0F * t);
         int g = Math.round(255.0F + -130.0F * t);
         int b = Math.round(255.0F + -115.0F * t);
         return ARGB.color(a, r, g, b);
      }

      PropPose blackHole = pose.blackHoleProp();
      if (blackHole.visible()) {
         float t = Math.max(0.0F, Math.min(1.0F, (blackHole.pitch() - 0.15F) / 0.55F));
         int r = Math.round(255.0F + -115.0F * t);
         int g = Math.round(255.0F + -147.0F * t);
         int b = Math.round(255.0F + -20.0F * t);
         return ARGB.color(a, r, g, b);
      }

      PropPose storm = pose.stormProp();
      if (storm.visible()) {
         float flash = ThunderstormPropModel.lightningFlashStrength(storm.pitch());
         if (flash > 0.01F) {
            int r = Math.round(255.0F + -39.0F * flash);
            int g = 255;
            int b = 255;
            return ARGB.color(a, r, g, b);
         } else {
            return ARGB.color(a, 210, 220, 235);
         }
      } else {
         PropPose gun = pose.gunProp();
         if (gun.visible()) {
            float flash = GunPropModel.gunshotFlashStrength(pose.elapsedSeconds());
            if (flash > 0.01F) {
               int r = 255;
               int g = Math.round(255.0F + -177.0F * flash);
               int b = Math.round(255.0F + -197.0F * flash);
               return ARGB.color(a, r, g, b);
            }
         }

         PropPose reaper = pose.reaperProp();
         if (reaper.visible()) {
            float p = reaper.pitch();
            if (p >= 0.17F && p <= 0.34F) {
               float slashFlash = (float)Math.sin((p - 0.17F) / 0.17F * Math.PI);
               int r = Math.round(255.0F + -70.0F * slashFlash);
               int g = Math.round(255.0F + -219.0F * slashFlash);
               int b = Math.round(255.0F + -199.0F * slashFlash);
               return ARGB.color(a, r, g, b);
            }

            if (p > 0.34F) {
               return ARGB.color(a, 175, 168, 185);
            }
         }

         PropPose evoker = pose.evokerProp();
         if (evoker.visible()) {
            float p = evoker.pitch();
            if (p >= 0.35F && p <= 0.85F) {
               float intensity = (float)Math.sin((p - 0.35F) / 0.5F * Math.PI);
               int r = Math.round(255.0F + -30.0F * intensity);
               int g = Math.round(255.0F + -145.0F * intensity);
               int b = Math.round(255.0F + 0.0F * intensity);
               return ARGB.color(a, r, g, b);
            }
         }

         PropPose noir = pose.noirProp();
         if (noir.visible()) {
            float flash = NoirExecutionPropModel.executionShotFlashStrength(pose.elapsedSeconds());
            if (flash > 0.01F) {
               int r = 255;
               int g = Math.round(255.0F + -179.0F * flash);
               int b = Math.round(255.0F + -199.0F * flash);
               return ARGB.color(a, r, g, b);
            }
         }

         PropPose graveyard = pose.graveyardProp();
         if (graveyard.visible()) {
            float p = graveyard.pitch();
            if (p >= 0.42F) {
               float intensity = Math.min(1.0F, (p - 0.42F) / 0.25F);
               int r = Math.round(255.0F + -90.0F * intensity);
               int g = Math.round(255.0F + -45.0F * intensity);
               int b = 255;
               return ARGB.color(a, r, g, b);
            }
         }

         return ARGB.color(a, 255, 255, 255);
      }
   }

   public static int colorWithAlpha(float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return ARGB.color(a, 255, 255, 255);
   }
}
