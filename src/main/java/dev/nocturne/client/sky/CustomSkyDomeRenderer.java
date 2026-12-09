package dev.nocturne.client.sky;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.RenderSystem.AutoStorageIndexBuffer;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class CustomSkyDomeRenderer {
   private static final int LON_SEGMENTS = 48;
   private static final int LAT_SEGMENTS = 24;
   private static final int QUAD_COUNT = 1152;
   private static final int INDEX_COUNT = 6912;
   private static final float RADIUS = 100.0F;
   private static GpuBuffer domeVertexBuffer;

   private CustomSkyDomeRenderer() {
   }

   public static boolean isActive() {
      return NocturneClientConfig.getInstance().isCustomSkyEnabled();
   }

   public static boolean renderDome() {
      if (!isActive()) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.getMainRenderTarget() != null && mc.getTextureManager() != null) {
         CustomSkyTheme theme = NocturneClientConfig.getInstance().getCustomSkyTheme();
         if (theme == null) {
            return false;
         }

         if (theme.isLiveShaderSky() && LyricsFlowLiveSkyRenderer.render(theme)) {
            return true;
         }

         ensureDomeBuffer();
         if (domeVertexBuffer == null) {
            return false;
         }

         AbstractTexture texture = mc.getTextureManager().getTexture(theme.getTextureId());
         if (texture == null) {
            return false;
         }

         AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(Mode.QUADS);
         GpuBuffer indexBuffer = shapeIndexBuffer.getBuffer(6912);
         GpuTextureView colorView = mc.getMainRenderTarget().getColorTextureView();
         GpuTextureView depthView = mc.getMainRenderTarget().getDepthTextureView();
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         double seconds = System.currentTimeMillis() / 1000.0;
         float speed = cfg.getSkyAnimationSpeed();
         float slowYaw = (float)(seconds * 0.012 * speed % (Math.PI * 2));
         float tiltRoll = cfg.isSkyFluidEffects() ? (float)(Math.sin(seconds * 0.22 * Math.max(0.4F, speed)) * 0.035) : 0.0F;
         Matrix4f modelView = new Matrix4f(RenderSystem.getModelViewMatrix()).rotateY(slowYaw).rotateZ(tiltRoll);
         Vector4f tint = new Vector4f(1.0F, 1.0F, 1.0F, 1.0F);
         if (cfg.isSkyFluidEffects()) {
            float pulse = (float)Math.sin(seconds * 0.65);
            float shift = (float)Math.cos(seconds * 0.42);
            tint.set(1.0F + 0.07F * pulse, 1.0F + 0.05F * shift, 1.0F + 0.09F * -pulse, 1.0F);
         }

         GpuBufferSlice dynamicUniforms = RenderSystem.getDynamicUniforms().writeTransform(modelView, tint, new Vector3f(), new Matrix4f());

         try (RenderPass pass = RenderSystem.getDevice()
               .createCommandEncoder()
               .createRenderPass(() -> "Nocturne Custom Sky Dome", colorView, OptionalInt.empty(), depthView, OptionalDouble.empty())) {
            pass.setPipeline(RenderPipelines.END_SKY);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", dynamicUniforms);
            pass.bindTexture("Sampler0", texture.getTextureView(), texture.getSampler());
            pass.setVertexBuffer(0, domeVertexBuffer);
            pass.setIndexBuffer(indexBuffer, shapeIndexBuffer.type());
            pass.drawIndexed(0, 0, 6912, 1);
         }

         return true;
      } else {
         return false;
      }
   }

   private static void ensureDomeBuffer() {
      if (domeVertexBuffer == null) {
         int vertexCount = 4608;

         try (ByteBufferBuilder allocator = ByteBufferBuilder.exactlySized(vertexCount * DefaultVertexFormat.POSITION_TEX_COLOR.getVertexSize())) {
            BufferBuilder bb = new BufferBuilder(allocator, Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (int lat = 0; lat < 24; lat++) {
               float v0 = lat / 24.0F;
               float v1 = (lat + 1) / 24.0F;
               double phi0 = v0 * Math.PI;
               double phi1 = v1 * Math.PI;
               float texV0 = v0;
               float texV1 = v1;
               float y0 = (float)(Math.cos(phi0) * 100.0);
               float r0 = (float)(Math.sin(phi0) * 100.0);
               float y1 = (float)(Math.cos(phi1) * 100.0);
               float r1 = (float)(Math.sin(phi1) * 100.0);

               for (int lon = 0; lon < 48; lon++) {
                  float u0 = lon / 48.0F;
                  float u1 = (lon + 1) / 48.0F;
                  double theta0 = u0 * Math.PI * 2.0;
                  double theta1 = u1 * Math.PI * 2.0;
                  float cos0 = (float)Math.cos(theta0);
                  float sin0 = (float)Math.sin(theta0);
                  float cos1 = (float)Math.cos(theta1);
                  float sin1 = (float)Math.sin(theta1);
                  bb.addVertex(r0 * cos0, y0, r0 * sin0).setUv(u0, texV0).setColor(-1);
                  bb.addVertex(r1 * cos0, y1, r1 * sin0).setUv(u0, texV1).setColor(-1);
                  bb.addVertex(r1 * cos1, y1, r1 * sin1).setUv(u1, texV1).setColor(-1);
                  bb.addVertex(r0 * cos1, y0, r0 * sin1).setUv(u1, texV0).setColor(-1);
               }
            }

            try (MeshData built = bb.buildOrThrow()) {
               domeVertexBuffer = RenderSystem.getDevice().createBuffer(() -> "Nocturne Custom Sky Dome Buffer", 32, built.vertexBuffer());
            }
         }
      }
   }
}
