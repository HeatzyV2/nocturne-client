package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import dev.nocturne.deathfx.animation.engine.Easing;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class CigarPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/cigar.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float SMOKE_U0 = 0.53125F;
   private static final float SMOKE_U1 = 0.96875F;
   private static final float SMOKE_V0 = 0.03125F;
   private static final float SMOKE_V1 = 0.46875F;
   private static final float EMBER_U0 = 0.53125F;
   private static final float EMBER_U1 = 0.96875F;
   private static final float EMBER_V0 = 0.53125F;
   private static final float EMBER_V1 = 0.96875F;
   private final ModelPart root = createModelData().bakeRoot();

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("tobacco_body", CubeListBuilder.create().texOffs(0, 0).addBox(-0.45F, -0.45F, -2.6F, 0.9F, 0.9F, 3.8F), PartPose.ZERO);
      root.addOrReplaceChild("cigar_band", CubeListBuilder.create().texOffs(16, 0).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 0.9F), PartPose.ZERO);
      root.addOrReplaceChild("ash_tip", CubeListBuilder.create().texOffs(0, 16).addBox(-0.42F, -0.42F, -3.4F, 0.84F, 0.84F, 0.8F), PartPose.ZERO);
      root.addOrReplaceChild("ember_tip", CubeListBuilder.create().texOffs(16, 16).addBox(-0.4F, -0.4F, -3.75F, 0.8F, 0.8F, 0.35F), PartPose.ZERO);
      return LayerDefinition.create(data, 64, 64);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public RenderType getVfxRenderLayer() {
      return RenderTypes.entityTranslucentEmissive(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
      this.root.render(matrices, vertices, light, overlay, color);
   }

   public void renderTipVfx(PoseStack matrices, VertexConsumer vertices, float elapsedSeconds, float alpha, boolean dropped) {
      if (!(alpha <= 0.01F)) {
         Pose entry = matrices.last();
         float puffGlow = 0.0F;
         if (elapsedSeconds >= 0.6F && elapsedSeconds <= 1.12F) {
            float pt = (elapsedSeconds - 0.6F) / 0.52F;
            puffGlow = (float)Math.sin(pt * Math.PI);
         }

         float idlePulse = 0.7F + 0.3F * (float)Math.sin(elapsedSeconds * 9.0F);
         float flareStrength = Mth.clamp((dropped ? 0.55F : 0.78F) * idlePulse + puffGlow * 0.6F, 0.0F, 1.0F);
         float tipZ = -0.23625F;
         float flareRadius = 0.048F + puffGlow * 0.045F;
         int hotCore = ARGB.color(toByte(alpha * flareStrength), 255, 195, 95);
         int emberEdge = ARGB.color(toByte(alpha * flareStrength * 0.72F), 255, 68, 18);
         emitEmberCross(entry, vertices, 0.0F, 0.0F, tipZ, flareRadius, hotCore, emberEdge);
         int wispCount = 8;

         for (int i = 0; i < wispCount; i++) {
            float seed = (float)i / wispCount;
            float cycle = (elapsedSeconds * 1.15F + seed) % 1.0F;
            float fade = (float)Math.sin(cycle * Math.PI);
            float driftUp = cycle * (dropped ? 0.42F : 0.28F);
            float wobble = (float)Math.sin(cycle * (float) (Math.PI * 2) + seed * 5.0F) * 0.045F;
            float wx = wobble;
            float wy = dropped ? -driftUp : -driftUp * 0.65F;
            float wz = tipZ - cycle * (dropped ? 0.05F : 0.14F);
            float size = 0.032F + cycle * 0.055F;
            int smokeCol = ARGB.color(toByte(alpha * fade * 0.52F), 215, 218, 226);
            emitBillboardDiamond(entry, vertices, wx, wy, wz, size, 0.53125F, 0.03125F, 0.96875F, 0.46875F, smokeCol);
         }
      }
   }

   public void renderExhaleSmokeVfx(PoseStack matrices, VertexConsumer vertices, float elapsedSeconds, float alpha) {
      if (!(alpha <= 0.01F) && !(elapsedSeconds < 1.04F) && !(elapsedSeconds > 2.4F)) {
         Pose entry = matrices.last();
         float exhaleT = Mth.clamp((elapsedSeconds - 1.04F) / 1.36F, 0.0F, 1.0F);
         float masterFade = (float)Math.sin(exhaleT * Math.PI);
         float mouthX = 0.0F;
         float mouthY = -0.1F;
         float mouthZ = -0.2875F;
         int puffCount = 12;

         for (int i = 0; i < puffCount; i++) {
            float seed = (float)i / puffCount;
            float localT = Mth.clamp((exhaleT - seed * 0.25F) / 0.75F, 0.0F, 1.0F);
            if (!(localT <= 0.005F)) {
               float ease = Easing.EASE_OUT_CUBIC.apply(localT);
               float spreadAngle = (seed - 0.5F) * 1.45F;
               float px = mouthX + (float)Math.sin(spreadAngle * 2.2F) * 0.34F * ease;
               float py = mouthY - (0.38F + seed * 0.24F) * ease;
               float pz = mouthZ - (0.65F + i % 3 * 0.14F) * ease;
               float radius = 0.055F + 0.135F * ease;
               float puffAlpha = alpha * masterFade * (1.0F - localT * 0.55F) * 0.62F;
               int col = ARGB.color(toByte(puffAlpha), 220, 224, 232);
               emitBillboardDiamond(entry, vertices, px, py, pz, radius, 0.53125F, 0.03125F, 0.96875F, 0.46875F, col);
            }
         }

         for (int ringIdx = 0; ringIdx < 2; ringIdx++) {
            float delay = ringIdx * 0.16F;
            float rt = Mth.clamp((exhaleT - delay) / 0.8F, 0.0F, 1.0F);
            if (!(rt <= 0.02F) && !(rt >= 0.99F)) {
               float ease = Easing.EASE_OUT_QUAD.apply(rt);
               float ringAlpha = alpha * (float)Math.sin(rt * Math.PI) * 0.48F;
               float rx = mouthX + (ringIdx == 0 ? 0.04F : -0.05F) * ease;
               float ry = mouthY - 0.48F * ease;
               float rz = mouthZ - (0.52F + ringIdx * 0.18F) * ease;
               float outerR = 0.06F + 0.2F * ease;
               float innerR = Math.max(0.02F, outerR - 0.045F);
               int ringCol = ARGB.color(toByte(ringAlpha), 228, 232, 238);
               int fadeCol = ARGB.color(0, 228, 232, 238);
               emitSmokeRing(entry, vertices, rx, ry, rz, innerR, outerR, 12, ringCol, fadeCol);
            }
         }
      }
   }

   private static void emitEmberCross(Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, int centerCol, int edgeCol) {
      Vector3f nf = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, 1.0F);
      emitQuad(
         entry,
         vertices,
         new Vector3f(cx - r, cy - r, cz),
         new Vector3f(cx + r, cy - r, cz),
         new Vector3f(cx + r, cy + r, cz),
         new Vector3f(cx - r, cy + r, cz),
         nf,
         0.53125F,
         0.53125F,
         0.96875F,
         0.96875F,
         centerCol,
         edgeCol,
         centerCol,
         edgeCol
      );
      emitQuad(
         entry,
         vertices,
         new Vector3f(cx - r, cy + r, cz),
         new Vector3f(cx + r, cy + r, cz),
         new Vector3f(cx + r, cy - r, cz),
         new Vector3f(cx - r, cy - r, cz),
         nb,
         0.53125F,
         0.53125F,
         0.96875F,
         0.96875F,
         centerCol,
         edgeCol,
         centerCol,
         edgeCol
      );
   }

   private static void emitBillboardDiamond(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, float u0, float v0, float u1, float v1, int col
   ) {
      Vector3f nf = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, 1.0F);
      Vector3f p0 = new Vector3f(cx - r, cy - r, cz);
      Vector3f p1 = new Vector3f(cx + r, cy - r, cz);
      Vector3f p2 = new Vector3f(cx + r, cy + r, cz);
      Vector3f p3 = new Vector3f(cx - r, cy + r, cz);
      emitQuad(entry, vertices, p0, p1, p2, p3, nf, u0, v0, u1, v1, col, col, col, col);
      emitQuad(entry, vertices, p3, p2, p1, p0, nb, u0, v0, u1, v1, col, col, col, col);
      Vector3f nUp = new Vector3f(0.0F, -1.0F, 0.0F);
      Vector3f nDn = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f q0 = new Vector3f(cx - r, cy, cz - r);
      Vector3f q1 = new Vector3f(cx + r, cy, cz - r);
      Vector3f q2 = new Vector3f(cx + r, cy, cz + r);
      Vector3f q3 = new Vector3f(cx - r, cy, cz + r);
      emitQuad(entry, vertices, q0, q1, q2, q3, nUp, u0, v0, u1, v1, col, col, col, col);
      emitQuad(entry, vertices, q3, q2, q1, q0, nDn, u0, v0, u1, v1, col, col, col, col);
   }

   private static void emitSmokeRing(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float innerR, float outerR, int segments, int innerCol, int outerCol
   ) {
      Vector3f nf = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, 1.0F);

      for (int i = 0; i < segments; i++) {
         float a0 = (float) (Math.PI * 2) * i / segments;
         float a1 = (float) (Math.PI * 2) * (i + 1) / segments;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         Vector3f i0 = new Vector3f(cx + c0 * innerR, cy + s0 * innerR * 0.72F, cz);
         Vector3f o0 = new Vector3f(cx + c0 * outerR, cy + s0 * outerR * 0.72F, cz);
         Vector3f o1 = new Vector3f(cx + c1 * outerR, cy + s1 * outerR * 0.72F, cz);
         Vector3f i1 = new Vector3f(cx + c1 * innerR, cy + s1 * innerR * 0.72F, cz);
         emitQuad(entry, vertices, i0, o0, o1, i1, nf, 0.53125F, 0.03125F, 0.96875F, 0.46875F, innerCol, outerCol, outerCol, innerCol);
         emitQuad(entry, vertices, i1, o1, o0, i0, nb, 0.53125F, 0.03125F, 0.96875F, 0.46875F, innerCol, outerCol, outerCol, innerCol);
      }
   }

   private static void emitQuad(
      Pose entry,
      VertexConsumer vertices,
      Vector3f p0,
      Vector3f p1,
      Vector3f p2,
      Vector3f p3,
      Vector3f normal,
      float u0,
      float v0,
      float u1,
      float v1,
      int c0,
      int c1,
      int c2,
      int c3
   ) {
      putVertex(entry, vertices, p0, u0, v0, c0, normal);
      putVertex(entry, vertices, p1, u1, v0, c1, normal);
      putVertex(entry, vertices, p2, u1, v1, c2, normal);
      putVertex(entry, vertices, p3, u0, v1, c3, normal);
   }

   private static void putVertex(Pose entry, VertexConsumer vertices, Vector3f pos, float u, float v, int argb, Vector3f normal) {
      vertices.addVertex(entry, pos.x, pos.y, pos.z)
         .setColor(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb), ARGB.alpha(argb))
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, normal.x, normal.y, normal.z);
   }

   private static int toByte(float v) {
      return Math.max(0, Math.min(255, Math.round(Mth.clamp(v, 0.0F, 1.0F) * 255.0F)));
   }
}
