package dev.nocturne.deathfx.mixin;

import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.SkeletonPose;
import dev.nocturne.deathfx.gui.PreviewController;
import dev.nocturne.deathfx.render.prop.PropRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.GuiSkinRenderState;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiSkinRenderer.class)
public abstract class PlayerSkinGuiElementRendererMixin extends PictureInPictureRenderer<GuiSkinRenderState> {
   private static final int FULL_BRIGHT_LIGHT = 15728880;

   protected PlayerSkinGuiElementRendererMixin(BufferSource vertexConsumers) {
      super(vertexConsumers);
   }

   @Inject(
      method = "renderToTexture(Lnet/minecraft/client/gui/render/state/pip/GuiSkinRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void moonDeath$renderAnimatedPreview(GuiSkinRenderState state, PoseStack matrices, CallbackInfo ci) {
      PreviewController controller = PreviewController.getInstance();
      PlayerModel model = state.playerModel();
      if (controller.isPreviewModel(model)) {
         Minecraft client = Minecraft.getInstance();
         client.gameRenderer.getLighting().setupFor(Entry.PLAYER_SKIN);
         int scaleFactor = client.getWindow().getGuiScale();
         float scaledSize = state.scale() * scaleFactor;
         Matrix4fStack modelViewStack = RenderSystem.getModelViewStack();
         modelViewStack.pushMatrix();
         modelViewStack.rotateAround(Axis.XP.rotationDegrees(state.rotationX()), 0.0F, scaledSize * -state.pivotY(), 0.0F);
         SkeletonPose pose = controller.getCurrentPose();
         PropRenderer propRenderer = controller.getPropRenderer();
         matrices.pushPose();
         matrices.mulPose(Axis.YP.rotationDegrees(-state.rotationY()));
         matrices.translate(0.0F, -0.45F, 0.0F);
         matrices.pushPose();
         matrices.translate(0.0F, -1.501F, 0.0F);
         propRenderer.renderDetachedPreview(pose, matrices, this.bufferSource, 15728880);
         matrices.popPose();
         int playerColor = PropRenderer.bodyColorForPose(pose);
         if (playerColor >>> 24 > 0) {
            matrices.pushPose();
            pose.applyGlobalTransforms(matrices);
            matrices.translate(0.0F, -1.501F, 0.0F);
            controller.applyPlayerLayerVisibility(model, client);
            pose.applyToModel(model);
            RenderType layer = RenderTypes.entityTranslucent(state.texture());
            model.renderToBuffer(matrices, this.bufferSource.getBuffer(layer), 15728880, OverlayTexture.NO_OVERLAY, playerColor);
            propRenderer.renderAttachedPreview(pose, model, matrices, this.bufferSource, 15728880);
            matrices.popPose();
         }

         matrices.popPose();
         this.bufferSource.endBatch();
         modelViewStack.popMatrix();
         ci.cancel();
      }
   }
}
