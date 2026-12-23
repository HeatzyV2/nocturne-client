package dev.nocturne.client.sky;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.Random;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class LyricsFlowWeatherRenderer {
   private static final Identifier SNOWFLAKE_TEX = Identifier.fromNamespaceAndPath("nocturne", "textures/environment/snowflake_crystal.png");
   private static final Identifier NOCTURNE_LOGO = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/gui/nocturne_logo.png");
   private static final int FULL_BRIGHT = 15728880;
   private static final Random RNG = new Random();
   private static final double BOX_XZ = 14.0;
   private static final double BOX_Y = 9.0;
   private static boolean registered = false;
   private static CustomWeatherMode activeType = null;
   private static double[][] particles = new double[0][];
   private static long lastNanos = System.nanoTime();
   private static double[][] boltSegments = null;
   private static long boltFlashAt = 0L;
   private static long nextBoltAt = 0L;

   private LyricsFlowWeatherRenderer() {
   }

   public static void register() {
      if (!registered) {
         registered = true;
         WorldRenderEvents.AFTER_ENTITIES.register(LyricsFlowWeatherRenderer::render);
      }
   }

   private static void render(WorldRenderContext ctx) {
      Minecraft mc = Minecraft.getInstance();
      if (!dev.nocturne.client.core.PerformanceMode.active() && mc != null && mc.level != null && mc.player != null) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         CustomWeatherMode mode = cfg.getCustomWeatherMode();
         if (mode == CustomWeatherMode.SERVER && cfg.isCustomSkyEnabled()) {
            mode = cfg.getCustomSkyTheme().getDefaultWeather();
         }

         PoseStack matrices = ctx.matrices();
         MultiBufferSource consumers = ctx.consumers();
         if (matrices != null && consumers != null) {
            if (cfg.isCustomSkyEnabled() && cfg.getCustomSkyTheme() == CustomSkyTheme.VF_NOCTURNE) {
               renderNocturneSkyEmblem(matrices, consumers);
            }

            if (mode != CustomWeatherMode.SERVER && mode != CustomWeatherMode.CLEAR) {
               long nowNanos = System.nanoTime();
               float dt = Math.min(0.08F, Math.max(5.0E-4F, (float)(nowNanos - lastNanos) / 1.0E9F));
               lastNanos = nowNanos;
               if (mc.isPaused()) {
                  dt = 0.0F;
               }

               Camera camera = mc.gameRenderer.getMainCamera();
               Vec3 camPos = camera.position();
               int targetCount = countFor(mode);
               if (activeType != mode || particles.length != targetCount) {
                  initParticles(mode, targetCount, camPos);
               }

               float yawRad = (float)Math.toRadians(camera.yRot());
               float pitchRad = (float)Math.toRadians(camera.xRot());
               Vector3f right = new Vector3f((float)(-Math.cos(yawRad)), 0.0F, (float)(-Math.sin(yawRad)));
               Vector3f up = new Vector3f(
                  (float)(-Math.sin(yawRad) * Math.sin(pitchRad)), (float)Math.cos(pitchRad), (float)(Math.cos(yawRad) * Math.sin(pitchRad))
               );
               Matrix4f mat = matrices.last().pose();
               boolean isSnowMode = mode == CustomWeatherMode.SNOW || mode == CustomWeatherMode.BLIZZARD;
               VertexConsumer vc = isSnowMode
                  ? consumers.getBuffer(RenderTypes.entityTranslucentEmissive(SNOWFLAKE_TEX))
                  : consumers.getBuffer(RenderTypes.debugQuads());
               double timeSec = nowNanos * 1.0E-9;

               for (double[] p : particles) {
                  double phase = p[3];
                  double speedMul = p[4];
                  double sizeMul = p[5];
                  double colVar = p[6];
                  if (dt > 0.0F) {
                     switch (mode) {
                        case RAIN:
                           p[0] += 0.9 * dt;
                           p[1] -= 17.5 * speedMul * dt;
                           p[2] += 0.3 * dt;
                           break;
                        case THUNDER:
                           p[0] += 3.6 * dt;
                           p[1] -= 22.5 * speedMul * dt;
                           p[2] += 1.4 * dt;
                           break;
                        case SNOW:
                           p[0] += Math.sin(timeSec * 1.1 + phase) * 0.85 * dt;
                           p[1] -= 1.85 * speedMul * dt;
                           p[2] += Math.cos(timeSec * 0.9 + phase) * 0.85 * dt;
                           break;
                        case BLIZZARD:
                           p[0] += (7.8 * speedMul + Math.sin(timeSec * 2.5 + phase) * 1.5) * dt;
                           p[1] -= 4.6 * speedMul * dt;
                           p[2] += 2.8 * speedMul * dt;
                           break;
                        case PETALS:
                           p[0] += (1.3 + Math.sin(timeSec * 1.6 + phase) * 1.1) * dt;
                           p[1] -= 1.25 * speedMul * dt;
                           p[2] += Math.cos(timeSec * 1.3 + phase) * 0.9 * dt;
                           break;
                        case EMBERS:
                           p[0] += Math.sin(timeSec * 2.2 + phase) * 0.7 * dt;
                           p[1] += 1.9 * speedMul * dt;
                           p[2] += Math.cos(timeSec * 1.8 + phase) * 0.7 * dt;
                           break;
                        case FIREFLIES:
                           p[0] += Math.sin(timeSec * 0.85 + phase) * 0.55 * dt;
                           p[1] += Math.sin(timeSec * 1.25 + phase * 1.7) * 0.35 * dt;
                           p[2] += Math.cos(timeSec * 0.75 + phase) * 0.55 * dt;
                     }
                  }

                  p[0] = wrap(p[0], camPos.x, 14.0);
                  p[1] = wrap(p[1], camPos.y, 9.0);
                  p[2] = wrap(p[2], camPos.z, 14.0);
                  if (mode == CustomWeatherMode.RAIN
                     || mode == CustomWeatherMode.THUNDER
                     || mode == CustomWeatherMode.SNOW
                     || mode == CustomWeatherMode.BLIZZARD
                     || mode == CustomWeatherMode.PETALS) {
                     int topY = effectiveRoofY(mc.level, Mth.floor(p[0]), Mth.floor(p[2]), Mth.floor(camPos.y) - 12);
                     if (p[1] < topY) {
                        continue;
                     }
                  }

                  float rx = (float)(p[0] - camPos.x);
                  float ry = (float)(p[1] - camPos.y);
                  float rz = (float)(p[2] - camPos.z);
                  float distSq = rx * rx + ry * ry + rz * rz;
                  if (!(distSq < 0.75F) && !(distSq > 284.2F)) {
                     float dist = (float)Math.sqrt(distSq);
                     float edgeFade = Math.max(0.0F, Math.min(1.0F, 1.0F - (dist - 9.0F) / 6.5F));
                     if (!(edgeFade <= 0.02F)) {
                        switch (mode) {
                           case RAIN: {
                              float halfW = 0.015F;
                              float halfH = (float)(0.34 * sizeMul);
                              int r = 165;
                              int g = 205;
                              int b = 255;
                              int a = Math.round(145.0F * edgeFade);
                              emitStreak(vc, mat, rx, ry, rz, right, 0.05F, 1.0F, 0.02F, halfW, halfH, r, g, b, a);
                              break;
                           }
                           case THUNDER: {
                              float halfW = 0.018F;
                              float halfH = (float)(0.44 * sizeMul);
                              int r = 175;
                              int g = 212;
                              int b = 255;
                              int a = Math.round(170.0F * edgeFade);
                              emitStreak(vc, mat, rx, ry, rz, right, 0.16F, 0.98F, 0.06F, halfW, halfH, r, g, b, a);
                              break;
                           }
                           case SNOW: {
                              float sz = (float)(0.135 * sizeMul);
                              float spin = (float)(timeSec * (0.9 + colVar * 1.2) + phase);
                              int r = 242;
                              int g = 250;
                              int b = 255;
                              int a = Math.round(235.0F * edgeFade);
                              emitTexturedCrystal(vc, mat, rx, ry, rz, right, up, sz, spin, r, g, b, a);
                              break;
                           }
                           case BLIZZARD: {
                              float sz = (float)(0.145 * sizeMul);
                              float spin = (float)(timeSec * (2.2 + colVar * 2.4) + phase);
                              int r = 232;
                              int g = 246;
                              int b = 255;
                              int a = Math.round(240.0F * edgeFade);
                              emitTexturedCrystal(vc, mat, rx, ry, rz, right, up, sz, spin, r, g, b, a);
                              break;
                           }
                           case PETALS: {
                              float sz = (float)(0.065 * sizeMul);
                              boolean pale = colVar > 0.5;
                              int r = 255;
                              int g = pale ? 215 : 165;
                              int b = pale ? 235 : 205;
                              int a = Math.round(220.0F * edgeFade);
                              emitBillboard(vc, mat, rx, ry, rz, right, up, sz * 1.2F, sz * 0.7F, r, g, b, a);
                              break;
                           }
                           case EMBERS: {
                              float sz = (float)(0.045 * sizeMul);
                              boolean hot = colVar > 0.45;
                              int r = 255;
                              int g = hot ? 165 : 85;
                              int b = hot ? 48 : 24;
                              float flicker = 0.7F + 0.3F * (float)Math.sin(timeSec * 8.0 + phase);
                              int a = Math.round(235.0F * edgeFade * flicker);
                              emitBillboard(vc, mat, rx, ry, rz, right, up, sz, sz, r, g, b, a);
                              break;
                           }
                           case FIREFLIES: {
                              float pulse = 0.35F + 0.65F * (float)(0.5 + 0.5 * Math.sin(timeSec * 3.1 + phase));
                              float sz = (float)(0.062 * sizeMul * (0.85 + 0.3 * pulse));
                              int r = 225;
                              int g = 255;
                              int b = 120;
                              int a = Math.round(235.0F * edgeFade * pulse);
                              emitBillboard(vc, mat, rx, ry, rz, right, up, sz, sz, r, g, b, a);
                           }
                        }
                     }
                  }
               }

               if (mode == CustomWeatherMode.THUNDER) {
                  int pTopY = effectiveRoofY(mc.level, mc.player.getBlockX(), mc.player.getBlockZ(), mc.player.getBlockY() - 2);
                  if (mc.player.getEyeY() >= pTopY) {
                     renderLightningBolt(consumers, mat, right);
                  }
               }
            } else {
               activeType = null;
            }
         }
      }
   }

   public static int effectiveRoofY(Level world, int bx, int bz, int minCheckY) {
      int y = world.getHeight(Types.MOTION_BLOCKING, bx, bz);
      int floorY = Math.max(world.getMinY(), minCheckY);
      MutableBlockPos pos = new MutableBlockPos(bx, y - 1, bz);
      if (y > floorY && world.getBlockState(pos).is(Blocks.BARRIER)) {
         for (int scanned = 0; y > floorY && scanned < 64; scanned++) {
            pos.setY(y - 1);
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && !state.is(Blocks.BARRIER) && state.blocksMotion()) {
               return y;
            }

            y--;
         }

         return y;
      } else {
         return y;
      }
   }

   private static void renderNocturneSkyEmblem(PoseStack matrices, MultiBufferSource consumers) {
      double sec = System.nanoTime() * 1.0E-9;
      double az = Math.toRadians(195.0);
      double el = Math.toRadians(26.0);
      Vector3f dir = new Vector3f((float)(-Math.sin(az) * Math.cos(el)), (float)Math.sin(el), (float)(Math.cos(az) * Math.cos(el)));
      Vector3f worldUp = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f pRight = new Vector3f(dir).cross(worldUp).normalize();
      Vector3f pUp = new Vector3f(pRight).cross(dir).normalize();
      float dist = 86.0F;
      float cx = dir.x * dist;
      float cy = dir.y * dist;
      float cz = dir.z * dist;
      float pulse = 1.0F + 0.045F * (float)Math.sin(sec * 1.8);
      float halfSize = 15.5F * pulse;
      Matrix4f mat = matrices.last().pose();
      VertexConsumer logoVc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(NOCTURNE_LOGO));
      emitTexturedCrystal(logoVc, mat, cx, cy, cz, pRight, pUp, halfSize, 0.0F, 255, 68, 92, 235);
      VertexConsumer sparkVc = consumers.getBuffer(RenderTypes.debugQuads());

      for (int i = 0; i < 28; i++) {
         float angle = (float)(sec * (0.45 + i % 3 * 0.22) + i * (Math.PI / 14));
         float rad = 18.5F + i % 4 * 3.8F + (float)Math.sin(sec * 2.0 + i) * 1.4F;
         float ox = (float)Math.cos(angle) * rad;
         float oy = (float)Math.sin(angle) * rad * 0.92F;
         float px = cx + pRight.x * ox + pUp.x * oy;
         float py = cy + pRight.y * ox + pUp.y * oy;
         float pz = cz + pRight.z * ox + pUp.z * oy;
         float sz = i % 3 == 0 ? 0.72F : 0.48F;
         boolean gold = i % 2 == 0;
         int r = 255;
         int g = gold ? 188 : 48;
         int b = gold ? 78 : 76;
         int a = Math.round(165.0F + 75.0F * (float)(0.5 + 0.5 * Math.sin(sec * 3.5 + i * 1.7)));
         emitBillboard(sparkVc, mat, px, py, pz, pRight, pUp, sz, sz, r, g, b, a);
      }
   }

   private static void renderLightningBolt(MultiBufferSource consumers, Matrix4f mat, Vector3f right) {
      long now = System.currentTimeMillis();
      if (now > nextBoltAt) {
         boltFlashAt = now;
         nextBoltAt = now + 5000L + RNG.nextInt(8500);
         boltSegments = createBolt();
      }

      long elapsed = now - boltFlashAt;
      if (boltSegments != null && elapsed >= 0L && elapsed <= 380L) {
         float alpha = elapsed < 80L ? 1.0F : (elapsed < 160L ? 0.25F : Math.max(0.0F, 1.0F - (float)(elapsed - 160L) / 220.0F));
         if (!(alpha <= 0.02F)) {
            VertexConsumer boltVc = consumers.getBuffer(RenderTypes.lightning());
            int aGlow = Math.round(alpha * 110.0F);
            int aCore = Math.round(alpha * 255.0F);

            for (int i = 0; i < boltSegments.length - 1; i++) {
               float x0 = (float)boltSegments[i][0];
               float y0 = (float)boltSegments[i][1];
               float z0 = (float)boltSegments[i][2];
               float x1 = (float)boltSegments[i + 1][0];
               float y1 = (float)boltSegments[i + 1][1];
               float z1 = (float)boltSegments[i + 1][2];
               emitRibbon(boltVc, mat, x0, y0, z0, x1, y1, z1, right, 1.45F, 145, 190, 255, aGlow);
               emitRibbon(boltVc, mat, x0, y0, z0, x1, y1, z1, right, 0.45F, 245, 250, 255, aCore);
            }
         }
      }
   }

   private static double[][] createBolt() {
      double angle = RNG.nextDouble() * Math.PI * 2.0;
      double dist = 48.0 + RNG.nextDouble() * 34.0;
      double bx = Math.cos(angle) * dist;
      double bz = Math.sin(angle) * dist;
      int steps = 11;
      double[][] pts = new double[steps][3];

      for (int i = 0; i < steps; i++) {
         double frac = (double)i / (steps - 1);
         pts[i][0] = bx + (RNG.nextDouble() - 0.5) * 6.5;
         pts[i][1] = 68.0 - frac * 62.0;
         pts[i][2] = bz + (RNG.nextDouble() - 0.5) * 6.5;
         bx = pts[i][0];
         bz = pts[i][2];
      }

      return pts;
   }

   private static void emitRibbon(
      VertexConsumer vc, Matrix4f mat, float x0, float y0, float z0, float x1, float y1, float z1, Vector3f right, float halfW, int r, int g, int b, int a
   ) {
      float rx = right.x * halfW;
      float rz = right.z * halfW;
      vc.addVertex(mat, x0 - rx, y0, z0 - rz).setColor(r, g, b, a);
      vc.addVertex(mat, x0 + rx, y0, z0 + rz).setColor(r, g, b, a);
      vc.addVertex(mat, x1 + rx, y1, z1 + rz).setColor(r, g, b, a);
      vc.addVertex(mat, x1 - rx, y1, z1 - rz).setColor(r, g, b, a);
   }

   private static void emitStreak(
      VertexConsumer vc,
      Matrix4f mat,
      float x,
      float y,
      float z,
      Vector3f right,
      float dirX,
      float dirY,
      float dirZ,
      float halfW,
      float halfH,
      int r,
      int g,
      int b,
      int a
   ) {
      float rx = right.x * halfW;
      float rz = right.z * halfW;
      float dx = dirX * halfH;
      float dy = dirY * halfH;
      float dz = dirZ * halfH;
      vc.addVertex(mat, x - rx - dx, y - dy, z - rz - dz).setColor(r, g, b, a);
      vc.addVertex(mat, x + rx - dx, y - dy, z + rz - dz).setColor(r, g, b, a);
      vc.addVertex(mat, x + rx + dx, y + dy, z + rz + dz).setColor(r, g, b, a / 2);
      vc.addVertex(mat, x - rx + dx, y + dy, z - rz + dz).setColor(r, g, b, a / 2);
   }

   private static void emitTexturedCrystal(
      VertexConsumer vc, Matrix4f mat, float x, float y, float z, Vector3f right, Vector3f up, float halfSize, float spinRad, int r, int g, int b, int a
   ) {
      float c = (float)Math.cos(spinRad) * halfSize;
      float s = (float)Math.sin(spinRad) * halfSize;
      float rx = right.x * c + up.x * s;
      float ry = right.y * c + up.y * s;
      float rz = right.z * c + up.z * s;
      float ux = -right.x * s + up.x * c;
      float uy = -right.y * s + up.y * c;
      float uz = -right.z * s + up.z * c;
      vc.addVertex(mat, x - rx - ux, y - ry - uy, z - rz - uz)
         .setColor(r, g, b, a)
         .setUv(0.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x + rx - ux, y + ry - uy, z + rz - uz)
         .setColor(r, g, b, a)
         .setUv(1.0F, 1.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x + rx + ux, y + ry + uy, z + rz + uz)
         .setColor(r, g, b, a)
         .setUv(1.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x - rx + ux, y - ry + uy, z - rz + uz)
         .setColor(r, g, b, a)
         .setUv(0.0F, 0.0F)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(0.0F, 1.0F, 0.0F);
   }

   private static void emitBillboard(
      VertexConsumer vc, Matrix4f mat, float x, float y, float z, Vector3f right, Vector3f up, float halfW, float halfH, int r, int g, int b, int a
   ) {
      float rx = right.x * halfW;
      float ry = right.y * halfW;
      float rz = right.z * halfW;
      float ux = up.x * halfH;
      float uy = up.y * halfH;
      float uz = up.z * halfH;
      vc.addVertex(mat, x - rx - ux, y - ry - uy, z - rz - uz).setColor(r, g, b, a);
      vc.addVertex(mat, x + rx - ux, y + ry - uy, z + rz - uz).setColor(r, g, b, a);
      vc.addVertex(mat, x + rx + ux, y + ry + uy, z + rz + uz).setColor(r, g, b, a);
      vc.addVertex(mat, x - rx + ux, y - ry + uy, z - rz + uz).setColor(r, g, b, a);
   }

   private static void initParticles(CustomWeatherMode mode, int count, Vec3 camPos) {
      activeType = mode;
      particles = new double[count][7];

      for (int i = 0; i < count; i++) {
         particles[i][0] = camPos.x + (RNG.nextDouble() * 2.0 - 1.0) * 14.0;
         particles[i][1] = camPos.y + (RNG.nextDouble() * 2.0 - 1.0) * 9.0;
         particles[i][2] = camPos.z + (RNG.nextDouble() * 2.0 - 1.0) * 14.0;
         particles[i][3] = RNG.nextDouble() * Math.PI * 2.0;
         particles[i][4] = 0.72 + RNG.nextDouble() * 0.65;
         particles[i][5] = 0.75 + RNG.nextDouble() * 0.6;
         particles[i][6] = RNG.nextDouble();
      }
   }

   private static int countFor(CustomWeatherMode mode) {
      return switch (mode) {
         case RAIN -> 240;
         case THUNDER -> 260;
         case SNOW -> 220;
         case BLIZZARD -> 270;
         case PETALS -> 150;
         case EMBERS -> 95;
         case FIREFLIES -> 50;
         default -> 0;
      };
   }

   private static double wrap(double val, double center, double halfSpan) {
      double d = val - center;
      double span = halfSpan * 2.0;
      if (d > halfSpan) {
         return val - Math.ceil((d - halfSpan) / span) * span;
      } else {
         return d < -halfSpan ? val + Math.ceil((-halfSpan - d) / span) * span : val;
      }
   }
}
