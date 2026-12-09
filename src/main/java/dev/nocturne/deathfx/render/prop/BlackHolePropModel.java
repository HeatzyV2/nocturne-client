package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.Easing;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.joml.Vector3f;

public final class BlackHolePropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/black_hole.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float SINGULARITY_Y_BLOCKS = 0.375F;
   private static final float SINGULARITY_Z_BLOCKS = 0.6875F;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float GOLDEN_ANGLE = 2.3999631F;
   private static final float BLACK_U0 = 0.0625F;
   private static final float BLACK_U1 = 0.40625F;
   private static final float BLACK_V0 = 0.0625F;
   private static final float BLACK_V1 = 0.40625F;
   private static final float PHOTON_U0 = 0.53125F;
   private static final float PHOTON_U1 = 0.9375F;
   private static final float PHOTON_V0 = 0.0625F;
   private static final float PHOTON_V1 = 0.4375F;
   private static final float NEBULA_U0 = 0.03125F;
   private static final float NEBULA_U1 = 0.96875F;
   private static final float NEBULA_V0 = 0.53125F;
   private static final float NEBULA_V1 = 0.96875F;

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         matrices.pushPose();
         matrices.translate(0.0F, 0.375F, 0.6875F);
         matrices.pushPose();
         matrices.mulPose(Axis.XP.rotationDegrees(74.0F));
         matrices.mulPose(Axis.ZP.rotationDegrees(-10.0F));
         this.renderAccretionHaloBands(matrices.last(), vertices, t, effectiveAlpha);
         this.renderPhotonRings(matrices.last(), vertices, t, effectiveAlpha);
         matrices.popPose();
         matrices.pushPose();
         matrices.mulPose(Axis.XP.rotationDegrees(96.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(12.0F));
         this.renderLensingArcHalo(matrices.last(), vertices, t, effectiveAlpha * 0.62F);
         matrices.popPose();
         matrices.pushPose();
         matrices.mulPose(Axis.ZP.rotationDegrees(90.0F));
         matrices.mulPose(Axis.YP.rotationDegrees(-25.0F));
         this.renderLensingArcHalo(matrices.last(), vertices, t, effectiveAlpha * 0.48F);
         matrices.popPose();
         this.renderEventHorizonSphere(matrices.last(), vertices, 0.54F, effectiveAlpha);
         this.renderInwardParticles(matrices.last(), vertices, t, effectiveAlpha);
         this.renderSuctionParticleStreaks(matrices.last(), vertices, t, effectiveAlpha);
         matrices.popPose();
      }
   }

   private void renderEventHorizonSphere(Pose entry, VertexConsumer vertices, float radius, float alpha) {
      int a = toAlphaByte(alpha);
      if (a > 1) {
         int slices = 16;
         int stacks = 12;
         int blackCol = ARGB.color(a, 0, 0, 0);

         for (int stack = 0; stack < stacks; stack++) {
            float phi0 = (float)(Math.PI * stack / stacks);
            float phi1 = (float)(Math.PI * (stack + 1) / stacks);

            for (int slice = 0; slice < slices; slice++) {
               float th0 = (float) (Math.PI * 2) * slice / slices;
               float th1 = (float) (Math.PI * 2) * (slice + 1) / slices;
               Vector3f p00 = spherePoint(radius, phi0, th0);
               Vector3f p01 = spherePoint(radius, phi1, th0);
               Vector3f p11 = spherePoint(radius, phi1, th1);
               Vector3f p10 = spherePoint(radius, phi0, th1);
               Vector3f n00 = new Vector3f(p00).normalize();
               Vector3f n01 = new Vector3f(p01).normalize();
               Vector3f n11 = new Vector3f(p11).normalize();
               Vector3f n10 = new Vector3f(p10).normalize();
               putVertex(entry, vertices, p00, 0.0625F, 0.0625F, blackCol, n00);
               putVertex(entry, vertices, p01, 0.0625F, 0.40625F, blackCol, n01);
               putVertex(entry, vertices, p11, 0.40625F, 0.40625F, blackCol, n11);
               putVertex(entry, vertices, p10, 0.40625F, 0.0625F, blackCol, n10);
            }
         }
      }
   }

   private void renderPhotonRings(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      float pulse = 1.0F + 0.03F * (float)Math.sin(progress * 20.0F);
      float spin = progress * 5.0F;
      int whiteCore = ARGB.color(toAlphaByte(alpha * 0.82F), 255, 255, 255);
      int paleLavender = ARGB.color(toAlphaByte(alpha * 0.65F), 236, 220, 255);
      int softViolet = ARGB.color(toAlphaByte(alpha * 0.42F), 198, 165, 255);
      this.emitDoubleSidedRing(entry, vertices, 0.0F, 0.5F * pulse, 0.64F * pulse, spin, 32, whiteCore, paleLavender, 0.53125F, 0.0625F, 0.9375F, 0.4375F);
      this.emitDoubleSidedRing(
         entry, vertices, 0.002F, 0.6F * pulse, 0.76F * pulse, -spin * 0.8F, 32, paleLavender, softViolet, 0.53125F, 0.0625F, 0.9375F, 0.4375F
      );
   }

   private void renderAccretionHaloBands(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      float s1 = progress * 4.2F;
      float s2 = progress * 2.9F;
      float s3 = progress * 1.9F;
      float s4 = progress * 1.1F;
      int band1In = ARGB.color(toAlphaByte(alpha * 0.68F), 218, 195, 255);
      int band1Out = ARGB.color(toAlphaByte(alpha * 0.52F), 158, 112, 255);
      int band2In = ARGB.color(toAlphaByte(alpha * 0.52F), 146, 98, 255);
      int band2Out = ARGB.color(toAlphaByte(alpha * 0.36F), 102, 52, 218);
      int band3In = ARGB.color(toAlphaByte(alpha * 0.36F), 92, 44, 192);
      int band3Out = ARGB.color(toAlphaByte(alpha * 0.2F), 54, 26, 118);
      int band4In = ARGB.color(toAlphaByte(alpha * 0.2F), 48, 22, 102);
      int band4Out = ARGB.color(0, 20, 10, 48);
      this.emitDoubleSidedRing(entry, vertices, 0.0F, 0.72F, 1.0F, s1, 32, band1In, band1Out, 0.53125F, 0.0625F, 0.9375F, 0.4375F);
      this.emitDoubleSidedRing(entry, vertices, 0.003F, 0.96F, 1.32F, s2, 32, band2In, band2Out, 0.03125F, 0.53125F, 0.96875F, 0.96875F);
      this.emitDoubleSidedRing(entry, vertices, -0.003F, 1.26F, 1.66F, s3, 32, band3In, band3Out, 0.03125F, 0.53125F, 0.96875F, 0.96875F);
      this.emitDoubleSidedRing(entry, vertices, 0.004F, 1.6F, 2.02F, s4, 32, band4In, band4Out, 0.03125F, 0.53125F, 0.96875F, 0.96875F);
   }

   private void renderLensingArcHalo(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      float spin = progress * 3.8F;
      int whiteRim = ARGB.color(toAlphaByte(alpha * 0.92F), 255, 248, 255);
      int lavenderRim = ARGB.color(toAlphaByte(alpha * 0.72F), 214, 186, 255);
      int indigoFade = ARGB.color(toAlphaByte(alpha * 0.1F), 98, 50, 210);
      this.emitDoubleSidedRing(entry, vertices, 0.0F, 0.5F, 0.68F, spin, 32, whiteRim, lavenderRim, 0.53125F, 0.0625F, 0.9375F, 0.4375F);
      this.emitDoubleSidedRing(entry, vertices, 0.0F, 0.67F, 1.12F, spin * 0.6F, 32, lavenderRim, indigoFade, 0.03125F, 0.53125F, 0.96875F, 0.96875F);
   }

   private void renderInwardParticles(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      int count = 160;

      for (int i = 0; i < count; i++) {
         float seed = (float)i / count;
         float cycle = (progress * 2.1F + seed * 4.3F) % 1.0F;
         float inv = 1.0F - Easing.EASE_IN_CUBIC.apply(cycle);
         float radius = 0.48F + inv * 1.75F;
         float px;
         float py;
         float pz;
         if (i % 2 == 0) {
            float yDir = 1.0F - 2.0F * ((i + 0.5F) / count);
            float xyProj = (float)Math.sqrt(Math.max(0.0F, 1.0F - yDir * yDir));
            float theta = i * 2.3999631F + (1.0F - inv) * 1.1F + progress * 1.4F;
            px = (float)Math.cos(theta) * xyProj * radius;
            py = yDir * radius;
            pz = (float)Math.sin(theta) * xyProj * radius;
         } else {
            float theta = i * 2.3999631F + progress * (2.6F + (1.0F - inv) * 2.2F);
            float jitterY = (float)Math.sin(seed * 37.0F + progress * 5.0F) * (0.06F + 0.16F * inv);
            float tiltAngle = 1.2915436F;
            float localX = (float)Math.cos(theta) * radius;
            float localZ = (float)Math.sin(theta) * radius;
            px = localX;
            py = localZ * (float)Math.sin(tiltAngle) + jitterY * (float)Math.cos(tiltAngle);
            pz = localZ * (float)Math.cos(tiltAngle) - jitterY * (float)Math.sin(tiltAngle);
         }

         float lifeFade = (float)Math.sin(cycle * Math.PI);
         float size = (0.022F + i % 4 * 0.011F) * (0.45F + 0.55F * inv);
         float pAlpha = alpha * Math.max(0.22F, lifeFade);

         int color = switch (i % 4) {
            case 0 -> ARGB.color(toAlphaByte(pAlpha), 255, 248, 255);
            case 1 -> ARGB.color(toAlphaByte(pAlpha), 224, 200, 255);
            case 2 -> ARGB.color(toAlphaByte(pAlpha), 158, 98, 255);
            default -> ARGB.color(toAlphaByte(pAlpha), 96, 42, 210);
         };
         this.emitParticleDiamond(entry, vertices, px, py, pz, size, color);
      }
   }

   private void renderSuctionParticleStreaks(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      int count = 48;
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f down = new Vector3f(0.0F, -1.0F, 0.0F);

      for (int i = 0; i < count; i++) {
         float seed = (float)i / count;
         float cycle = (progress * 2.55F + seed * 2.3F) % 1.0F;
         float inv = 1.0F - Easing.EASE_IN_QUAD.apply(cycle);
         float yDir = 1.0F - 2.0F * ((i + 0.5F) / count);
         float xyProj = (float)Math.sqrt(Math.max(0.0F, 1.0F - yDir * yDir));
         float phi = i * 2.3999631F + 0.9F;
         Vector3f dir = new Vector3f((float)Math.cos(phi) * xyProj, yDir, (float)Math.sin(phi) * xyProj).normalize();
         Vector3f ref = Math.abs(dir.y) < 0.85F ? up : new Vector3f(1.0F, 0.0F, 0.0F);
         Vector3f side = new Vector3f(dir).cross(ref).normalize().mul(0.012F);
         float rInner = 0.5F + inv * 1.65F;
         float rOuter = rInner + 0.18F * (0.4F + 0.6F * inv);
         float fade = (float)Math.sin(cycle * Math.PI) * 0.82F;
         if (!(fade <= 0.01F)) {
            Vector3f pIn = new Vector3f(dir).mul(rInner);
            Vector3f pOut = new Vector3f(dir).mul(rOuter);
            Vector3f a0 = new Vector3f(pIn).sub(side);
            Vector3f a1 = new Vector3f(pIn).add(side);
            Vector3f b1 = new Vector3f(pOut).add(side.x * 0.35F, side.y * 0.35F, side.z * 0.35F);
            Vector3f b0 = new Vector3f(pOut).sub(side.x * 0.35F, side.y * 0.35F, side.z * 0.35F);
            int col = i % 3 == 0 ? ARGB.color(toAlphaByte(alpha * fade), 236, 216, 255) : ARGB.color(toAlphaByte(alpha * fade), 138, 72, 245);
            this.emitQuad(entry, vertices, a0, a1, b1, b0, up, col);
            this.emitQuad(entry, vertices, b0, b1, a1, a0, down, col);
         }
      }
   }

   private void emitDoubleSidedRing(
      Pose entry,
      VertexConsumer vertices,
      float y,
      float innerR,
      float outerR,
      float angleOffset,
      int segments,
      int innerCol,
      int outerCol,
      float u0,
      float v0,
      float u1,
      float v1
   ) {
      Vector3f upNormal = new Vector3f(0.0F, -1.0F, 0.0F);
      Vector3f downNormal = new Vector3f(0.0F, 1.0F, 0.0F);

      for (int i = 0; i < segments; i++) {
         float a0 = angleOffset + (float) (Math.PI * 2) * i / segments;
         float a1 = angleOffset + (float) (Math.PI * 2) * (i + 1) / segments;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         Vector3f in0 = new Vector3f(c0 * innerR, y, s0 * innerR);
         Vector3f out0 = new Vector3f(c0 * outerR, y, s0 * outerR);
         Vector3f out1 = new Vector3f(c1 * outerR, y, s1 * outerR);
         Vector3f in1 = new Vector3f(c1 * innerR, y, s1 * innerR);
         putVertex(entry, vertices, in0, u0, v0, innerCol, upNormal);
         putVertex(entry, vertices, out0, u1, v0, outerCol, upNormal);
         putVertex(entry, vertices, out1, u1, v1, outerCol, upNormal);
         putVertex(entry, vertices, in1, u0, v1, innerCol, upNormal);
         putVertex(entry, vertices, in1, u0, v1, innerCol, downNormal);
         putVertex(entry, vertices, out1, u1, v1, outerCol, downNormal);
         putVertex(entry, vertices, out0, u1, v0, outerCol, downNormal);
         putVertex(entry, vertices, in0, u0, v0, innerCol, downNormal);
      }
   }

   private void emitParticleDiamond(Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, int col) {
      Vector3f top = new Vector3f(cx, cy - r, cz);
      Vector3f bot = new Vector3f(cx, cy + r, cz);
      Vector3f left = new Vector3f(cx - r, cy, cz);
      Vector3f right = new Vector3f(cx + r, cy, cz);
      Vector3f front = new Vector3f(cx, cy, cz - r);
      Vector3f back = new Vector3f(cx, cy, cz + r);
      this.emitQuad(entry, vertices, top, left, bot, right, new Vector3f(0.0F, 0.0F, 1.0F), col);
      this.emitQuad(entry, vertices, right, bot, left, top, new Vector3f(0.0F, 0.0F, -1.0F), col);
      this.emitQuad(entry, vertices, top, front, bot, back, new Vector3f(1.0F, 0.0F, 0.0F), col);
      this.emitQuad(entry, vertices, back, bot, front, top, new Vector3f(-1.0F, 0.0F, 0.0F), col);
   }

   private void emitQuad(Pose entry, VertexConsumer vertices, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, Vector3f n, int col) {
      putVertex(entry, vertices, p0, 0.53125F, 0.0625F, col, n);
      putVertex(entry, vertices, p1, 0.53125F, 0.4375F, col, n);
      putVertex(entry, vertices, p2, 0.9375F, 0.4375F, col, n);
      putVertex(entry, vertices, p3, 0.9375F, 0.0625F, col, n);
   }

   private static Vector3f spherePoint(float radius, float phi, float theta) {
      float sinPhi = (float)Math.sin(phi);
      return new Vector3f(radius * sinPhi * (float)Math.cos(theta), radius * (float)Math.cos(phi), radius * sinPhi * (float)Math.sin(theta));
   }

   private static void putVertex(Pose entry, VertexConsumer vertices, Vector3f pos, float u, float v, int argb, Vector3f normal) {
      vertices.addVertex(entry, pos.x, pos.y, pos.z)
         .setColor(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb), ARGB.alpha(argb))
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, normal.x, normal.y, normal.z);
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(value) ? value : 0.0F));
   }

   private static int toAlphaByte(float alpha) {
      return Math.max(0, Math.min(255, Math.round(clamp01(alpha) * 255.0F)));
   }
}
