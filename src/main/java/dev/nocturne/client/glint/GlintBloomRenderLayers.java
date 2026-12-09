package dev.nocturne.client.glint;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.nocturne.client.mixin.VertexConsumerProviderImmediateAccessor;
import java.util.SequencedMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.resources.Identifier;

public final class GlintBloomRenderLayers {
   private static RenderType itemSolidBloom;
   private static RenderType itemEntityBloom;
   private static RenderType armorBloom;
   private static RenderType armorItemGlint;

   private GlintBloomRenderLayers() {
   }

   public static RenderType armorItemGlint() {
      if (armorItemGlint == null) {
         armorItemGlint = RenderType.create(
            "nocturne_armor_item_glint",
            RenderSetup.builder(RenderPipelines.GLINT)
               .withTexture("Sampler0", ItemRenderer.ENCHANTED_GLINT_ARMOR)
               .setTextureTransform(TextureTransform.GLINT_TEXTURING)
               .createRenderSetup()
         );
         registerFixedBuffers(armorItemGlint);
      }

      return armorItemGlint;
   }

   public static RenderType itemGlintBloom(boolean solid) {
      if (solid) {
         if (itemSolidBloom == null) {
            itemSolidBloom = createItemBloomLayer("nocturne_item_glint_bloom", TextureTransform.GLINT_TEXTURING);
            registerFixedBuffers(itemSolidBloom);
         }

         return itemSolidBloom;
      } else {
         if (itemEntityBloom == null) {
            itemEntityBloom = createItemBloomLayer("nocturne_entity_glint_bloom", TextureTransform.ENTITY_GLINT_TEXTURING);
            registerFixedBuffers(itemEntityBloom);
         }

         return itemEntityBloom;
      }
   }

   public static RenderType armorGlintBloom() {
      if (armorBloom == null) {
         armorBloom = createArmorBloomLayer("nocturne_armor_glint_bloom");
         registerFixedBuffers(armorBloom);
      }

      return armorBloom;
   }

   private static RenderType createItemBloomLayer(String name, TextureTransform textureTransform) {
      RenderPipeline pipeline = RenderPipelines.register(
         RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_glint_item_bloom"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_glint_item_bloom"))
            .withSampler("Sampler0")
            .withDepthWrite(false)
            .withCull(false)
            .withDepthTestFunction(GlintBloomPostProcessor.bloomDepthTestFunction())
            .withBlend(BlendFunction.ADDITIVE)
            .withVertexFormat(DefaultVertexFormat.POSITION_TEX, Mode.QUADS)
            .build()
      );
      return RenderType.create(
         name,
         RenderSetup.builder(pipeline)
            .withTexture("Sampler0", ItemRenderer.ENCHANTED_GLINT_ITEM)
            .setTextureTransform(textureTransform)
            .setOutputTarget(GlintBloomPostProcessor.GLINT_BLOOM_TARGET)
            .createRenderSetup()
      );
   }

   private static RenderType createArmorBloomLayer(String name) {
      RenderPipeline pipeline = RenderPipelines.register(
         RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET, RenderPipelines.FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/" + name))
            .withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_glint_armor_bloom"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_glint_armor_bloom"))
            .withSampler("Sampler1")
            .withDepthWrite(false)
            .withCull(false)
            .withDepthTestFunction(GlintBloomPostProcessor.bloomDepthTestFunction())
            .withBlend(BlendFunction.ADDITIVE)
            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY, Mode.QUADS)
            .build()
      );
      return RenderType.create(
         name,
         RenderSetup.builder(pipeline)
            .withTexture("Sampler1", ItemRenderer.ENCHANTED_GLINT_ARMOR)
            .setTextureTransform(TextureTransform.ARMOR_ENTITY_GLINT_TEXTURING)
            .setOutputTarget(GlintBloomPostProcessor.GLINT_BLOOM_TARGET)
            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
            .createRenderSetup()
      );
   }

   private static void registerFixedBuffers(RenderType layer) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.renderBuffers() != null) {
         registerInImmediate(mc.renderBuffers().bufferSource(), layer);
         registerInImmediate(mc.renderBuffers().crumblingBufferSource(), layer);
      }
   }

   private static void registerInImmediate(BufferSource immediate, RenderType layer) {
      if (immediate != null) {
         SequencedMap<RenderType, ByteBufferBuilder> map = ((VertexConsumerProviderImmediateAccessor)immediate).nocturne$getLayerBuffers();
         map.computeIfAbsent(layer, key -> new ByteBufferBuilder(key.bufferSize()));
      }
   }
}
