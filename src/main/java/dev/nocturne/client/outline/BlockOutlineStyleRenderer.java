package dev.nocturne.client.outline;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

public final class BlockOutlineStyleRenderer {
   private static final int[][] BOX_EDGES = new int[][]{{0, 1}, {1, 5}, {5, 4}, {4, 0}, {2, 3}, {3, 7}, {7, 6}, {6, 2}, {0, 2}, {1, 3}, {5, 7}, {4, 6}};
   private static final float[][][] RUNE_GLYPHS = new float[][][]{
      {{-0.5F, -0.8F, -0.5F, 0.8F}, {-0.5F, 0.8F, 0.5F, 0.2F}, {-0.5F, 0.1F, 0.4F, -0.5F}},
      {{0.0F, -0.8F, 0.0F, 0.8F}, {-0.5F, 0.4F, 0.5F, -0.4F}, {-0.5F, -0.4F, 0.5F, 0.4F}},
      {{-0.5F, -0.8F, 0.5F, 0.8F}, {0.5F, -0.8F, -0.5F, 0.8F}},
      {{0.0F, -0.8F, 0.0F, 0.8F}, {-0.55F, 0.25F, 0.0F, 0.8F}, {0.55F, 0.25F, 0.0F, 0.8F}},
      {{-0.45F, -0.8F, -0.45F, 0.8F}, {-0.45F, 0.8F, 0.45F, 0.3F}, {0.45F, 0.3F, -0.45F, -0.1F}, {-0.45F, -0.1F, 0.5F, -0.8F}},
      {{-0.45F, 0.0F, 0.0F, 0.8F}, {0.0F, 0.8F, 0.45F, 0.0F}, {0.45F, 0.0F, 0.0F, -0.8F}, {0.0F, -0.8F, -0.45F, 0.0F}}
   };

   private BlockOutlineStyleRenderer() {
   }

   public static void render(
      BlockOutlineStyle style,
      PoseStack matrices,
      VertexConsumer vc,
      AABB camBox,
      float lineWidth,
      float glowIntensity,
      double timeSec,
      float lockElapsedSec,
      Direction hitSide
   ) {
      Pose entry = matrices.last();
      float g = Mth.clamp(glowIntensity, 0.0F, 2.0F);
      switch (style) {
         case VOID:
            renderVoid(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case LOCK_ON:
            renderLockOn(entry, vc, camBox, lineWidth, g, timeSec, lockElapsedSec, hitSide);
            break;
         case SATURN:
            renderSaturn(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case HOLOGRAPHIC_SCAN:
            renderHolographicScan(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case ECHO:
            renderEcho(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case BLOODLINE:
            renderBloodline(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case CONSTELLATION:
            renderConstellation(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case BLACK_HOLE:
            renderBlackHole(entry, vc, camBox, lineWidth, g, timeSec, hitSide);
            break;
         case RUNIC:
            renderRunic(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case INFERNO:
            renderInferno(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case SAKURA:
            renderSakura(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case HEARTBEAT:
            renderHeartbeat(entry, vc, camBox, lineWidth, g, timeSec);
            break;
         case DIVINE:
            renderDivine(entry, vc, camBox, lineWidth, g, timeSec);
      }
   }

   private static void renderVoid(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      AABB inner = camBox.inflate(0.003);
      AABB halo = camBox.inflate(0.012);
      float[][] ci = corners(inner);
      float[][] ch = corners(halo);
      int segs = 6;

      for (int e = 0; e < 12; e++) {
         float[] a = ci[BOX_EDGES[e][0]];
         float[] b = ci[BOX_EDGES[e][1]];
         float[] ha = ch[BOX_EDGES[e][0]];
         float[] hb = ch[BOX_EDGES[e][1]];

         for (int s = 0; s < segs; s++) {
            float phase = (float)Math.sin(t * 2.8 + e * 1.93 + s * 2.47);
            if (!(phase < -0.15F)) {
               float vis = Mth.clamp((phase + 0.15F) / 0.65F, 0.0F, 1.0F);
               float t0 = (s + 0.08F) / segs;
               float t1 = (s + 0.88F) / segs;
               int coreCol = withAlpha(lerpRgb(-8704769, -3109633, vis * 0.65F), 0.35F + 0.65F * vis);
               if (g > 0.01F) {
                  int haloCol = withAlpha(-7588353, Math.min(1.0F, 0.32F * vis * g));
                  lineLerp(entry, vc, ha, hb, t0, t1, haloCol, w + 1.6F * g);
               }

               lineLerp(entry, vc, a, b, t0, t1, coreCol, w);
            }
         }
      }
   }

   private static void renderLockOn(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t, float lockElapsedSec, Direction hitSide) {
      float p = Mth.clamp(lockElapsedSec / 0.28F, 0.0F, 1.0F);
      float ease = 1.0F - (float)Math.pow(1.0F - p, 3.0);
      double expand = 0.26 * (1.0 - ease) + 0.005;
      float flash = p < 1.0F ? 1.0F - p : 0.0F;
      int coreCol = withAlpha(lerpRgb(-56264, -25950, flash * 0.65F), 0.96F);
      if (g > 0.01F) {
         int glowCol = withAlpha(-57804, Math.min(1.0F, (0.36F + 0.28F * flash) * g));
         drawCorners(entry, vc, camBox, expand + 0.009, 0.24F, glowCol, w + 1.4F * g);
      }

      drawCorners(entry, vc, camBox, expand, 0.23F, coreCol, w + 0.3F);
      float cx = (float)((camBox.minX + camBox.maxX) * 0.5);
      float cy = (float)((camBox.minY + camBox.maxY) * 0.5);
      float cz = (float)((camBox.minZ + camBox.maxZ) * 0.5);
      float hx = (float)((camBox.maxX - camBox.minX) * 0.5) + 0.016F;
      float hy = (float)((camBox.maxY - camBox.minY) * 0.5) + 0.016F;
      float hz = (float)((camBox.maxZ - camBox.minZ) * 0.5) + 0.016F;
      Direction side = hitSide != null ? hitSide : nearestFaceToCamera(cx, cy, cz);
      float r = Math.min(hx, Math.min(hy, hz)) * (0.26F + 0.12F * (1.0F - ease));
      int retCol = withAlpha(-54724, 0.92F);
      float rot = (float)(t * 1.4);
      float[] face = faceBasis(cx, cy, cz, hx, hy, hz, side);
      drawFaceReticle(entry, vc, face[0], face[1], face[2], face[3], face[4], face[5], face[6], face[7], face[8], r, rot, 16, retCol, w * 0.9F);
   }

   private static void drawFaceReticle(
      Pose entry,
      VertexConsumer vc,
      float cx,
      float cy,
      float cz,
      float ux,
      float uy,
      float uz,
      float vx,
      float vy,
      float vz,
      float r,
      float rot,
      int segs,
      int col,
      float w
   ) {
      for (int i = 0; i < segs; i++) {
         if (i % 4 != 3) {
            float a0 = rot + (float)(i * Math.PI * 2.0 / segs);
            float a1 = rot + (float)((i + 1) * Math.PI * 2.0 / segs);
            float x0 = cx + (ux * (float)Math.cos(a0) + vx * (float)Math.sin(a0)) * r;
            float y0 = cy + (uy * (float)Math.cos(a0) + vy * (float)Math.sin(a0)) * r;
            float z0 = cz + (uz * (float)Math.cos(a0) + vz * (float)Math.sin(a0)) * r;
            float x1 = cx + (ux * (float)Math.cos(a1) + vx * (float)Math.sin(a1)) * r;
            float y1 = cy + (uy * (float)Math.cos(a1) + vy * (float)Math.sin(a1)) * r;
            float z1 = cz + (uz * (float)Math.cos(a1) + vz * (float)Math.sin(a1)) * r;
            line(entry, vc, x0, y0, z0, x1, y1, z1, col, w);
         }
      }

      for (int k = 0; k < 4; k++) {
         float a = (float)(k * Math.PI * 0.5);
         float ca = (float)Math.cos(a);
         float sa = (float)Math.sin(a);
         float rIn = r * 0.65F;
         float rOut = r * 1.38F;
         line(
            entry,
            vc,
            cx + (ux * ca + vx * sa) * rIn,
            cy + (uy * ca + vy * sa) * rIn,
            cz + (uz * ca + vz * sa) * rIn,
            cx + (ux * ca + vx * sa) * rOut,
            cy + (uy * ca + vy * sa) * rOut,
            cz + (uz * ca + vz * sa) * rOut,
            col,
            w
         );
      }
   }

   private static void renderSaturn(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      drawWireframe(entry, vc, camBox, 0.002, withAlpha(-10645, 0.82F), w * 0.85F);
      if (g > 0.01F) {
         drawWireframe(entry, vc, camBox, 0.008, withAlpha(-22488, Math.min(1.0F, 0.28F * g)), w + 0.9F * g);
      }

      float cx = (float)((camBox.minX + camBox.maxX) * 0.5);
      float cy = (float)((camBox.minY + camBox.maxY) * 0.5);
      float cz = (float)((camBox.minZ + camBox.maxZ) * 0.5);
      float rad = (float)(Math.max(camBox.maxX - camBox.minX, Math.max(camBox.maxY - camBox.minY, camBox.maxZ - camBox.minZ)) * 0.84);
      float tiltX = (float)Math.toRadians(22.0 + 11.0 * Math.sin(t * 0.65));
      float tiltZ = (float)Math.toRadians(14.0 * Math.cos(t * 0.48));
      float spin = (float)(t * 1.15);
      drawTiltedRing(entry, vc, cx, cy, cz, rad, tiltX, tiltZ, spin, 40, withAlpha(-10138, 0.95F), w + 0.5F);
      if (g > 0.01F) {
         drawTiltedRing(entry, vc, cx, cy, cz, rad * 1.07F, tiltX, tiltZ, -spin * 0.6F, 40, withAlpha(-22994, Math.min(1.0F, 0.45F * g)), w * 0.85F);
         drawTiltedRing(entry, vc, cx, cy, cz, rad * 0.93F, tiltX, tiltZ, spin * 1.3F, 36, withAlpha(-3928, Math.min(1.0F, 0.38F * g)), w * 0.7F);
      }
   }

   public static void computeSaturnRingPoint(float rad, float tiltX, float tiltZ, float ang, float[] out) {
      float x = (float)Math.cos(ang) * rad;
      float y = 0.0F;
      float z = (float)Math.sin(ang) * rad;
      float cx = (float)Math.cos(tiltX);
      float sx = (float)Math.sin(tiltX);
      float y1 = y * cx - z * sx;
      float z1 = y * sx + z * cx;
      float cz = (float)Math.cos(tiltZ);
      float sz = (float)Math.sin(tiltZ);
      out[0] = x * cz - y1 * sz;
      out[1] = x * sz + y1 * cz;
      out[2] = z1;
   }

   private static void drawTiltedRing(
      Pose entry, VertexConsumer vc, float cx, float cy, float cz, float rad, float tiltX, float tiltZ, float spin, int segs, int col, float w
   ) {
      float[] p0 = new float[3];
      float[] p1 = new float[3];

      for (int i = 0; i < segs; i++) {
         float a0 = spin + (float)(i * Math.PI * 2.0 / segs);
         float a1 = spin + (float)((i + 1) * Math.PI * 2.0 / segs);
         computeSaturnRingPoint(rad, tiltX, tiltZ, a0, p0);
         computeSaturnRingPoint(rad, tiltX, tiltZ, a1, p1);
         line(entry, vc, cx + p0[0], cy + p0[1], cz + p0[2], cx + p1[0], cy + p1[1], cz + p1[2], col, w);
      }
   }

   private static void renderHolographicScan(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      AABB b = camBox.inflate(0.003);
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;
      float scanFrac = 0.5F + 0.5F * (float)Math.sin(t * 1.85);
      float scanY = y0 + (y1 - y0) * scanFrac;
      float botGlow = Mth.clamp(1.0F - scanFrac * 3.0F, 0.0F, 1.0F);
      float topGlow = Mth.clamp(1.0F - (1.0F - scanFrac) * 3.0F, 0.0F, 1.0F);
      int botCol = withAlpha(lerpRgb(-15681424, -5832742, botGlow), 0.45F + 0.55F * botGlow);
      int topCol = withAlpha(lerpRgb(-15681424, -5832742, topGlow), 0.45F + 0.55F * topGlow);
      drawHorizontalRect(entry, vc, x0, y0, z0, x1, z1, botCol, w * (0.85F + 0.45F * botGlow));
      drawHorizontalRect(entry, vc, x0, y1, z0, x1, z1, topCol, w * (0.85F + 0.45F * topGlow));
      float[][] pillars = new float[][]{{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}};
      int vSegs = 8;

      for (float[] p : pillars) {
         for (int s = 0; s < vSegs; s++) {
            float sy0 = y0 + (y1 - y0) * ((float)s / vSegs);
            float sy1 = y0 + (y1 - y0) * ((float)(s + 1) / vSegs);
            float midY = (sy0 + sy1) * 0.5F;
            float prox = Mth.clamp(1.0F - Math.abs(midY - scanY) / Math.max(0.15F, (y1 - y0) * 0.24F), 0.0F, 1.0F);
            int col = withAlpha(lerpRgb(-15550348, -4915232, prox), 0.35F + 0.65F * prox);
            line(entry, vc, p[0], sy0, p[1], p[0], sy1, p[1], col, w * (0.8F + 0.6F * prox));
         }
      }

      float pad = 0.055F;
      drawHorizontalRect(entry, vc, x0 - pad, scanY, z0 - pad, x1 + pad, z1 + pad, withAlpha(-13041752, 0.96F), w + 0.9F);
      if (g > 0.01F) {
         drawHorizontalRect(
            entry, vc, x0 - pad * 1.4F, scanY, z0 - pad * 1.4F, x1 + pad * 1.4F, z1 + pad * 1.4F, withAlpha(-15409018, Math.min(1.0F, 0.38F * g)), w + 1.8F * g
         );
      }

      int scanLines = 6;

      for (int i = 1; i < scanLines; i++) {
         float ly = y0 + (y1 - y0) * ((float)i / scanLines);
         float prox = Mth.clamp(1.0F - Math.abs(ly - scanY) / Math.max(0.18F, (y1 - y0) * 0.35F), 0.0F, 1.0F);
         int lCol = withAlpha(-14092896, Math.min(1.0F, (0.14F + 0.42F * prox) * Math.max(0.4F, g)));
         drawHorizontalRect(entry, vc, x0, ly, z0, x1, z1, lCol, Math.max(1.0F, w * 0.55F));
      }
   }

   private static void renderEcho(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      drawWireframe(entry, vc, camBox, 0.002, withAlpha(-38732, 0.95F), w);
      if (g > 0.01F) {
         drawWireframe(entry, vc, camBox, 0.007, withAlpha(-49770, Math.min(1.0F, 0.35F * g)), w + 1.0F * g);
      }

      for (int k = 0; k < 3; k++) {
         float phase = (float)((t * 0.72 + k / 3.0) % 1.0);
         float ease = 1.0F - (float)Math.pow(1.0F - phase, 2.2);
         double expand = 0.012 + ease * 0.24;
         float fade = (1.0F - phase) * (1.0F - phase);
         int ghostCol = withAlpha(lerpRgb(-41048, -18212, 1.0F - phase), Math.min(1.0F, 0.78F * fade * Math.max(0.35F, g)));
         drawWireframe(entry, vc, camBox, expand, ghostCol, Math.max(1.0F, w * (0.95F - 0.35F * phase)));
      }
   }

   private static void renderBloodline(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      float pulse = 0.75F + 0.25F * (float)Math.sin(t * 2.4);
      int coreCol = withAlpha(lerpRgb(-5764586, -56784, pulse), 0.94F);
      if (g > 0.01F) {
         int glowCol = withAlpha(-6814192, Math.min(1.0F, 0.42F * pulse * g));
         drawWireframe(entry, vc, camBox, 0.009, glowCol, w + 1.5F * g);
      }

      drawWireframe(entry, vc, camBox, 0.002, coreCol, w + 0.4F);
      AABB b = camBox.inflate(0.005);
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;
      float dy = y1 - y0;

      for (int face = 0; face < 4; face++) {
         for (int r = 0; r < 3; r++) {
            float u = 0.18F + r * 0.32F + 0.05F * (float)Math.sin(face * 3.1 + r * 2.2);
            float flow = (float)((t * 0.32 + face * 0.27 + r * 0.39) % 1.0);
            float dripLen = dy * (0.14F + 0.58F * (float)Math.sin(flow * Math.PI));
            float px;
            float pz;
            switch (face) {
               case 0:
                  px = x0 + (x1 - x0) * u;
                  pz = z0;
                  break;
               case 1:
                  px = x0 + (x1 - x0) * u;
                  pz = z1;
                  break;
               case 2:
                  px = x0;
                  pz = z0 + (z1 - z0) * u;
                  break;
               default:
                  px = x1;
                  pz = z0 + (z1 - z0) * u;
            }

            line(entry, vc, px, y1, pz, px, y1 - dripLen, pz, withAlpha(-1699810, 0.92F), w + 0.9F);
         }
      }
   }

   private static void renderConstellation(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      AABB b = camBox.inflate(0.004);
      float[][] c = corners(b);

      for (int e = 0; e < 12; e++) {
         float shimmer = 0.65F + 0.35F * (float)Math.sin(t * 2.3 + e * 1.1);
         int col = withAlpha(lerpRgb(-8604417, -1379073, shimmer), Math.min(1.0F, 0.72F * shimmer * Math.max(0.5F, g)));
         float[] a = c[BOX_EDGES[e][0]];
         float[] d = c[BOX_EDGES[e][1]];
         line(entry, vc, a[0], a[1], a[2], d[0], d[1], d[2], col, Math.max(1.0F, w * 0.72F));
      }

      int[][] diags = new int[][]{{0, 3}, {1, 7}, {5, 6}, {4, 2}, {2, 7}, {0, 5}};

      for (int i = 0; i < diags.length; i++) {
         float tw = 0.45F + 0.55F * (float)Math.sin(t * 1.9 + i * 1.6);
         int dCol = withAlpha(-4662017, Math.min(1.0F, 0.3F * tw * Math.max(0.4F, g)));
         float[] a = c[diags[i][0]];
         float[] d = c[diags[i][1]];
         line(entry, vc, a[0], a[1], a[2], d[0], d[1], d[2], dCol, Math.max(0.8F, w * 0.5F));
      }
   }

   private static void renderBlackHole(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t, Direction hitSide) {
      drawWireframe(entry, vc, camBox, 0.004, withAlpha(-15071186, 0.95F), w + 0.5F);
      if (g > 0.01F) {
         drawWireframe(entry, vc, camBox, 0.013, withAlpha(-7589121, Math.min(1.0F, 0.55F * g)), w + 1.6F * g);
      }

      float cx = (float)((camBox.minX + camBox.maxX) * 0.5);
      float cy = (float)((camBox.minY + camBox.maxY) * 0.5);
      float cz = (float)((camBox.minZ + camBox.maxZ) * 0.5);
      float hx = (float)((camBox.maxX - camBox.minX) * 0.5) + 0.02F;
      float hy = (float)((camBox.maxY - camBox.minY) * 0.5) + 0.02F;
      float hz = (float)((camBox.maxZ - camBox.minZ) * 0.5) + 0.02F;
      Direction side = hitSide != null ? hitSide : nearestFaceToCamera(cx, cy, cz);
      float[] fb = faceBasis(cx, cy, cz, hx, hy, hz, side);
      float fx = fb[0];
      float fy = fb[1];
      float fz = fb[2];
      float ux = fb[3];
      float uy = fb[4];
      float uz = fb[5];
      float vx = fb[6];
      float vy = fb[7];
      float vz = fb[8];
      float maxR = Math.min(hx, Math.min(hy, hz)) * 0.92F;
      int arms = 5;
      int steps = 16;

      for (int arm = 0; arm < arms; arm++) {
         float armBase = (float)(arm * ((Math.PI * 2) / arms) + t * 2.1);

         for (int s = 0; s < steps; s++) {
            float f0 = (float)s / steps;
            float f1 = (float)(s + 1) / steps;
            float r0 = maxR * (1.0F - f0 * 0.86F);
            float r1 = maxR * (1.0F - f1 * 0.86F);
            float a0 = armBase + f0 * 3.1F;
            float a1 = armBase + f1 * 3.1F;
            float p0x = fx + (ux * (float)Math.cos(a0) + vx * (float)Math.sin(a0)) * r0;
            float p0y = fy + (uy * (float)Math.cos(a0) + vy * (float)Math.sin(a0)) * r0;
            float p0z = fz + (uz * (float)Math.cos(a0) + vz * (float)Math.sin(a0)) * r0;
            float p1x = fx + (ux * (float)Math.cos(a1) + vx * (float)Math.sin(a1)) * r1;
            float p1y = fy + (uy * (float)Math.cos(a1) + vy * (float)Math.sin(a1)) * r1;
            float p1z = fz + (uz * (float)Math.cos(a1) + vz * (float)Math.sin(a1)) * r1;
            float fade = (float)Math.sin(f0 * Math.PI);
            int col = withAlpha(lerpRgb(-9494785, -1922817, f0), Math.min(1.0F, 0.88F * fade * Math.max(0.45F, g)));
            line(entry, vc, p0x, p0y, p0z, p1x, p1y, p1z, col, w * 0.95F);
         }
      }

      float horizonR = maxR * 0.22F;

      for (int i = 0; i < 16; i++) {
         float a0 = (float)(i * Math.PI * 2.0 / 16.0);
         float a1 = (float)((i + 1) * Math.PI * 2.0 / 16.0);
         line(
            entry,
            vc,
            fx + (ux * (float)Math.cos(a0) + vx * (float)Math.sin(a0)) * horizonR,
            fy + (uy * (float)Math.cos(a0) + vy * (float)Math.sin(a0)) * horizonR,
            fz + (uz * (float)Math.cos(a0) + vz * (float)Math.sin(a0)) * horizonR,
            fx + (ux * (float)Math.cos(a1) + vx * (float)Math.sin(a1)) * horizonR,
            fy + (uy * (float)Math.cos(a1) + vy * (float)Math.sin(a1)) * horizonR,
            fz + (uz * (float)Math.cos(a1) + vz * (float)Math.sin(a1)) * horizonR,
            withAlpha(-4427521, Math.min(1.0F, 0.85F * Math.max(0.4F, g))),
            w
         );
      }
   }

   private static void renderRunic(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      AABB b = camBox.inflate(0.008);
      float[][] c = corners(b);
      float cx = (float)((b.minX + b.maxX) * 0.5);
      float cy = (float)((b.minY + b.maxY) * 0.5);
      float cz = (float)((b.minZ + b.maxZ) * 0.5);
      int runesPerEdge = 5;
      float glyphSize = 0.044F;

      for (int e = 0; e < 12; e++) {
         float[] a = c[BOX_EDGES[e][0]];
         float[] d = c[BOX_EDGES[e][1]];
         float ex = d[0] - a[0];
         float ey = d[1] - a[1];
         float ez = d[2] - a[2];
         float elen = Math.max(1.0E-4F, (float)Math.sqrt(ex * ex + ey * ey + ez * ez));
         float tx = ex / elen;
         float ty = ey / elen;
         float tz = ez / elen;
         float mx = (a[0] + d[0]) * 0.5F - cx;
         float my = (a[1] + d[1]) * 0.5F - cy;
         float mz = (a[2] + d[2]) * 0.5F - cz;
         float px = ty * mz - tz * my;
         float py = tz * mx - tx * mz;
         float pz = tx * my - ty * mx;
         float plen = Math.max(1.0E-4F, (float)Math.sqrt(px * px + py * py + pz * pz));
         px /= plen;
         py /= plen;
         pz /= plen;

         for (int r = 0; r < runesPerEdge; r++) {
            float u = (float)(((float)r / runesPerEdge + t * 0.18 + e * 0.07) % 1.0);
            float edgeFade = Mth.clamp(Math.min(u, 1.0F - u) * 7.0F, 0.0F, 1.0F);
            float breath = 0.45F + 0.55F * (float)Math.sin(t * 2.6 + e * 1.7 + r * 2.3);
            float alpha = edgeFade * breath;
            if (!(alpha <= 0.08F)) {
               float gx = a[0] + ex * u;
               float gy = a[1] + ey * u;
               float gz = a[2] + ez * u;
               float[][] glyph = RUNE_GLYPHS[(e * 3 + r) % RUNE_GLYPHS.length];
               int col = withAlpha(lerpRgb(-15410996, -6488074, breath), Math.min(1.0F, alpha * 0.95F * Math.max(0.55F, g)));

               for (float[] seg : glyph) {
                  float sx0 = gx + (tx * seg[0] + px * seg[1]) * glyphSize;
                  float sy0 = gy + (ty * seg[0] + py * seg[1]) * glyphSize;
                  float sz0 = gz + (tz * seg[0] + pz * seg[1]) * glyphSize;
                  float sx1 = gx + (tx * seg[2] + px * seg[3]) * glyphSize;
                  float sy1 = gy + (ty * seg[2] + py * seg[3]) * glyphSize;
                  float sz1 = gz + (tz * seg[2] + pz * seg[3]) * glyphSize;
                  line(entry, vc, sx0, sy0, sz0, sx1, sy1, sz1, col, w * 0.85F);
               }
            }
         }
      }
   }

   private static void renderInferno(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      AABB b = camBox.inflate(0.003);
      float[][] c = corners(b);

      for (int e = 0; e < 12; e++) {
         float[] a = c[BOX_EDGES[e][0]];
         float[] d = c[BOX_EDGES[e][1]];
         float flicker = 0.65F + 0.35F * (float)Math.sin(t * 11.0 + e * 2.1) * (float)Math.cos(t * 7.3 + e);
         int baseRgb = e < 4 ? -55288 : (e < 8 ? -14296 : -38896);
         int col = withAlpha(lerpRgb(baseRgb, -5530, flicker * 0.45F), 0.78F + 0.22F * flicker);
         if (g > 0.01F) {
            int halo = withAlpha(-47864, Math.min(1.0F, 0.35F * flicker * g));
            line(entry, vc, a[0], a[1], a[2], d[0], d[1], d[2], halo, w + 1.6F * g);
         }

         line(entry, vc, a[0], a[1], a[2], d[0], d[1], d[2], col, w + 0.2F);
      }
   }

   private static void renderSakura(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      float breath = 0.82F + 0.18F * (float)Math.sin(t * 2.0);
      if (g > 0.01F) {
         drawWireframe(entry, vc, camBox, 0.008, withAlpha(-30536, Math.min(1.0F, 0.26F * breath * g)), w + 0.9F * g);
      }

      drawWireframe(entry, vc, camBox, 0.002, withAlpha(-16166, 0.9F * breath), Math.max(1.0F, w * 0.78F));
   }

   private static void renderHeartbeat(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      float cycle = (float)(t * 0.88 % 1.0);
      float lub = (float)Math.exp(-Math.pow((cycle - 0.14F) / 0.045F, 2.0));
      float dub = 0.75F * (float)Math.exp(-Math.pow((cycle - 0.3F) / 0.042F, 2.0));
      float beat = Mth.clamp(lub + dub, 0.0F, 1.0F);
      double expand = 0.008 + beat * 0.026;
      float thick = w * (0.85F + beat * 0.95F);
      int coreCol = withAlpha(lerpRgb(-6419420, -51626, beat), 0.78F + 0.22F * beat);
      if (g > 0.01F) {
         int haloCol = withAlpha(-1698764, Math.min(1.0F, (0.24F + 0.44F * beat) * g));
         drawWireframe(entry, vc, camBox, expand + 0.01, haloCol, thick + 1.4F * g);
      }

      drawWireframe(entry, vc, camBox, expand, coreCol, thick);
      if (cycle > 0.14F && cycle < 0.82F) {
         float sp = (cycle - 0.14F) / 0.68F;
         float se = 1.0F - (float)Math.pow(1.0F - sp, 2.0);
         int waveCol = withAlpha(-53684, Math.min(1.0F, (1.0F - sp) * (1.0F - sp) * 0.72F * Math.max(0.4F, g)));
         drawWireframe(entry, vc, camBox, 0.02 + se * 0.22, waveCol, Math.max(1.0F, w * 0.85F));
      }

      AABB ext = camBox.inflate(0.018);
      float x0 = (float)ext.minX;
      float x1 = (float)ext.maxX;
      float z0 = (float)ext.minZ;
      float z1 = (float)ext.maxZ;
      float cy = (float)((ext.minY + ext.maxY) * 0.5);
      float amp = (float)((ext.maxY - ext.minY) * (0.14 + 0.2 * beat));
      int ecgCol = withAlpha(-50596, 0.85F + 0.15F * beat);
      drawFaceEcgLine(entry, vc, x0, cy, z0, x1, cy, z0, amp, ecgCol, w);
      drawFaceEcgLine(entry, vc, x1, cy, z0, x1, cy, z1, amp, ecgCol, w);
      drawFaceEcgLine(entry, vc, x1, cy, z1, x0, cy, z1, amp, ecgCol, w);
      drawFaceEcgLine(entry, vc, x0, cy, z1, x0, cy, z0, amp, ecgCol, w);
   }

   private static void drawFaceEcgLine(Pose entry, VertexConsumer vc, float ax, float ay, float az, float bx, float by, float bz, float amp, int col, float w) {
      float[] us = new float[]{0.06F, 0.34F, 0.42F, 0.5F, 0.58F, 0.66F, 0.94F};
      float[] ys = new float[]{0.0F, 0.0F, amp * 0.3F, amp, -amp * 0.62F, amp * 0.22F, 0.0F};

      for (int i = 0; i < us.length - 1; i++) {
         float u0 = us[i];
         float u1 = us[i + 1];
         line(entry, vc, ax + (bx - ax) * u0, ay + ys[i], az + (bz - az) * u0, ax + (bx - ax) * u1, by + ys[i + 1], az + (bz - az) * u1, col, w);
      }
   }

   private static void renderDivine(Pose entry, VertexConsumer vc, AABB camBox, float w, float g, double t) {
      float shimmer = 0.8F + 0.2F * (float)Math.sin(t * 2.2);
      if (g > 0.01F) {
         drawWireframe(entry, vc, camBox, 0.008, withAlpha(-16328, Math.min(1.0F, 0.3F * shimmer * g)), w + 1.0F * g);
      }

      drawWireframe(entry, vc, camBox, 0.002, withAlpha(-6776, 0.9F * shimmer), Math.max(1.0F, w * 0.78F));
      AABB b = camBox.inflate(0.006);
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;
      float dy = y1 - y0;
      int arcCol = withAlpha(-9626, Math.min(1.0F, 0.68F * shimmer * Math.max(0.5F, g)));
      int segs = 10;
      float[][][] facePairs = new float[][][]{
         {{x0, y1, z0}, {x1, y1, z0}}, {{x1, y1, z0}, {x1, y1, z1}}, {{x1, y1, z1}, {x0, y1, z1}}, {{x0, y1, z1}, {x0, y1, z0}}
      };

      for (float[][] fp : facePairs) {
         float[] a = fp[0];
         float[] d = fp[1];

         for (int s = 0; s < segs; s++) {
            float u0 = (float)s / segs;
            float u1 = (float)(s + 1) / segs;
            float sag0 = (float)Math.sin(u0 * Math.PI) * dy * 0.52F;
            float sag1 = (float)Math.sin(u1 * Math.PI) * dy * 0.52F;
            line(
               entry,
               vc,
               a[0] + (d[0] - a[0]) * u0,
               a[1] - sag0,
               a[2] + (d[2] - a[2]) * u0,
               a[0] + (d[0] - a[0]) * u1,
               a[1] - sag1,
               a[2] + (d[2] - a[2]) * u1,
               arcCol,
               Math.max(1.0F, w * 0.7F)
            );
         }
      }

      float cx = (float)((camBox.minX + camBox.maxX) * 0.5);
      float cz = (float)((camBox.minZ + camBox.maxZ) * 0.5);
      float haloY = y1 + 0.22F + (float)Math.sin(t * 1.8) * 0.025F;
      float haloR = (float)(Math.max(x1 - x0, z1 - z0) * 0.36);
      float spin = (float)(t * 0.75);
      drawTiltedRing(entry, vc, cx, haloY, cz, haloR, 0.08F, 0.0F, spin, 32, withAlpha(-4452, 0.96F), w + 0.4F);
      if (g > 0.01F) {
         drawTiltedRing(entry, vc, cx, haloY, cz, haloR * 1.09F, 0.08F, 0.0F, -spin * 0.5F, 32, withAlpha(-15306, Math.min(1.0F, 0.4F * g)), w + 1.1F * g);
      }
   }

   private static Direction nearestFaceToCamera(float cx, float cy, float cz) {
      float ax = Math.abs(cx);
      float ay = Math.abs(cy);
      float az = Math.abs(cz);
      if (ax >= ay && ax >= az) {
         return cx > 0.0F ? Direction.WEST : Direction.EAST;
      } else if (ay >= ax && ay >= az) {
         return cy > 0.0F ? Direction.DOWN : Direction.UP;
      } else {
         return cz > 0.0F ? Direction.NORTH : Direction.SOUTH;
      }
   }

   private static float[] faceBasis(float cx, float cy, float cz, float hx, float hy, float hz, Direction side) {
      return switch (side) {
         case UP -> new float[]{cx, cy + hy, cz, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         case DOWN -> new float[]{cx, cy - hy, cz, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         case EAST -> new float[]{cx + hx, cy, cz, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         case WEST -> new float[]{cx - hx, cy, cz, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         case SOUTH -> new float[]{cx, cy, cz + hz, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F};
         case NORTH -> new float[]{cx, cy, cz - hz, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F};
      };
   }

   private static float[][] corners(AABB b) {
      float x0 = (float)b.minX;
      float y0 = (float)b.minY;
      float z0 = (float)b.minZ;
      float x1 = (float)b.maxX;
      float y1 = (float)b.maxY;
      float z1 = (float)b.maxZ;
      return new float[][]{{x0, y0, z0}, {x1, y0, z0}, {x0, y1, z0}, {x1, y1, z0}, {x0, y0, z1}, {x1, y0, z1}, {x0, y1, z1}, {x1, y1, z1}};
   }

   private static void drawWireframe(Pose entry, VertexConsumer vc, AABB camBox, double expand, int argb, float w) {
      AABB b = camBox.inflate(expand);
      float[][] c = corners(b);

      for (int[] e : BOX_EDGES) {
         float[] a = c[e[0]];
         float[] d = c[e[1]];
         line(entry, vc, a[0], a[1], a[2], d[0], d[1], d[2], argb, w);
      }
   }

   private static void drawCorners(Pose entry, VertexConsumer vc, AABB camBox, double expand, float armRatio, int argb, float w) {
      AABB box = camBox.inflate(expand);
      float x0 = (float)box.minX;
      float y0 = (float)box.minY;
      float z0 = (float)box.minZ;
      float x1 = (float)box.maxX;
      float y1 = (float)box.maxY;
      float z1 = (float)box.maxZ;
      float lx = (x1 - x0) * armRatio;
      float ly = (y1 - y0) * armRatio;
      float lz = (z1 - z0) * armRatio;
      float[] xs = new float[]{x0, x1};
      float[] ys = new float[]{y0, y1};
      float[] zs = new float[]{z0, z1};

      for (int ix = 0; ix < 2; ix++) {
         float x = xs[ix];
         float dx = ix == 0 ? lx : -lx;

         for (int iy = 0; iy < 2; iy++) {
            float y = ys[iy];
            float dy = iy == 0 ? ly : -ly;

            for (int iz = 0; iz < 2; iz++) {
               float z = zs[iz];
               float dz = iz == 0 ? lz : -lz;
               line(entry, vc, x, y, z, x + dx, y, z, argb, w);
               line(entry, vc, x, y, z, x, y + dy, z, argb, w);
               line(entry, vc, x, y, z, x, y, z + dz, argb, w);
            }
         }
      }
   }

   private static void drawHorizontalRect(Pose entry, VertexConsumer vc, float x0, float y, float z0, float x1, float z1, int argb, float w) {
      line(entry, vc, x0, y, z0, x1, y, z0, argb, w);
      line(entry, vc, x1, y, z0, x1, y, z1, argb, w);
      line(entry, vc, x1, y, z1, x0, y, z1, argb, w);
      line(entry, vc, x0, y, z1, x0, y, z0, argb, w);
   }

   private static void lineLerp(Pose entry, VertexConsumer vc, float[] a, float[] b, float t0, float t1, int argb, float w) {
      line(
         entry,
         vc,
         a[0] + (b[0] - a[0]) * t0,
         a[1] + (b[1] - a[1]) * t0,
         a[2] + (b[2] - a[2]) * t0,
         a[0] + (b[0] - a[0]) * t1,
         a[1] + (b[1] - a[1]) * t1,
         a[2] + (b[2] - a[2]) * t1,
         argb,
         w
      );
   }

   private static void line(Pose entry, VertexConsumer vc, float x1, float y1, float z1, float x2, float y2, float z2, int argb, float w) {
      float nx = x2 - x1;
      float ny = y2 - y1;
      float nz = z2 - z1;
      float len = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
      if (len > 1.0E-5F) {
         nx /= len;
         ny /= len;
         nz /= len;
      }

      vc.addVertex(entry, x1, y1, z1).setColor(argb).setNormal(entry, nx, ny, nz).setLineWidth(w);
      vc.addVertex(entry, x2, y2, z2).setColor(argb).setNormal(entry, nx, ny, nz).setLineWidth(w);
   }

   private static int withAlpha(int argb, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      return a << 24 | argb & 16777215;
   }

   private static int lerpRgb(int a, int b, float t) {
      float c = Mth.clamp(t, 0.0F, 1.0F);
      int r = Math.round((a >> 16 & 0xFF) + ((b >> 16 & 0xFF) - (a >> 16 & 0xFF)) * c);
      int g = Math.round((a >> 8 & 0xFF) + ((b >> 8 & 0xFF) - (a >> 8 & 0xFF)) * c);
      int bl = Math.round((a & 0xFF) + ((b & 0xFF) - (a & 0xFF)) * c);
      return 0xFF000000 | r << 16 | g << 8 | bl;
   }

   private static float hash01(int n) {
      int h = n * 747796405 + 289133645;
      h = (h >>> (h >>> 28) + 4 ^ h) * 277803737;
      h = h >>> 22 ^ h;
      return (h & 65535) / 65535.0F;
   }
}
