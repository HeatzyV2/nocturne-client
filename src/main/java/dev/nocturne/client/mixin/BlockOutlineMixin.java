package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.outline.BlockOutlineParticleRenderer;
import dev.nocturne.client.outline.BlockOutlineStyle;
import dev.nocturne.client.outline.BlockOutlineStyleRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class BlockOutlineMixin {
   @Unique
   private boolean nocturne$hasSmoothBox = false;
   @Unique
   private double nocturne$minX;
   @Unique
   private double nocturne$minY;
   @Unique
   private double nocturne$minZ;
   @Unique
   private double nocturne$maxX;
   @Unique
   private double nocturne$maxY;
   @Unique
   private double nocturne$maxZ;
   @Unique
   private long nocturne$lastOutlineNs = 0L;
   @Unique
   private BlockPos nocturne$lastBlockPos = null;
   @Unique
   private long nocturne$lockStartNs = 0L;

   @Inject(method = "renderHitOutline", at = @At("HEAD"), cancellable = true)
   private void nocturne$drawCustomBlockOutline(
      PoseStack matrices,
      VertexConsumer vertexConsumer,
      double camX,
      double camY,
      double camZ,
      BlockOutlineRenderState state,
      int color,
      float lineWidth,
      CallbackInfo ci
   ) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isBlockOutlineEnabled() && state != null && state.shape() != null && !state.shape().isEmpty()) {
         BlockPos pos = state.pos();
         AABB localBounds = state.shape().bounds();
         double tMinX = pos.getX() + localBounds.minX;
         double tMinY = pos.getY() + localBounds.minY;
         double tMinZ = pos.getZ() + localBounds.minZ;
         double tMaxX = pos.getX() + localBounds.maxX;
         double tMaxY = pos.getY() + localBounds.maxY;
         double tMaxZ = pos.getZ() + localBounds.maxZ;
         long nowNs = System.nanoTime();
         double dt = this.nocturne$lastOutlineNs == 0L ? 0.016 : Math.min(0.15, (nowNs - this.nocturne$lastOutlineNs) / 1.0E9);
         this.nocturne$lastOutlineNs = nowNs;
         if (this.nocturne$lastBlockPos == null || !this.nocturne$lastBlockPos.equals(pos)) {
            this.nocturne$lastBlockPos = pos.immutable();
            this.nocturne$lockStartNs = nowNs;
         }

         double timeSec = nowNs / 1.0E9;
         float lockElapsedSec = (float)(nowNs - this.nocturne$lockStartNs) / 1.0E9F;
         double dxC = (tMinX + tMaxX - (this.nocturne$minX + this.nocturne$maxX)) * 0.5;
         double dyC = (tMinY + tMaxY - (this.nocturne$minY + this.nocturne$maxY)) * 0.5;
         double dzC = (tMinZ + tMaxZ - (this.nocturne$minZ + this.nocturne$maxZ)) * 0.5;
         double distSq = dxC * dxC + dyC * dyC + dzC * dzC;
         if (this.nocturne$hasSmoothBox && !(distSq > 144.0) && !(dt > 0.14)) {
            double k = 1.0 - Math.exp(-dt * 18.0);
            this.nocturne$minX = this.nocturne$minX + (tMinX - this.nocturne$minX) * k;
            this.nocturne$minY = this.nocturne$minY + (tMinY - this.nocturne$minY) * k;
            this.nocturne$minZ = this.nocturne$minZ + (tMinZ - this.nocturne$minZ) * k;
            this.nocturne$maxX = this.nocturne$maxX + (tMaxX - this.nocturne$maxX) * k;
            this.nocturne$maxY = this.nocturne$maxY + (tMaxY - this.nocturne$maxY) * k;
            this.nocturne$maxZ = this.nocturne$maxZ + (tMaxZ - this.nocturne$maxZ) * k;
         } else {
            this.nocturne$minX = tMinX;
            this.nocturne$minY = tMinY;
            this.nocturne$minZ = tMinZ;
            this.nocturne$maxX = tMaxX;
            this.nocturne$maxY = tMaxY;
            this.nocturne$maxZ = tMaxZ;
            this.nocturne$hasSmoothBox = true;
            distSq = 0.0;
         }

         AABB smoothCamBox = new AABB(
            this.nocturne$minX - camX,
            this.nocturne$minY - camY,
            this.nocturne$minZ - camZ,
            this.nocturne$maxX - camX,
            this.nocturne$maxY - camY,
            this.nocturne$maxZ - camZ
         );
         int argb = cfg.getBlockOutlineColor().getArgb();
         float width = Math.max(lineWidth, cfg.getBlockOutlineWidth());
         float glow = cfg.getBlockOutlineGlowIntensity();
         BlockOutlineStyle style = cfg.getBlockOutlineStyle();
         Minecraft mc = Minecraft.getInstance();
         Direction hitSide = mc != null && mc.hitResult instanceof BlockHitResult bhr ? bhr.getDirection() : null;
         if (style.hasParticles()) {
            BlockOutlineParticleRenderer.updateTarget(
               this.nocturne$minX, this.nocturne$minY, this.nocturne$minZ, this.nocturne$maxX, this.nocturne$maxY, this.nocturne$maxZ, hitSide
            );
         } else {
            BlockOutlineParticleRenderer.clear();
         }

         switch (style) {
            case FULL:
               if (distSq < 1.0E-4) {
                  ShapeRenderer.renderShape(matrices, vertexConsumer, state.shape(), pos.getX() - camX, pos.getY() - camY, pos.getZ() - camZ, argb, width);
               } else {
                  nocturne$drawBoxWireframe(matrices, vertexConsumer, smoothCamBox, 0.002, argb, width);
               }
               break;
            case CORNERS_PARTICLES:
               if (glow > 0.01F) {
                  int haloA = Math.min(255, Math.round(85.0F * glow));
                  int haloArgb = haloA << 24 | argb & 16777215;
                  nocturne$drawCorners(matrices, vertexConsumer, smoothCamBox, 0.008, 0.25F, haloArgb, width + 1.1F * glow);
               }

               nocturne$drawCorners(matrices, vertexConsumer, smoothCamBox, 0.002, 0.24F, argb, width);
               break;
            case LUMINOUS_SPARK:
               if (glow > 0.01F) {
                  int haloA = Math.min(255, Math.round(88.0F * glow));
                  int haloArgb = haloA << 24 | argb & 16777215;
                  nocturne$drawBoxWireframe(matrices, vertexConsumer, smoothCamBox, 0.01, haloArgb, width + 1.4F * glow);
               }

               nocturne$drawBoxWireframe(matrices, vertexConsumer, smoothCamBox, 0.002, argb, width);
               break;
            case CORNER_GLOW:
               if (glow > 0.01F) {
                  int haloA = Math.min(255, Math.round(104.0F * glow));
                  int haloArgb = haloA << 24 | argb & 16777215;
                  nocturne$drawCorners(matrices, vertexConsumer, smoothCamBox, 0.012, 0.28F, haloArgb, width + 1.5F * glow);
               }

               nocturne$drawCorners(matrices, vertexConsumer, smoothCamBox, 0.002, 0.23F, argb, width);
               break;
            default:
               BlockOutlineStyleRenderer.render(style, matrices, vertexConsumer, smoothCamBox, width, glow, timeSec, lockElapsedSec, hitSide);
         }

         ci.cancel();
      } else {
         this.nocturne$hasSmoothBox = false;
         BlockOutlineParticleRenderer.clear();
      }
   }

   @Unique
   private static void nocturne$drawCorners(PoseStack matrices, VertexConsumer consumer, AABB camBox, double expand, float armRatio, int argb, float lineWidth) {
      AABB box = camBox.inflate(expand);
      float minX = (float)box.minX;
      float minY = (float)box.minY;
      float minZ = (float)box.minZ;
      float maxX = (float)box.maxX;
      float maxY = (float)box.maxY;
      float maxZ = (float)box.maxZ;
      float lx = (maxX - minX) * armRatio;
      float ly = (maxY - minY) * armRatio;
      float lz = (maxZ - minZ) * armRatio;
      Pose entry = matrices.last();
      float[] xs = new float[]{minX, maxX};
      float[] ys = new float[]{minY, maxY};
      float[] zs = new float[]{minZ, maxZ};

      for (int ix = 0; ix < 2; ix++) {
         float x = xs[ix];
         float dx = ix == 0 ? lx : -lx;

         for (int iy = 0; iy < 2; iy++) {
            float y = ys[iy];
            float dy = iy == 0 ? ly : -ly;

            for (int iz = 0; iz < 2; iz++) {
               float z = zs[iz];
               float dz = iz == 0 ? lz : -lz;
               nocturne$line(entry, consumer, x, y, z, x + dx, y, z, argb, lineWidth);
               nocturne$line(entry, consumer, x, y, z, x, y + dy, z, argb, lineWidth);
               nocturne$line(entry, consumer, x, y, z, x, y, z + dz, argb, lineWidth);
            }
         }
      }
   }

   @Unique
   private static void nocturne$drawBoxWireframe(PoseStack matrices, VertexConsumer consumer, AABB camBox, double expand, int argb, float lineWidth) {
      AABB box = camBox.inflate(expand);
      float x0 = (float)box.minX;
      float y0 = (float)box.minY;
      float z0 = (float)box.minZ;
      float x1 = (float)box.maxX;
      float y1 = (float)box.maxY;
      float z1 = (float)box.maxZ;
      Pose entry = matrices.last();
      nocturne$line(entry, consumer, x0, y0, z0, x1, y0, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y0, z0, x1, y0, z1, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y0, z1, x0, y0, z1, argb, lineWidth);
      nocturne$line(entry, consumer, x0, y0, z1, x0, y0, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x0, y1, z0, x1, y1, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y1, z0, x1, y1, z1, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y1, z1, x0, y1, z1, argb, lineWidth);
      nocturne$line(entry, consumer, x0, y1, z1, x0, y1, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x0, y0, z0, x0, y1, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y0, z0, x1, y1, z0, argb, lineWidth);
      nocturne$line(entry, consumer, x1, y0, z1, x1, y1, z1, argb, lineWidth);
      nocturne$line(entry, consumer, x0, y0, z1, x0, y1, z1, argb, lineWidth);
   }

   @Unique
   private static void nocturne$drawDashedBox(PoseStack matrices, VertexConsumer consumer, AABB camBox, int argb, float lineWidth) {
      AABB box = camBox.inflate(0.002);
      float x0 = (float)box.minX;
      float y0 = (float)box.minY;
      float z0 = (float)box.minZ;
      float x1 = (float)box.maxX;
      float y1 = (float)box.maxY;
      float z1 = (float)box.maxZ;
      Pose entry = matrices.last();
      float[][] edges = new float[][]{
         {x0, y0, z0, x1, y0, z0},
         {x1, y0, z0, x1, y0, z1},
         {x1, y0, z1, x0, y0, z1},
         {x0, y0, z1, x0, y0, z0},
         {x0, y1, z0, x1, y1, z0},
         {x1, y1, z0, x1, y1, z1},
         {x1, y1, z1, x0, y1, z1},
         {x0, y1, z1, x0, y1, z0},
         {x0, y0, z0, x0, y1, z0},
         {x1, y0, z0, x1, y1, z0},
         {x1, y0, z1, x1, y1, z1},
         {x0, y0, z1, x0, y1, z1}
      };
      int dashes = 4;

      for (float[] e : edges) {
         for (int d = 0; d < dashes; d++) {
            float t0 = (float)d / dashes;
            float t1 = t0 + 0.55F / dashes;
            float ax = e[0] + (e[3] - e[0]) * t0;
            float ay = e[1] + (e[4] - e[1]) * t0;
            float az = e[2] + (e[5] - e[2]) * t0;
            float bx = e[0] + (e[3] - e[0]) * t1;
            float by = e[1] + (e[4] - e[1]) * t1;
            float bz = e[2] + (e[5] - e[2]) * t1;
            nocturne$line(entry, consumer, ax, ay, az, bx, by, bz, argb, lineWidth);
         }
      }
   }

   @Unique
   private static void nocturne$line(Pose entry, VertexConsumer consumer, float x1, float y1, float z1, float x2, float y2, float z2, int argb, float lineWidth) {
      float nx = x2 - x1;
      float ny = y2 - y1;
      float nz = z2 - z1;
      float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (len > 1.0E-5F) {
         nx /= len;
         ny /= len;
         nz /= len;
      }

      consumer.addVertex(entry, x1, y1, z1).setColor(argb).setNormal(entry, nx, ny, nz).setLineWidth(lineWidth);
      consumer.addVertex(entry, x2, y2, z2).setColor(argb).setNormal(entry, nx, ny, nz).setLineWidth(lineWidth);
   }
}
