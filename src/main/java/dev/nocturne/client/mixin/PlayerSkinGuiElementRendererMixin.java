package dev.nocturne.client.mixin;

import com.mojang.blaze3d.platform.Lighting.Entry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.nocturne.client.gui.NocturneLogo3DModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.GuiSkinRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.GuiSkinRenderState;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiSkinRenderer.class)
public abstract class PlayerSkinGuiElementRendererMixin extends PictureInPictureRenderer<GuiSkinRenderState> {
   protected PlayerSkinGuiElementRendererMixin(BufferSource vertexConsumers) {
      super(vertexConsumers);
   }

   @Inject(
      method = "renderToTexture(Lnet/minecraft/client/gui/render/state/pip/GuiSkinRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
      at = @At("HEAD"),
      cancellable = true
   )
   private void nocturne$render3DLogo(GuiSkinRenderState state, PoseStack matrices, CallbackInfo ci) {
      if (state.playerModel() instanceof NocturneLogo3DModel logoModel) {
         Minecraft mc = Minecraft.getInstance();
         mc.gameRenderer.getLighting().setupFor(Entry.PLAYER_SKIN);
         matrices.pushPose();
         matrices.translate(0.0F, state.pivotY(), 0.0F);
         if (Math.abs(state.rotationX()) > 0.001F) {
            matrices.mulPose(Axis.XP.rotationDegrees(state.rotationX()));
         }

         if (Math.abs(state.rotationY()) > 0.001F) {
            matrices.mulPose(Axis.YP.rotationDegrees(-state.rotationY()));
         }

         if (Math.abs(logoModel.getRollDeg()) > 0.001F) {
            matrices.mulPose(Axis.ZP.rotationDegrees(logoModel.getRollDeg()));
         }

         VertexConsumer vc = this.bufferSource.getBuffer(RenderTypes.entityTranslucent(state.texture()));
         logoModel.renderMesh(matrices, vc, 15728880);
         this.bufferSource.endBatch();
         matrices.popPose();
         ci.cancel();
      }
   }
}
