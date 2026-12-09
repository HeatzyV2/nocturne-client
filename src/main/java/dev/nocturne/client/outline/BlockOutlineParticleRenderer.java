package dev.nocturne.client.outline;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.aura.AuraRenderer;
import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BlockOutlineParticleRenderer {
   private static final Identifier TEX_ORB = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_orb.png");
   private static final Identifier TEX_STAR = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_star.png");
   private static final Identifier TEX_CUBE = Identifier.fromNamespaceAndPath("nocturne", "textures/outline/outline_cube.png");
   private static final Identifier TEX_PETAL = Identifier.fromNamespaceAndPath("nocturne", "textures/outline/outline_petal.png");
   private static final Identifier TEX_DROP = Identifier.fromNamespaceAndPath("nocturne", "textures/outline/outline_drop.png");
   private static final Identifier TEX_FLAME = Identifier.fromNamespaceAndPath("nocturne", "textures/outline/outline_flame.png");
   private static double minX;
   private static double minY;
   private static double minZ;
   private static double maxX;
   private static double maxY;
   private static double maxZ;
   private static Direction targetHitSide = null;
   private static long lastUpdateNs = 0L;

   private BlockOutlineParticleRenderer() {
   }

   public static void updateTarget(double x0, double y0, double z0, double x1, double y1, double z1, Direction hitSide) {
      minX = x0;
      minY = y0;
      minZ = z0;
      maxX = x1;
      maxY = y1;
      maxZ = z1;
      targetHitSide = hitSide;
      lastUpdateNs = System.nanoTime();
   }

   public static void clear() {
      lastUpdateNs = 0L;
   }

   public static void render(MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double timeSec) {
      if (lastUpdateNs != 0L && System.nanoTime() - lastUpdateNs <= 120000000L) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (cfg.isBlockOutlineEnabled()) {
            BlockOutlineStyle style = cfg.getBlockOutlineStyle();
            if (style.hasParticles()) {
               double dx = maxX - minX;
               double dy = maxY - minY;
               double dz = maxZ - minZ;
               double cx = (minX + maxX) * 0.5;
               double cy = (minY + maxY) * 0.5;
               double cz = (minZ + maxZ) * 0.5;
               switch (style) {
                  case CORNERS_PARTICLES:
                     renderClassicCornersParticles(consumers, mat, camPos, right, up, timeSec, cfg, dx, dy, dz);
                     break;
                  case LUMINOUS_SPARK:
                     renderClassicLuminousSpark(consumers, mat, camPos, right, up, timeSec, cfg, dx, dy, dz, cx, cz);
                     break;
                  case VOID:
                     renderVoidParticles(consumers, mat, camPos, right, up, timeSec, dx, dy, dz);
                     break;
                  case SATURN:
                     renderSaturnParticles(consumers, mat, camPos, right, up, timeSec, dx, dy, dz, cx, cy, cz);
                     break;
                  case HOLOGRAPHIC_SCAN:
                     renderHolographicScanPlane(consumers, mat, camPos, timeSec, dy);
                     break;
                  case BLOODLINE:
                     renderBloodlineDrops(consumers, mat, camPos, right, up, timeSec, dx, dy, dz);
                     break;
                  case CONSTELLATION:
                     renderConstellationStars(consumers, mat, camPos, right, up, timeSec, dx, dy, dz, cx, cy, cz);
                     break;
                  case BLACK_HOLE:
                     renderBlackHoleVortex(consumers, mat, camPos, right, up, timeSec, dx, dy, dz, cx, cy, cz);
                     break;
                  case RUNIC:
                     renderRunicMotes(consumers, mat, camPos, right, up, timeSec, dx, dy, dz);
                     break;
                  case INFERNO:
                     renderInfernoFlames(consumers, mat, camPos, right, up, timeSec, dx, dy, dz);
                     break;
                  case SAKURA:
                     renderSakuraPetals(consumers, mat, camPos, right, up, timeSec, dx, dy, dz, cx, cy, cz);
                     break;
                  case DIVINE:
                     renderDivineStars(consumers, mat, camPos, right, up, timeSec, dx, dy, dz, cx, cz);
               }
            }
         }
      }
   }

   private static void renderVoidParticles(
      MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double t, double dx, double dy, double dz
   ) {
      VertexConsumer vcCube = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_CUBE));
      int count = 20;

      for (int i = 0; i < count; i++) {
         double cyc = (t * 0.62 + i * 0.193) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         int edge = i % 12;
         double u = fract(Math.sin(i * 17.3 + Math.floor(t * 0.62 + i * 0.193) * 9.7) * 43758.5);
         double[] p = pointOnEdge(edge, u, dx, dy, dz);
         double ox = (p[0] - (minX + maxX) * 0.5) * (0.14 + cyc * 0.34);
         double oy = cyc * 0.18 + (p[1] - (minY + maxY) * 0.5) * (0.1 + cyc * 0.22);
         double oz = (p[2] - (minZ + maxZ) * 0.5) * (0.14 + cyc * 0.34);
         float sz = (0.022F + i % 3 * 0.008F) * env;
         int r = 155 + i % 3 * 24;
         int g = 60 + i % 2 * 35;
         AuraRenderer.emitBillboard(
            vcCube, mat, camPos, right, up, p[0] + ox, p[1] + oy, p[2] + oz, sz, sz, (float)(t * 2.2 + i), r, g, 255, Math.round(230.0F * env), false
         );
      }
   }

   private static void renderSaturnParticles(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double t,
      double dx,
      double dy,
      double dz,
      double cx,
      double cy,
      double cz
   ) {
      float rad = (float)(Math.max(dx, Math.max(dy, dz)) * 0.84);
      float tiltX = (float)Math.toRadians(22.0 + 11.0 * Math.sin(t * 0.65));
      float tiltZ = (float)Math.toRadians(14.0 * Math.cos(t * 0.48));
      float[] pt = new float[3];
      int count = 14;
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));

      for (int i = 0; i < count; i++) {
         float ang = (float)(t * (1.15 + i % 3 * 0.14) + i * ((Math.PI * 2) / count));
         float r = rad * (0.94F + i % 3 * 0.065F);
         BlockOutlineStyleRenderer.computeSaturnRingPoint(r, tiltX, tiltZ, ang, pt);
         float pulse = 0.65F + 0.35F * (float)Math.sin(t * 4.0 + i * 1.3);
         float sz = (0.026F + i % 2 * 0.012F) * pulse;
         AuraRenderer.emitBillboard(
            vcOrb, mat, camPos, right, up, cx + pt[0], cy + pt[1], cz + pt[2], sz * 1.4F, sz * 1.4F, 0.0F, 255, 200, 68, Math.round(195.0F * pulse), false
         );
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));

      for (int i = 0; i < count; i += 2) {
         float ang = (float)(t * (1.15 + i % 3 * 0.14) + i * ((Math.PI * 2) / count));
         float r = rad * (0.94F + i % 3 * 0.065F);
         BlockOutlineStyleRenderer.computeSaturnRingPoint(r, tiltX, tiltZ, ang, pt);
         float pulse = 0.65F + 0.35F * (float)Math.sin(t * 4.0 + i * 1.3);
         float sz = (0.026F + i % 2 * 0.012F) * pulse;
         AuraRenderer.emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            cx + pt[0],
            cy + pt[1],
            cz + pt[2],
            sz * 1.1F,
            sz * 1.1F,
            (float)(t * 2.4 + i),
            255,
            245,
            205,
            Math.round(235.0F * pulse),
            false
         );
      }
   }

   private static void renderHolographicScanPlane(MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, double t, double dy) {
      VertexConsumer vc = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      float scanFrac = 0.5F + 0.5F * (float)Math.sin(t * 1.85);
      float y = (float)(minY + dy * scanFrac - camPos.y);
      float pad = 0.055F;
      float x0 = (float)(minX - pad - camPos.x);
      float x1 = (float)(maxX + pad - camPos.x);
      float z0 = (float)(minZ - pad - camPos.z);
      float z1 = (float)(maxZ + pad - camPos.z);
      emitFlatQuad(vc, mat, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1, 30, 245, 155, 86);
      emitFlatQuad(vc, mat, x0, y, z1, x1, y, z1, x1, y, z0, x0, y, z0, 30, 245, 155, 86);
   }

   private static void renderBloodlineDrops(
      MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double t, double dx, double dy, double dz
   ) {
      VertexConsumer vcDrop = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_DROP));
      int count = 14;

      for (int i = 0; i < count; i++) {
         double cyc = (t * 0.58 + i * 0.237) % 1.0;
         int side = i % 4;
         double u = 0.14 + 0.72 * fract(Math.sin(i * 23.1 + Math.floor(t * 0.58 + i * 0.237) * 11.3) * 12345.6);
         double px;
         double pz;
         switch (side) {
            case 0:
               px = minX + u * dx;
               pz = minZ - 0.012;
               break;
            case 1:
               px = minX + u * dx;
               pz = maxZ + 0.012;
               break;
            case 2:
               px = minX - 0.012;
               pz = minZ + u * dz;
               break;
            default:
               px = maxX + 0.012;
               pz = minZ + u * dz;
         }

         double py;
         float sz;
         float alpha;
         if (cyc < 0.3) {
            float swell = (float)(cyc / 0.3);
            py = maxY - 0.04 * swell;
            sz = 0.016F + 0.02F * swell;
            alpha = 0.55F + 0.45F * swell;
         } else {
            float fall = (float)((cyc - 0.3) / 0.7);
            py = maxY - 0.04 - (dy + 0.32) * (fall * fall);
            sz = 0.036F * (1.0F - fall * 0.35F);
            alpha = 1.0F - Mth.clamp((fall - 0.65F) / 0.35F, 0.0F, 1.0F);
         }

         AuraRenderer.emitBillboard(vcDrop, mat, camPos, right, up, px, py, pz, sz * 0.8F, sz * 1.25F, 0.0F, 225, 16, 26, Math.round(235.0F * alpha), false);
      }
   }

   private static void renderConstellationStars(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double t,
      double dx,
      double dy,
      double dz,
      double cx,
      double cy,
      double cz
   ) {
      double[] xs = new double[]{minX - 0.006, maxX + 0.006};
      double[] ys = new double[]{minY - 0.006, maxY + 0.006};
      double[] zs = new double[]{minZ - 0.006, maxZ + 0.006};
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      int idx = 0;

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               float tw = 0.42F + 0.58F * (float)Math.pow(0.5 + 0.5 * Math.sin(t * (2.6 + idx % 3 * 0.9) + idx * 1.73), 1.6);
               float sz = 0.055F + 0.04F * tw;
               AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, x, y, z, sz * 1.1F, sz * 1.1F, 0.0F, 135, 185, 255, Math.round(165.0F * tw), false);
               idx++;
            }
         }
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));
      idx = 0;

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               float tw = 0.42F + 0.58F * (float)Math.pow(0.5 + 0.5 * Math.sin(t * (2.6 + idx % 3 * 0.9) + idx * 1.73), 1.6);
               float sz = 0.055F + 0.04F * tw;
               AuraRenderer.emitBillboard(
                  vcStar, mat, camPos, right, up, x, y, z, sz * 1.35F, sz * 1.35F, (float)(t * 0.45 + idx), 235, 245, 255, Math.round(250.0F * tw), false
               );
               idx++;
            }
         }
      }

      double rad = Math.max(dx, dz) * 0.82;

      for (int i = 0; i < 12; i++) {
         double ang = t * 0.32 + i * (Math.PI / 6);
         double r = rad * (0.82 + 0.25 * Math.sin(t * 0.7 + i * 2.1));
         double py = cy + Math.sin(t * 0.9 + i * 1.4) * (dy * 0.58);
         float tw = 0.35F + 0.65F * (float)(0.5 + 0.5 * Math.sin(t * 4.5 + i * 2.3));
         float sz = 0.02F * tw;
         AuraRenderer.emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            cx + Math.cos(ang) * r,
            py,
            cz + Math.sin(ang) * r,
            sz,
            sz,
            (float)(t + i),
            195,
            222,
            255,
            Math.round(210.0F * tw),
            false
         );
      }
   }

   private static void renderBlackHoleVortex(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double t,
      double dx,
      double dy,
      double dz,
      double cx,
      double cy,
      double cz
   ) {
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      float glow = Math.max(0.25F, NocturneClientConfig.getInstance().getBlockOutlineGlowIntensity());
      Direction side = targetHitSide != null ? targetHitSide : Direction.UP;
      double hx = dx * 0.5 + 0.025;
      double hy = dy * 0.5 + 0.025;
      double hz = dz * 0.5 + 0.025;
      double fx = cx;
      double fy = cy;
      double fz = cz;
      double ux = 1.0;
      double uy = 0.0;
      double uz = 0.0;
      double vx = 0.0;
      double vy = 0.0;
      double vz = 1.0;
      switch (side) {
         case UP:
            fy = cy + hy;
            break;
         case DOWN:
            fy = cy - hy;
            break;
         case EAST:
            fx = cx + hx;
            ux = 0.0;
            uy = 1.0;
            uz = 0.0;
            vx = 0.0;
            vy = 0.0;
            vz = 1.0;
            break;
         case WEST:
            fx = cx - hx;
            ux = 0.0;
            uy = 1.0;
            uz = 0.0;
            vx = 0.0;
            vy = 0.0;
            vz = 1.0;
            break;
         case SOUTH:
            fz = cz + hz;
            ux = 1.0;
            uy = 0.0;
            uz = 0.0;
            vx = 0.0;
            vy = 1.0;
            vz = 0.0;
            break;
         case NORTH:
            fz = cz - hz;
            ux = 1.0;
            uy = 0.0;
            uz = 0.0;
            vx = 0.0;
            vy = 1.0;
            vz = 0.0;
      }

      double maxR = Math.min(hx, Math.min(hy, hz)) * 1.15;
      int count = 24;

      for (int i = 0; i < count; i++) {
         double cyc = (t * 0.72 + (double)i / count) % 1.0;
         double r = maxR * (1.0 - cyc * 0.92);
         double ang = i * 2.39996 + cyc * 5.6 + t * 1.8;
         float env = (float)Math.sin(cyc * Math.PI);
         float sz = (0.028F + i % 3 * 0.008F) * (1.1F - (float)cyc * 0.5F) * env * Math.min(1.5F, 0.7F + 0.3F * glow);
         double px = fx + (ux * Math.cos(ang) + vx * Math.sin(ang)) * r;
         double py = fy + (uy * Math.cos(ang) + vy * Math.sin(ang)) * r;
         double pz = fz + (uz * Math.cos(ang) + vz * Math.sin(ang)) * r;
         int red = Math.round(140.0F + 90.0F * (float)cyc);
         int grn = Math.round(35.0F + 45.0F * (float)cyc);
         int a = Math.min(255, Math.round(235.0F * env * glow));
         AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, px, py, pz, sz, sz, 0.0F, red, grn, 255, a, false);
      }
   }

   private static void renderRunicMotes(
      MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double t, double dx, double dy, double dz
   ) {
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));

      for (int i = 0; i < 12; i++) {
         double cyc = (t * 0.52 + i * 0.213) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double[] p = pointOnEdge(i % 12, (cyc + i * 0.17) % 1.0, dx, dy, dz);
         float sz = 0.022F * env;
         AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, p[0], p[1] + cyc * 0.12, p[2], sz, sz, 0.0F, 40, 240, 226, Math.round(210.0F * env), false);
      }
   }

   private static void renderInfernoFlames(
      MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double t, double dx, double dy, double dz
   ) {
      VertexConsumer vcFlame = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_FLAME));
      int flames = 24;

      for (int i = 0; i < flames; i++) {
         int edge = i < 12 ? i % 4 : 8 + i % 4;
         double u = i * 0.37 % 1.0;
         double[] p = pointOnEdge(edge, u, dx, dy, dz);
         float sway = (float)Math.sin(t * 7.5 + i * 1.9) * 0.025F;
         float flick = 0.72F + 0.28F * (float)Math.sin(t * 11.2 + i * 2.7);
         float w = 0.075F * flick;
         float h = (0.14F + i % 3 * 0.045F) * flick;
         AuraRenderer.emitBillboard(
            vcFlame, mat, camPos, right, up, p[0] + sway, p[1] + h * 0.42, p[2] + sway * 0.5, w, h, sway * 3.0F, 255, 88, 16, Math.round(185.0F * flick), false
         );
         AuraRenderer.emitBillboard(
            vcFlame,
            mat,
            camPos,
            right,
            up,
            p[0] + sway * 0.5,
            p[1] + h * 0.28,
            p[2] + sway * 0.3,
            w * 0.52F,
            h * 0.62F,
            0.0F,
            255,
            220,
            70,
            Math.round(200.0F * flick),
            false
         );
      }

      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));

      for (int i = 0; i < 14; i++) {
         double cyc = (t * 0.72 + i * 0.173) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double[] p = pointOnEdge(i % 12, fract(i * 0.618 + Math.floor(t * 0.72 + i * 0.173) * 0.31), dx, dy, dz);
         double driftX = Math.sin(t * 3.5 + i * 2.1) * 0.07;
         double driftZ = Math.cos(t * 3.1 + i * 1.7) * 0.07;
         float sz = 0.018F * env;
         AuraRenderer.emitBillboard(
            vcOrb,
            mat,
            camPos,
            right,
            up,
            p[0] + driftX,
            p[1] + cyc * 0.45,
            p[2] + driftZ,
            sz,
            sz,
            0.0F,
            255,
            185 + i % 2 * 55,
            45,
            Math.round(240.0F * env),
            false
         );
      }
   }

   private static void renderSakuraPetals(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double t,
      double dx,
      double dy,
      double dz,
      double cx,
      double cy,
      double cz
   ) {
      VertexConsumer vcPetal = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_PETAL));
      double rad = Math.max(dx, dz) * 0.76;
      int count = 16;

      for (int i = 0; i < count; i++) {
         double cyc = (t * 0.28 + i * 0.197) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double baseAng = i * ((Math.PI * 2) / count) + t * (0.28 + i % 3 * 0.08);
         double r = rad * (0.78 + 0.28 * Math.sin(cyc * Math.PI * 2.0 + i));
         double px = cx + Math.cos(baseAng) * r + Math.sin(t * 1.4 + i) * 0.08;
         double pz = cz + Math.sin(baseAng) * r + Math.cos(t * 1.2 + i) * 0.08;
         double py = maxY + 0.24 - cyc * (dy + 0.36) + Math.sin(t * 2.6 + i * 1.7) * 0.06;
         float spin = (float)(t * (1.1 + i % 4 * 0.45) * (i % 2 == 0 ? 1.0 : -1.0) + i);
         float sz = (0.048F + i % 3 * 0.014F) * (0.65F + 0.35F * env);
         AuraRenderer.emitBillboard(
            vcPetal, mat, camPos, right, up, px, py, pz, sz, sz, spin, 255, 178 + i % 3 * 16, 212 + i % 2 * 18, Math.round(230.0F * env), false
         );
      }
   }

   private static void renderDivineStars(
      MultiBufferSource consumers, Matrix4f mat, Vec3 camPos, Vector3f right, Vector3f up, double t, double dx, double dy, double dz, double cx, double cz
   ) {
      double[] xs = new double[]{minX - 0.006, maxX + 0.006};
      double[] ys = new double[]{minY - 0.006, maxY + 0.006};
      double[] zs = new double[]{minZ - 0.006, maxZ + 0.006};
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      int idx = 0;

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               float tw = 0.5F + 0.5F * (float)Math.sin(t * (2.4 + idx % 3 * 0.7) + idx * 1.5);
               float sz = 0.048F + 0.032F * tw;
               AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, x, y, z, sz * 1.2F, sz * 1.2F, 0.0F, 255, 200, 66, Math.round(160.0F * tw), false);
               idx++;
            }
         }
      }

      double rad = Math.max(dx, dz) * 0.68;

      for (int i = 0; i < 14; i++) {
         double cyc = (t * 0.34 + i * 0.213) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double ang = i * (Math.PI / 7) + t * 0.45;
         double r = rad * (0.75 + 0.25 * Math.sin(i * 1.7 + t));
         double py = minY + cyc * (dy + 0.5);
         float sz = (0.022F + i % 2 * 0.008F) * env;
         AuraRenderer.emitBillboard(
            vcOrb, mat, camPos, right, up, cx + Math.cos(ang) * r, py, cz + Math.sin(ang) * r, sz, sz, 0.0F, 255, 218, 95, Math.round(220.0F * env), false
         );
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));
      idx = 0;

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               float tw = 0.5F + 0.5F * (float)Math.sin(t * (2.4 + idx % 3 * 0.7) + idx * 1.5);
               float sz = 0.048F + 0.032F * tw;
               AuraRenderer.emitBillboard(
                  vcStar, mat, camPos, right, up, x, y, z, sz * 1.3F, sz * 1.3F, (float)(t * 0.6 + idx), 255, 244, 190, Math.round(245.0F * tw), false
               );
               idx++;
            }
         }
      }
   }

   private static void renderClassicCornersParticles(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double timeSec,
      NocturneClientConfig cfg,
      double dx,
      double dy,
      double dz
   ) {
      int argb = cfg.getBlockOutlineColor().getArgb();
      int cr = argb >> 16 & 0xFF;
      int cg = argb >> 8 & 0xFF;
      int cb = argb & 0xFF;
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));
      double[] xs = new double[]{minX - 0.008, maxX + 0.008};
      double[] ys = new double[]{minY - 0.008, maxY + 0.008};
      double[] zs = new double[]{minZ - 0.008, maxZ + 0.008};
      int idx = 0;

      for (double x : xs) {
         for (double y : ys) {
            for (double z : zs) {
               float pulse = 0.55F + 0.45F * (float)Math.sin(timeSec * 4.2 + idx * 0.9);
               float sz = 0.042F * pulse;
               AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, x, y, z, sz, sz, 0.0F, cr, cg, cb, Math.round(215.0F * pulse), false);
               AuraRenderer.emitBillboard(
                  vcOrb, mat, camPos, right, up, x, y, z, sz * 0.48F, sz * 0.48F, 0.0F, 255, 255, 255, Math.round(230.0F * pulse), false
               );
               idx++;
            }
         }
      }

      double[][] facePts = new double[12][4];

      for (int i = 0; i < 12; i++) {
         double cyc = (timeSec * 0.55 + i * 0.271) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         int face = i % 6;
         double u = Math.sin(i * 19.37 + Math.floor(timeSec * 0.55 + i * 0.271) * 7.13) * 0.5 + 0.5;
         double v = Math.cos(i * 31.17 + Math.floor(timeSec * 0.55 + i * 0.271) * 5.41) * 0.5 + 0.5;
         double lift = 0.015 + cyc * 0.09;
         double py;
         double px;
         double pz;
         switch (face) {
            case 0:
               px = minX + u * dx;
               py = maxY + lift;
               pz = minZ + v * dz;
               break;
            case 1:
               px = minX + u * dx;
               py = minY - lift * 0.5;
               pz = minZ + v * dz;
               break;
            case 2:
               px = minX - lift;
               py = minY + v * dy + cyc * 0.06;
               pz = minZ + u * dz;
               break;
            case 3:
               px = maxX + lift;
               py = minY + v * dy + cyc * 0.06;
               pz = minZ + u * dz;
               break;
            case 4:
               px = minX + u * dx;
               py = minY + v * dy + cyc * 0.06;
               pz = minZ - lift;
               break;
            default:
               px = minX + u * dx;
               py = minY + v * dy + cyc * 0.06;
               pz = maxZ + lift;
         }

         float sz = (0.028F + i % 3 * 0.009F) * env;
         facePts[i][0] = px;
         facePts[i][1] = py;
         facePts[i][2] = pz;
         facePts[i][3] = env;
         AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, px, py, pz, sz, sz, 0.0F, cr, cg, cb, Math.round(230.0F * env), false);
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));

      for (int i = 0; i < 12; i++) {
         float env = (float)facePts[i][3];
         float sz = (0.028F + i % 3 * 0.009F) * env;
         AuraRenderer.emitBillboard(
            vcStar,
            mat,
            camPos,
            right,
            up,
            facePts[i][0],
            facePts[i][1],
            facePts[i][2],
            sz * 1.15F,
            sz * 1.15F,
            (float)(timeSec * 2.5 + i),
            255,
            255,
            255,
            Math.round(200.0F * env),
            false
         );
      }
   }

   private static void renderClassicLuminousSpark(
      MultiBufferSource consumers,
      Matrix4f mat,
      Vec3 camPos,
      Vector3f right,
      Vector3f up,
      double timeSec,
      NocturneClientConfig cfg,
      double dx,
      double dy,
      double dz,
      double cx,
      double cz
   ) {
      int argb = cfg.getBlockOutlineColor().getArgb();
      int cr = argb >> 16 & 0xFF;
      int cg = argb >> 8 & 0xFF;
      int cb = argb & 0xFF;
      double rad = Math.max(dx, dz) * 0.66;
      VertexConsumer vcOrb = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_ORB));

      for (int i = 0; i < 18; i++) {
         float frac = i / 18.0F;
         double cyc = (timeSec * 0.65 + frac * 1.43) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double ang = timeSec * 1.35 + frac * Math.PI * 2.0 + cyc * 1.8;
         double r = rad * (0.85 + 0.25 * Math.sin(cyc * Math.PI + i));
         double px = cx + Math.cos(ang) * r;
         double py = minY + cyc * (dy + 0.35);
         double pz = cz + Math.sin(ang) * r;
         float sz = (0.036F + i % 3 * 0.012F) * env;
         AuraRenderer.emitBillboard(vcOrb, mat, camPos, right, up, px, py, pz, sz * 1.35F, sz * 1.35F, 0.0F, cr, cg, cb, Math.round(185.0F * env), false);
      }

      VertexConsumer vcStar = consumers.getBuffer(RenderTypes.entityTranslucentEmissive(TEX_STAR));

      for (int i = 0; i < 18; i++) {
         float frac = i / 18.0F;
         double cyc = (timeSec * 0.65 + frac * 1.43) % 1.0;
         float env = (float)Math.sin(cyc * Math.PI);
         double ang = timeSec * 1.35 + frac * Math.PI * 2.0 + cyc * 1.8;
         double r = rad * (0.85 + 0.25 * Math.sin(cyc * Math.PI + i));
         double px = cx + Math.cos(ang) * r;
         double py = minY + cyc * (dy + 0.35);
         double pz = cz + Math.sin(ang) * r;
         float sz = (0.036F + i % 3 * 0.012F) * env;
         AuraRenderer.emitBillboard(
            vcStar, mat, camPos, right, up, px, py, pz, sz, sz, (float)(timeSec * 3.0 + i), 255, 255, 255, Math.round(240.0F * env), false
         );
      }
   }

   private static double[] pointOnEdge(int edge, double u, double dx, double dy, double dz) {
      return switch (edge % 12) {
         case 0 -> new double[]{minX + u * dx, minY, minZ};
         case 1 -> new double[]{maxX, minY, minZ + u * dz};
         case 2 -> new double[]{maxX - u * dx, minY, maxZ};
         case 3 -> new double[]{minX, minY, maxZ - u * dz};
         case 4 -> new double[]{minX + u * dx, maxY, minZ};
         case 5 -> new double[]{maxX, maxY, minZ + u * dz};
         case 6 -> new double[]{maxX - u * dx, maxY, maxZ};
         case 7 -> new double[]{minX, maxY, maxZ - u * dz};
         case 8 -> new double[]{minX, minY + u * dy, minZ};
         case 9 -> new double[]{maxX, minY + u * dy, minZ};
         case 10 -> new double[]{maxX, minY + u * dy, maxZ};
         default -> new double[]{minX, minY + u * dy, maxZ};
      };
   }

   private static void emitFlatQuad(
      VertexConsumer vc,
      Matrix4f mat,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      int r,
      int g,
      int b,
      int a
   ) {
      int light = 15728880;
      vc.addVertex(mat, x0, y0, z0).setColor(r, g, b, a).setUv(0.35F, 0.35F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x1, y1, z1).setColor(r, g, b, a).setUv(0.65F, 0.35F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x2, y2, z2).setColor(r, g, b, a).setUv(0.65F, 0.65F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
      vc.addVertex(mat, x3, y3, z3).setColor(r, g, b, a).setUv(0.35F, 0.65F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0.0F, 1.0F, 0.0F);
   }

   private static double fract(double x) {
      return x - Math.floor(x);
   }
}
