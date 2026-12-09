package dev.nocturne.client.saturation;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public final class SaturationPostProcessor {
   private static final Map<Integer, RenderPipeline> SAT_PIPELINES = new HashMap<>();
   private static RenderPipeline copyPipeline;
   private static TextureTarget copyFb;
   private static int lastW = -1;
   private static int lastH = -1;

   private SaturationPostProcessor() {
   }

   public static void render() {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (!cfg.isSaturationEnabled()) {
         if (copyFb != null) {
            close();
         }
      } else {
         int satPct = Math.max(0, Math.min(250, Math.round(cfg.getSaturationLevel() * 100.0F)));
         if (satPct != 100) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
               RenderTarget mainFb = mc.getMainRenderTarget();
               if (mainFb != null && mainFb.getColorTextureView() != null && mainFb.width > 0 && mainFb.height > 0) {
                  RenderSystem.assertOnRenderThread();
                  ensureCopyFb(mainFb.width, mainFb.height);
                  if (copyFb != null && copyFb.getColorTextureView() != null) {
                     CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Saturation Copy", copyFb.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getCopyPipeline());
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("InSampler", mainFb.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                        pass.draw(0, 3);
                     }

                     try (RenderPass pass = encoder.createRenderPass(() -> "Nocturne Saturation Apply", mainFb.getColorTextureView(), OptionalInt.empty())) {
                        pass.setPipeline(getSatPipeline(satPct));
                        RenderSystem.bindDefaultUniforms(pass);
                        pass.bindTexture("InSampler", copyFb.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
                        pass.draw(0, 3);
                     }
                  }
               }
            }
         }
      }
   }

   private static void ensureCopyFb(int w, int h) {
      if (copyFb == null || w != lastW || h != lastH) {
         close();
         lastW = w;
         lastH = h;
         copyFb = new TextureTarget("nocturne_saturation_copy", w, h, false);
      }
   }

   public static void close() {
      if (copyFb != null) {
         copyFb.destroyBuffers();
         copyFb = null;
      }

      lastW = -1;
      lastH = -1;
   }

   private static RenderPipeline getCopyPipeline() {
      if (copyPipeline == null) {
         copyPipeline = RenderPipelines.register(
            RenderPipeline.builder()
               .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/nocturne_sat_copy"))
               .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
               .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_bloom_copy"))
               .withSampler("InSampler")
               .withDepthWrite(false)
               .withCull(false)
               .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
               .withoutBlend()
               .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
               .build()
         );
      }

      return copyPipeline;
   }

   private static RenderPipeline getSatPipeline(int satPct) {
      return SAT_PIPELINES.computeIfAbsent(
         satPct,
         pct -> RenderPipelines.register(
            RenderPipeline.builder()
               .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/nocturne_saturation_" + pct))
               .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
               .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_saturation"))
               .withSampler("InSampler")
               .withShaderDefine("SATURATION_PERCENT", pct)
               .withDepthWrite(false)
               .withCull(false)
               .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
               .withoutBlend()
               .withVertexFormat(DefaultVertexFormat.EMPTY, Mode.TRIANGLES)
               .build()
         )
      );
   }
}
