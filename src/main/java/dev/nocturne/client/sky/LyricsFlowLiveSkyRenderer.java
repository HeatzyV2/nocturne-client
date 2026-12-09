package dev.nocturne.client.sky;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class LyricsFlowLiveSkyRenderer {
   private static final Identifier PARAM_TEX_ID = Identifier.fromNamespaceAndPath("nocturne", "live_sky_params");
   private static final RenderPipeline PIPELINE = RenderPipelines.register(
      RenderPipeline.builder()
         .withLocation(Identifier.fromNamespaceAndPath("nocturne", "pipeline/nocturne_live_sky"))
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withVertexShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_live_sky"))
         .withFragmentShader(Identifier.fromNamespaceAndPath("nocturne", "core/nocturne_live_sky"))
         .withSampler("Sampler0")
         .withBlend(BlendFunction.TRANSLUCENT)
         .withDepthWrite(false)
         .withCull(false)
         .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, Mode.QUADS)
         .build()
   );
   private static final float S = 100.0F;
   private static final float[][] CUBE_FACES = new float[][]{
      {-100.0F, 100.0F, -100.0F, -100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F, 100.0F, -100.0F},
      {-100.0F, -100.0F, 100.0F, -100.0F, -100.0F, -100.0F, 100.0F, -100.0F, -100.0F, 100.0F, -100.0F, 100.0F},
      {-100.0F, 100.0F, 100.0F, -100.0F, -100.0F, 100.0F, 100.0F, -100.0F, 100.0F, 100.0F, 100.0F, 100.0F},
      {100.0F, 100.0F, -100.0F, 100.0F, -100.0F, -100.0F, -100.0F, -100.0F, -100.0F, -100.0F, 100.0F, -100.0F},
      {100.0F, 100.0F, 100.0F, 100.0F, -100.0F, 100.0F, 100.0F, -100.0F, -100.0F, 100.0F, 100.0F, -100.0F},
      {-100.0F, 100.0F, -100.0F, -100.0F, -100.0F, -100.0F, -100.0F, -100.0F, 100.0F, -100.0F, 100.0F, 100.0F}
   };
   private static DynamicTexture paramTexture;
   private static final int[] lastParams = new int[16];
   private static final int[] nextParams = new int[16];
   private static boolean initialized = false;
   private static boolean failed = false;

   private LyricsFlowLiveSkyRenderer() {
   }

   public static boolean render(CustomSkyTheme theme) {
      if (!failed && theme != null && theme.isLiveShaderSky()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.getMainRenderTarget() == null || mc.getTextureManager() == null) {
            return false;
         }

         if (!ensureInitialized(mc)) {
            return false;
         }

         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         float speed = Math.max(0.05F, cfg.getSkyAnimationSpeed());
         double tSec = System.currentTimeMillis() % 10000000L / 1000.0 * speed;
         float skyTime = (float)(tSec * 2.2);
         updateParamTexture(theme, tSec, cfg.isSkyFluidEffects());

         try (ByteBufferBuilder allocator = ByteBufferBuilder.exactlySized(24 * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bb = new BufferBuilder(allocator, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (float[] f : CUBE_FACES) {
               bb.addVertex(f[0], f[1], f[2]).setUv(skyTime, 0.0F).setColor(128, 255, 255, 255);
               bb.addVertex(f[3], f[4], f[5]).setUv(skyTime, 0.0F).setColor(128, 255, 255, 255);
               bb.addVertex(f[6], f[7], f[8]).setUv(skyTime, 0.0F).setColor(128, 255, 255, 255);
               bb.addVertex(f[9], f[10], f[11]).setUv(skyTime, 0.0F).setColor(128, 255, 255, 255);
            }

            try (MeshData built = bb.buildOrThrow()) {
               GpuBuffer vbo = RenderSystem.getDevice().createBuffer(() -> "Nocturne LiveSky Cube", 32, built.vertexBuffer());

               try {
                  AutoStorageIndexBuffer sib = RenderSystem.getSequentialBuffer(Mode.QUADS);
                  GpuBuffer ibo = sib.getBuffer(36);
                  GpuTextureView colorView = mc.getMainRenderTarget().getColorTextureView();
                  GpuTextureView depthView = mc.getMainRenderTarget().getDepthTextureView();
                  GpuBufferSlice dyn = RenderSystem.getDynamicUniforms()
                     .writeTransform(new Matrix4f(RenderSystem.getModelViewMatrix()), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f());

                  try (RenderPass pass = RenderSystem.getDevice()
                        .createCommandEncoder()
                        .createRenderPass(() -> "Nocturne LyricsFlow Live Sky", colorView, OptionalInt.empty(), depthView, OptionalDouble.empty())) {
                     pass.setPipeline(PIPELINE);
                     RenderSystem.bindDefaultUniforms(pass);
                     pass.setUniform("DynamicTransforms", dyn);
                     pass.bindTexture("Sampler0", paramTexture.getTextureView(), paramTexture.getSampler());
                     pass.setVertexBuffer(0, vbo);
                     pass.setIndexBuffer(ibo, sib.type());
                     pass.drawIndexed(0, 0, 36, 1);
                  }
               } finally {
                  vbo.close();
               }
            }

            return true;
         } catch (Throwable t) {
            NocturneClientMod.LOGGER.warn("[Nocturne LiveSky] Render failed, falling back to panorama: {}", t.getMessage());
            failed = true;
            return false;
         }
      } else {
         return false;
      }
   }

   private static boolean ensureInitialized(Minecraft mc) {
      if (initialized) {
         return !failed;
      }

      try {
         if (!RenderSystem.getDevice().precompilePipeline(PIPELINE).isValid()) {
            NocturneClientMod.LOGGER.warn("[Nocturne LiveSky] Pipeline failed to compile, falling back to panorama.");
            failed = true;
            initialized = true;
            return false;
         } else {
            NativeImage img = new NativeImage(16, 1, false);
            paramTexture = new DynamicTexture(() -> "nocturne_live_sky_params", img);
            mc.getTextureManager().register(PARAM_TEX_ID, paramTexture);
            initialized = true;
            return true;
         }
      } catch (Throwable t) {
         NocturneClientMod.LOGGER.warn("[Nocturne LiveSky] Init error: {}", t.getMessage());
         failed = true;
         initialized = true;
         return false;
      }
   }

   private static void updateParamTexture(CustomSkyTheme theme, double tSec, boolean fluid) {
      int ordinal = theme.getLiveSkyOrdinal();
      float pattern = 1.0F;
      float lively = fluid ? 0.72F : 0.35F;
      float breath = fluid ? 0.88F + 0.12F * (float)Math.sin(tSec * 0.45) : 1.0F;
      float aurora = 1.0F;
      nextParams[0] = rgba(theme.getSkyRgb(), 255);
      nextParams[1] = rgba(theme.getFogRgb(), 255);
      nextParams[2] = rgba(theme.getCloudRgb(), 255);
      nextParams[3] = rgba(theme.getSunriseRgb(), 255);
      LyricsFlowLiveSkyRenderer.CelestialBody body = bodyForOrdinal(ordinal);
      nextParams[4] = body == null ? 0 : rgba(body.color, body.kind + 1);
      nextParams[5] = bytes(b8(pattern / 1.5F), b8(lively), b8(breath), b8(aurora));
      nextParams[6] = body == null ? 0 : pair(body.az * 100.0, (body.el + 90.0) * 100.0);
      nextParams[7] = (body == null ? 0 : pair(body.radius * 1000.0, 0.0) & -65536) | ordinal << 8;
      float[] id = new float[]{1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F};

      for (int i = 0; i < 5; i++) {
         nextParams[8 + i] = pair(enc(id[i * 2]), enc(id[i * 2 + 1]));
      }

      boolean changed = false;
      NativeImage img = paramTexture.getPixels();
      if (img != null) {
         for (int i = 0; i < 16; i++) {
            if (nextParams[i] != lastParams[i]) {
               lastParams[i] = nextParams[i];
               changed = true;
               int v = nextParams[i];
               img.setPixel(i, 0, (v & 0xFF) << 24 | v >>> 8);
            }
         }

         if (changed) {
            paramTexture.upload();
         }
      }
   }

   private static LyricsFlowLiveSkyRenderer.CelestialBody bodyForOrdinal(int ordinal) {
      return switch (ordinal) {
         case 0 -> new LyricsFlowLiveSkyRenderer.CelestialBody(180.0, 12.0, 12.0, 16765803, 3);
         default -> null;
         case 3 -> new LyricsFlowLiveSkyRenderer.CelestialBody(165.0, 24.0, 5.2, 16757850, 2);
         case 4 -> new LyricsFlowLiveSkyRenderer.CelestialBody(60.0, 28.0, 5.0, 12166911, 1);
         case 6 -> new LyricsFlowLiveSkyRenderer.CelestialBody(200.0, 4.0, 3.6, 16761466, 0);
         case 7 -> new LyricsFlowLiveSkyRenderer.CelestialBody(120.0, 38.0, 2.4, 16774368, 0);
         case 8 -> new LyricsFlowLiveSkyRenderer.CelestialBody(60.0, 9.0, 2.6, 16769774, 0);
         case 9 -> new LyricsFlowLiveSkyRenderer.CelestialBody(210.0, 30.0, 2.6, 15398655, 1);
         case 10 -> new LyricsFlowLiveSkyRenderer.CelestialBody(200.0, 26.0, 2.4, 15920861, 1);
         case 12 -> new LyricsFlowLiveSkyRenderer.CelestialBody(200.0, 22.0, 4.4, 16728120, 1);
         case 37 -> new LyricsFlowLiveSkyRenderer.CelestialBody(195.0, 14.0, 6.2, 16765024, 0);
         case 38 -> new LyricsFlowLiveSkyRenderer.CelestialBody(235.0, 26.0, 4.6, 16770728, 0);
         case 39 -> new LyricsFlowLiveSkyRenderer.CelestialBody(262.0, 13.0, 5.4, 16758876, 0);
         case 40 -> new LyricsFlowLiveSkyRenderer.CelestialBody(175.0, 30.0, 3.6, 16769264, 1);
         case 42 -> new LyricsFlowLiveSkyRenderer.CelestialBody(225.0, 34.0, 4.2, 16774876, 0);
      };
   }

   private static int pair(double v1, double v2) {
      int a = (int)Math.max(0L, Math.min(65535L, Math.round(v1)));
      int b = (int)Math.max(0L, Math.min(65535L, Math.round(v2)));
      return a << 16 | b;
   }

   private static double enc(float v) {
      return (Math.max(-2.0F, Math.min(2.0F, v)) + 2.0) / 4.0 * 65535.0;
   }

   private static int b8(float v) {
      return Math.max(0, Math.min(255, Math.round(v * 255.0F)));
   }

   private static int rgba(int rgb, int a) {
      return (rgb & 16777215) << 8 | a & 0xFF;
   }

   private static int bytes(int r, int g, int b, int a) {
      return r << 24 | g << 16 | b << 8 | a;
   }

   private record CelestialBody(double az, double el, double radius, int color, int kind) {
   }
}
