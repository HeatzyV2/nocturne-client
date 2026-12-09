package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexMultiConsumer;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.glint.CustomGlintController;
import dev.nocturne.client.glint.GlintBloomPostProcessor;
import dev.nocturne.client.glint.GlintBloomRenderLayers;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemRenderer.class)
public abstract class GlintBloomItemRendererMixin {
   @Unique
   private static int nocturne$guiDepth = 0;
   @Unique
   private static boolean nocturne$currentItemIsArmor = false;

   @Inject(method = "renderItem", at = @At("HEAD"))
   private static void nocturne$enterItem(
      ItemDisplayContext displayContext,
      PoseStack matrices,
      MultiBufferSource vertexConsumers,
      int light,
      int overlay,
      int[] tints,
      List<BakedQuad> quads,
      RenderType layer,
      FoilType glint,
      CallbackInfo ci
   ) {
      if (displayContext == ItemDisplayContext.GUI) {
         nocturne$guiDepth++;
      }

      nocturne$currentItemIsArmor = CustomGlintController.isArmorQuadList(quads);
   }

   @Inject(method = "renderItem", at = @At("RETURN"))
   private static void nocturne$exitItem(
      ItemDisplayContext displayContext,
      PoseStack matrices,
      MultiBufferSource vertexConsumers,
      int light,
      int overlay,
      int[] tints,
      List<BakedQuad> quads,
      RenderType layer,
      FoilType glint,
      CallbackInfo ci
   ) {
      nocturne$currentItemIsArmor = false;
      if (displayContext == ItemDisplayContext.GUI && nocturne$guiDepth > 0) {
         nocturne$guiDepth--;
      }
   }

   @Inject(method = "getFoilBuffer", at = @At("HEAD"), cancellable = true)
   private static void nocturne$routeArmorItemToArmorGlint(
      MultiBufferSource vertexConsumers, RenderType layer, boolean solid, boolean glint, CallbackInfoReturnable<VertexConsumer> cir
   ) {
      if (glint && nocturne$currentItemIsArmor) {
         VertexConsumer consumer = VertexMultiConsumer.create(
            vertexConsumers.getBuffer(GlintBloomRenderLayers.armorItemGlint()), vertexConsumers.getBuffer(layer)
         );
         if (nocturne$guiDepth <= 0 && GlintBloomPostProcessor.isBloomActive() && !NocturneClientConfig.getInstance().getCustomGlintArmorStyle().isNone()) {
            consumer = VertexMultiConsumer.create(vertexConsumers.getBuffer(GlintBloomRenderLayers.itemGlintBloom(false)), consumer);
         }

         cir.setReturnValue(consumer);
      }
   }

   @Inject(method = "getFoilBuffer", at = @At("RETURN"), cancellable = true)
   private static void nocturne$appendItemBloom(
      MultiBufferSource vertexConsumers, RenderType layer, boolean solid, boolean glint, CallbackInfoReturnable<VertexConsumer> cir
   ) {
      if (glint && nocturne$guiDepth <= 0 && GlintBloomPostProcessor.isBloomActive()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!solid || !cfg.getCustomGlintItemStyle().isNone()) {
            if (solid || !cfg.getCustomGlintArmorStyle().isNone()) {
               RenderType bloomLayer = GlintBloomRenderLayers.itemGlintBloom(solid);
               VertexConsumer bloomConsumer = vertexConsumers.getBuffer(bloomLayer);
               cir.setReturnValue(VertexMultiConsumer.create(bloomConsumer, (VertexConsumer)cir.getReturnValue()));
            }
         }
      }
   }
}
