package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.glint.GlintBloomPostProcessor;
import dev.nocturne.client.glint.GlintBloomRenderLayers;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EquipmentLayerRenderer.class)
public abstract class GlintBloomEquipmentRendererMixin {
   @Inject(
      method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
      at = @At("TAIL")
   )
   private <S> void nocturne$submitArmorBloom(
      LayerType layerType,
      ResourceKey<EquipmentAsset> assetKey,
      Model<? super S> model,
      S state,
      ItemStack stack,
      PoseStack matrices,
      SubmitNodeCollector queue,
      int light,
      Identifier texture,
      int overlay,
      int startIndex,
      CallbackInfo ci
   ) {
      if (stack != null && stack.hasFoil()) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (GlintBloomPostProcessor.isBloomEnabledInConfig() && !cfg.getCustomGlintArmorStyle().isNone()) {
            if (GlintBloomPostProcessor.isBloomActive()) {
               RenderType bloomLayer = GlintBloomRenderLayers.armorGlintBloom();
               queue.order(startIndex + 4).submitModel(model, state, matrices, bloomLayer, light, OverlayTexture.NO_OVERLAY, -1, null, overlay, null);
            } else {
               float boost = Mth.clamp(0.45F + cfg.getCustomGlintBloomIntensity() * 0.25F, 0.35F, 0.9F);
               int c = Math.round(boost * 255.0F);
               int tint = 0xFF000000 | c << 16 | c << 8 | c;
               queue.order(startIndex + 4)
                  .submitModel(model, state, matrices, RenderTypes.armorEntityGlint(), light, OverlayTexture.NO_OVERLAY, tint, null, overlay, null);
            }
         }
      }
   }
}
