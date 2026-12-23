package dev.nocturne.client.glint;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.resources.Identifier;

public final class GlintBloomPostProcessor {
   public static final OutputTarget GLINT_BLOOM_TARGET = new OutputTarget("nocturne_glint_bloom", GlintBloomPostProcessor::getBloomMaskFramebuffer);
   private static final boolean SODIUM_LOADED = FabricLoader.getInstance().isModLoaded("sodium");
   private static final Map<Long, RenderPipeline> BLUR_PIPELINES = new HashMap<>();
   private static final Map<Integer, RenderPipeline> COMPOSITE_PIPELINES = new HashMap<>();
   private static RenderPipeline copyPipeline;
   private static TextureTarget maskFramebuffer;
   private static TextureTarget bloomA;
   private static TextureTarget bloomB;
   private static int lastWidth = -1;
   private static int lastHeight = -1;
   private static boolean inWorldRender = false;
   private static boolean maskClearedThisFrame = false;
   private static boolean maskDirtyThisFrame = false;

   private GlintBloomPostProcessor() {
   }

   public static boolean isBloomEnabledInConfig() {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      return !dev.nocturne.client.core.PerformanceMode.active() && cfg.isCustomGlintEnabled() && cfg.isCustomGlintBloomEnabled() && cfg.getCustomGlintBloomIntensity() > 0.01F;
   }

   public static boolean isBloomActive() {
      return inWorldRender && isBloomEnabledInConfig();
   }

   public static DepthTestFunction bloomDepthTestFunction() {
      return DepthTestFunction.EQUAL_DEPTH_TEST;
   }

   public static void beginFrame() {
      inWorldRender = true;
      maskClearedThisFrame = false;
      maskDirtyThisFrame = false;
      if (!isBloomEnabledInConfig() && maskFramebuffer != null) {
         close();
      }
   }

   public static void endFrame() {
      inWorldRender = false;
      if (maskDirtyThisFrame && maskFramebuffer != null) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.level != null) {
            RenderSystem.assertOnRenderThread();
            clearMaskFramebuffer(RenderSystem.getDevice().createCommandEncoder());
            maskDirtyThisFrame = false;
            maskClearedThisFrame = false;
         }
      }
   }

   public static void render() {
      inWorldRender = false;
      if (isBloomEnabledInConfig() && maskDirtyThisFrame) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.level != null) {
            RenderTarget mainFb = mc.getMainRenderTarget();
            if (mainFb != null && mainFb.getColorTextureView() != null) {
               int width = mainFb.width;
               int height = mainFb.height;
               if (width > 0 && height > 0) {
                  RenderSystem.assertOnRenderThread();
                  ensureFramebuffers(width, height);
                  if (maskFramebuffer != null
                     && bloomA != null
                     && bloomB != null
                     && maskFramebuffer.getColorTextureView() != null
                     && bloomA.getColorTextureView() != null
                     && bloomB.getColorTextureView() != null) {
                     NocturneClientConfig cfg = NocturneClientConfig.getInstance();
                     int intensityPct = Math.max(0, Math.min(300, Math.round(cfg.getCustomGlintBloomIntensity() * 100.0F)));
                     int spread = Math.max(10, Math.min(100, cfg.getCustomGlintBloomSpread()));
                     int radiusPx = 1 + spread * 9 / 100;
                     CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Glint Bloom Copy", bloomA.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getCopyPipeline());
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("InSampler", maskFramebuffer.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        pass.draw(0, 3);
                     }

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Glint Bloom Blur H", bloomB.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getBlurPipeline(true, radiusPx));
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("InSampler", bloomA.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        pass.draw(0, 3);
                     }

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Glint Bloom Blur V", bloomA.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getBlurPipeline(false, radiusPx));
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("InSampler", bloomB.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        pass.draw(0, 3);
                     }

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Glint Bloom Composite", mainFb.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getCompositePipeline(intensityPct));
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("BloomSampler", bloomA.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
                        pass.draw(0, 3);
                     }

                     clearMaskFramebuffer(encoder);
                     maskDirtyThisFrame = false;
                     maskClearedThisFrame = false;
                  }
               }
            }
         }
      }
   }

   private static RenderTarget getBloomMaskFramebuffer() {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null && isBloomActive()) {
         RenderTarget mainFb = mc.getMainRenderTarget();
         if (mainFb != null && mainFb.width > 0 && mainFb.height > 0) {
            ensureFramebuffers(mainFb.width, mainFb.height);
            if (maskFramebuffer == null) {
               return mainFb;
            }

            CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
            if (!maskClearedThisFrame) {
               clearMaskFramebuffer(encoder);
               if (mainFb.getDepthTexture() != null && maskFramebuffer.getDepthTexture() != null) {
                  try {
                     encoder.copyTextureToTexture(mainFb.getDepthTexture(), maskFramebuffer.getDepthTexture(), 0, 0, 0, 0, 0, mainFb.width, mainFb.height);
                  } catch (Throwable var4) {
                  }
               }

               maskClearedThisFrame = true;
            }

            maskDirtyThisFrame = true;
            return maskFramebuffer;
         } else {
            return mainFb;
         }
      } else {
         return mc != null ? mc.getMainRenderTarget() : null;
      }
   }

   private static void ensureFramebuffers(int width, int height) {
      if (maskFramebuffer == null || width != lastWidth || height != lastHeight) {
         close();
         lastWidth = width;
         lastHeight = height;
         int bw = Math.max(1, width / 2);
         int bh = Math.max(1, height / 2);
         maskFramebuffer = new TextureTarget("nocturne_glint_bloom_mask", width, height, true);
         bloomA = new TextureTarget("nocturne_glint_bloom_a", bw, bh, false);
         bloomB = new TextureTarget("nocturne_glint_bloom_b", bw, bh, false);
      }
   }

   private static void clearMaskFramebuffer(CommandEncoder encoder) {
      if (maskFramebuffer != null && maskFramebuffer.getColorTexture() != null) {
         if (maskFramebuffer.getDepthTexture() != null) {
            encoder.clearColorAndDepthTextures(maskFramebuffer.getColorTexture(), 0, maskFramebuffer.getDepthTexture(), 1.0);
         } else {
            encoder.clearColorTexture(maskFramebuffer.getColorTexture(), 0);
         }
      }
   }

   public static void close() {
      if (maskFramebuffer != null) {
         maskFramebuffer.destroyBuffers();
         maskFramebuffer = null;
      }

      if (bloomA != null) {
         bloomA.destroyBuffers();
         bloomA = null;
      }

      if (bloomB != null) {
         bloomB.destroyBuffers();
         bloomB = null;
      }

      lastWidth = -1;
      lastHeight = -1;
      maskClearedThisFrame = false;
      maskDirtyThisFrame = false;
   }

   private static RenderPipeline getCopyPipeline() {
      if (copyPipeline == null) {
         copyPipeline = RenderPipelines.register(baseScreenPipeline("nocturne_bloom_copy", "nocturne_bloom_copy").withSampler("InSampler").build());
      }

      return copyPipeline;
   }

   private static RenderPipeline getBlurPipeline(boolean horizontal, int radiusPx) {
      long key = (long)(horizontal ? 1 : 0) << 16 | radiusPx & 65535L;
      return BLUR_PIPELINES.computeIfAbsent(
         key,
         k -> RenderPipelines.register(
            baseScreenPipeline("nocturne_bloom_blur_" + (horizontal ? "h_" : "v_") + radiusPx, "nocturne_bloom_blur")
               .withSampler("InSampler")
               .withShaderDefine("BLOOM_HORIZONTAL", horizontal ? 1 : 0)
               .withShaderDefine("BLOOM_RADIUS_PIXELS", radiusPx)
               .build()
         )
      );
   }

   private static RenderPipeline getCompositePipeline(int intensityPct) {
      return COMPOSITE_PIPELINES.computeIfAbsent(
         intensityPct,
         pct -> RenderPipelines.register(
            RenderPipeline.builder()
               .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/nocturne_bloom_composite_" + pct))
               .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
               .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_bloom_composite"))
               .withSampler("BloomSampler")
               .withShaderDefine("BLOOM_INTENSITY_PERCENT", pct)
               .withDepthWrite(false)
               .withCull(false)
               .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
               .withBlend(BlendFunction.ADDITIVE)
               .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
               .build()
         )
      );
   }

   private static Builder baseScreenPipeline(String name, String fragmentShader) {
      return RenderPipeline.builder()
         .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/" + name))
         .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/" + fragmentShader))
         .withDepthWrite(false)
         .withCull(false)
         .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
         .withoutBlend()
         .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES);
   }
}
