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
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class CustomSkyEffectsRenderer {
   private static final int TWINKLE_COUNT = 80;
   private static final int METEOR_COUNT = 7;
   private static final int RIBBON_SEGMENTS = 28;
   private static final float SKY_R = 92.0F;
   private static final float[] STAR_THETA = new float[80];
   private static final float[] STAR_PHI = new float[80];
   private static final float[] STAR_PHASE = new float[80];
   private static final float[] STAR_SIZE = new float[80];

   private CustomSkyEffectsRenderer() {
   }

   public static void renderEffects() {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isCustomSkyEnabled()) {
         SkyEffectMode mode = cfg.getSkyEffectMode();
         if (mode != SkyEffectMode.NONE) {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getMainRenderTarget() != null) {
               boolean doMeteors = mode == SkyEffectMode.SHOOTING_STARS || mode == SkyEffectMode.ALL;
               boolean doTwinkle = mode == SkyEffectMode.TWINKLING_STARS || mode == SkyEffectMode.ALL;
               boolean doRibbons = mode == SkyEffectMode.AURORA_RIBBONS || mode == SkyEffectMode.ALL;
               int maxQuads = (doTwinkle ? 80 : 0) + (doMeteors ? 14 : 0) + (doRibbons ? 56 : 0);
               if (maxQuads > 0) {
                  double nowSec = System.currentTimeMillis() / 1000.0;
                  float speed = Math.max(0.25F, cfg.getSkyAnimationSpeed());
                  int themeRgb = cfg.getCustomSkyTheme().getSunriseRgb();
                  int tr = themeRgb >>> 16 & 0xFF;
                  int tg = themeRgb >>> 8 & 0xFF;
                  int tb = themeRgb & 0xFF;
                  int quadCount = 0;

                  try (ByteBufferBuilder allocator = ByteBufferBuilder.exactlySized(maxQuads * 4 * DefaultVertexFormat.POSITION_COLOR.getVertexSize())) {
                     BufferBuilder bb = new BufferBuilder(allocator, Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
                     if (doTwinkle) {
                        for (int i = 0; i < 80; i++) {
                           float pulse = 0.25F + 0.75F * (0.5F + 0.5F * (float)Math.sin(nowSec * (1.8 + i % 5 * 0.45) * speed + STAR_PHASE[i]));
                           int alpha = Mth.clamp(Math.round(pulse * 225.0F), 20, 255);
                           int col = alpha << 24 | 16054527;
                           float phi = STAR_PHI[i];
                           float theta = STAR_THETA[i];
                           float x = (float)(Math.sin(phi) * Math.cos(theta) * 92.0);
                           float y = (float)(Math.cos(phi) * 92.0);
                           float z = (float)(Math.sin(phi) * Math.sin(theta) * 92.0);
                           emitBillboardQuad(bb, x, y, z, STAR_SIZE[i] * (0.75F + 0.45F * pulse), col);
                           quadCount++;
                        }
                     }

                     if (doMeteors) {
                        for (int i = 0; i < 7; i++) {
                           double period = 4.5 + i * 1.37;
                           double phase = (nowSec * speed + i * 2.13) % period;
                           double activeWindow = 1.15;
                           if (!(phase > activeWindow)) {
                              float t = (float)(phase / activeWindow);
                              float env = (float)Math.sin(t * Math.PI);
                              int headAlpha = Mth.clamp(Math.round(env * 245.0F), 0, 255);
                              if (headAlpha >= 6) {
                                 float baseTheta = (float)((i * 1.91 + Math.floor((nowSec * speed + i * 2.13) / period) * 2.3) % (Math.PI * 2));
                                 float startPhi = 0.22F + i % 3 * 0.16F;
                                 float curPhi = startPhi + t * 0.42F;
                                 float curTheta = baseTheta + t * 0.48F;
                                 float tailPhi = Math.max(0.05F, curPhi - 0.11F);
                                 float tailTheta = curTheta - 0.13F;
                                 Vector3f head = spherePos(curPhi, curTheta, 90.0F);
                                 Vector3f tail = spherePos(tailPhi, tailTheta, 90.0F);
                                 Vector3f dir = new Vector3f(head).sub(tail).normalize();
                                 Vector3f toCenter = new Vector3f(head).normalize();
                                 Vector3f side = new Vector3f(dir).cross(toCenter).normalize().mul(0.55F);
                                 int headCol = headAlpha << 24 | 16777215;
                                 int tailCol = 0 | (tr & 0xFF) << 16 | (tg & 0xFF) << 8 | tb & 0xFF;
                                 bb.addVertex(head.x - side.x, head.y - side.y, head.z - side.z).setColor(headCol);
                                 bb.addVertex(head.x + side.x, head.y + side.y, head.z + side.z).setColor(headCol);
                                 bb.addVertex(tail.x + side.x * 0.15F, tail.y + side.y * 0.15F, tail.z + side.z * 0.15F).setColor(tailCol);
                                 bb.addVertex(tail.x - side.x * 0.15F, tail.y - side.y * 0.15F, tail.z - side.z * 0.15F).setColor(tailCol);
                                 quadCount++;
                              }
                           }
                        }
                     }

                     if (doRibbons) {
                        for (int r = 0; r < 2; r++) {
                           float basePhi = 0.52F + r * 0.24F;
                           float ribbonH = 0.15F;
                           int cR = r == 0 ? Math.min(255, tr + 40) : Math.min(255, tb + 30);
                           int cG = r == 0 ? Math.min(255, tg + 120) : Math.min(255, tr + 80);
                           int cB = r == 0 ? Math.min(255, tb + 110) : Math.min(255, tg + 140);

                           for (int s = 0; s < 28; s++) {
                              float u0 = s / 28.0F;
                              float u1 = (s + 1) / 28.0F;
                              float th0 = (float)(u0 * Math.PI * 2.0 + nowSec * 0.08 * speed * (r == 0 ? 1 : -1));
                              float th1 = (float)(u1 * Math.PI * 2.0 + nowSec * 0.08 * speed * (r == 0 ? 1 : -1));
                              float wave0 = (float)Math.sin(u0 * Math.PI * 4.0 + nowSec * 0.8 * speed + r * 2.1);
                              float wave1 = (float)Math.sin(u1 * Math.PI * 4.0 + nowSec * 0.8 * speed + r * 2.1);
                              float p0 = basePhi + wave0 * 0.06F;
                              float p1 = basePhi + wave1 * 0.06F;
                              int botA = Mth.clamp(Math.round((0.18F + 0.14F * (0.5F + 0.5F * wave0)) * 255.0F), 10, 120);
                              int botCol0 = botA << 24 | cR << 16 | cG << 8 | cB;
                              int topCol0 = cR << 16 | cG << 8 | cB;
                              Vector3f b0 = spherePos(p0, th0, 88.0F);
                              Vector3f b1 = spherePos(p1, th1, 88.0F);
                              Vector3f t1 = spherePos(Math.max(0.08F, p1 - ribbonH), th1, 88.0F);
                              Vector3f t0 = spherePos(Math.max(0.08F, p0 - ribbonH), th0, 88.0F);
                              bb.addVertex(b0.x, b0.y, b0.z).setColor(botCol0);
                              bb.addVertex(b1.x, b1.y, b1.z).setColor(botCol0);
                              bb.addVertex(t1.x, t1.y, t1.z).setColor(topCol0);
                              bb.addVertex(t0.x, t0.y, t0.z).setColor(topCol0);
                              quadCount++;
                           }
                        }
                     }

                     if (quadCount != 0) {
                        int indexCount = quadCount * 6;
                        AutoStorageIndexBuffer shapeIndexBuffer = RenderSystem.getSequentialBuffer(Mode.QUADS);
                        GpuBuffer indexBuffer = shapeIndexBuffer.getBuffer(indexCount);
                        GpuTextureView colorView = mc.getMainRenderTarget().getColorTextureView();
                        GpuTextureView depthView = mc.getMainRenderTarget().getDepthTextureView();
                        GpuBufferSlice dynamicUniforms = RenderSystem.getDynamicUniforms()
                           .writeTransform(
                              new Matrix4f(RenderSystem.getModelViewMatrix()), new Vector4f(1.0F, 1.0F, 1.0F, 1.0F), new Vector3f(), new Matrix4f()
                           );

                        try (MeshData built = bb.buildOrThrow()) {
                           GpuBuffer vbo = RenderSystem.getDevice().createBuffer(() -> "Nocturne Sky Effects VBO", 32, built.vertexBuffer());

                           try (RenderPass pass = RenderSystem.getDevice()
                                 .createCommandEncoder()
                                 .createRenderPass(() -> "Nocturne Sky Effects", colorView, OptionalInt.empty(), depthView, OptionalDouble.empty())) {
                              pass.setPipeline(RenderPipelines.SUNRISE_SUNSET);
                              RenderSystem.bindDefaultUniforms(pass);
                              pass.setUniform("DynamicTransforms", dynamicUniforms);
                              pass.setVertexBuffer(0, vbo);
                              pass.setIndexBuffer(indexBuffer, shapeIndexBuffer.type());
                              pass.drawIndexed(0, 0, indexCount, 1);
                           } finally {
                              vbo.close();
                           }
                        }
                     }
                  } catch (Throwable var56) {
                  }
               }
            }
         }
      }
   }

   private static Vector3f spherePos(float phi, float theta, float r) {
      float sinP = (float)Math.sin(phi);
      return new Vector3f(sinP * (float)Math.cos(theta) * r, (float)Math.cos(phi) * r, sinP * (float)Math.sin(theta) * r);
   }

   private static void emitBillboardQuad(BufferBuilder bb, float x, float y, float z, float halfSize, int col) {
      Vector3f normal = new Vector3f(-x, -y, -z).normalize();
      Vector3f up = Math.abs(normal.y) > 0.9F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f right = new Vector3f(normal).cross(up).normalize().mul(halfSize);
      Vector3f realUp = new Vector3f(right).cross(normal).normalize().mul(halfSize);
      bb.addVertex(x - right.x - realUp.x, y - right.y - realUp.y, z - right.z - realUp.z).setColor(col);
      bb.addVertex(x + right.x - realUp.x, y + right.y - realUp.y, z + right.z - realUp.z).setColor(col);
      bb.addVertex(x + right.x + realUp.x, y + right.y + realUp.y, z + right.z + realUp.z).setColor(col);
      bb.addVertex(x - right.x + realUp.x, y - right.y + realUp.y, z - right.z + realUp.z).setColor(col);
   }

   static {
      Random rng = new Random(4242L);

      for (int i = 0; i < 80; i++) {
         STAR_THETA[i] = rng.nextFloat() * (float) (Math.PI * 2);
         STAR_PHI[i] = 0.14F + rng.nextFloat() * 1.15F;
         STAR_PHASE[i] = rng.nextFloat() * (float) (Math.PI * 2);
         STAR_SIZE[i] = 0.42F + rng.nextFloat() * 0.55F;
      }
   }
}
