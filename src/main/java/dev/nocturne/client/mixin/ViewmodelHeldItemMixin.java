package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.knife.CustomKnifeController;
import dev.nocturne.client.zoom.ZoomController;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ViewmodelHeldItemMixin {
   @Unique
   private boolean nocturne$pushedViewmodel = false;

   @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
   private void nocturne$applyViewmodel(
      AbstractClientPlayer player,
      float tickProgress,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      PoseStack matrices,
      SubmitNodeCollector orderedRenderCommandQueue,
      int light,
      CallbackInfo ci
   ) {
      this.nocturne$pushedViewmodel = false;
      if (ZoomController.getInstance().isActivelyZoomed()) {
         ci.cancel();
      } else if (CustomKnifeController.getInstance().tryRenderFirstPersonKnife(player, hand, item, matrices, orderedRenderCommandQueue, light)) {
         ci.cancel();
      } else {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (cfg.isViewmodelEnabled()) {
            if (hand != InteractionHand.OFF_HAND || cfg.isViewmodelAffectOffhand()) {
               HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
               float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
               matrices.pushPose();
               this.nocturne$pushedViewmodel = true;
               matrices.translate(cfg.getViewmodelX() * side, cfg.getViewmodelY(), cfg.getViewmodelZ());
               float rotPitch = cfg.getViewmodelPitch();
               float rotYaw = cfg.getViewmodelYaw() * side;
               float rotRoll = cfg.getViewmodelRoll() * side;
               if (Math.abs(rotYaw) > 0.01F) {
                  matrices.mulPose(Axis.YP.rotationDegrees(rotYaw));
               }

               if (Math.abs(rotPitch) > 0.01F) {
                  matrices.mulPose(Axis.XP.rotationDegrees(rotPitch));
               }

               if (Math.abs(rotRoll) > 0.01F) {
                  matrices.mulPose(Axis.ZP.rotationDegrees(rotRoll));
               }

               float scale = cfg.getViewmodelScale();
               if (Math.abs(scale - 1.0F) > 0.005F) {
                  matrices.scale(scale, scale, scale);
               }
            }
         }
      }
   }

   @Inject(method = "renderArmWithItem", at = @At("RETURN"))
   private void nocturne$popViewmodel(
      AbstractClientPlayer player,
      float tickProgress,
      float pitch,
      InteractionHand hand,
      float swingProgress,
      ItemStack item,
      float equipProgress,
      PoseStack matrices,
      SubmitNodeCollector orderedRenderCommandQueue,
      int light,
      CallbackInfo ci
   ) {
      if (this.nocturne$pushedViewmodel) {
         matrices.popPose();
         this.nocturne$pushedViewmodel = false;
      }
   }
}
