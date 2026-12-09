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

public final class GunPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/pistol.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float FLASH_U0 = 0.53125F;
   private static final float FLASH_U1 = 0.96875F;
   private static final float FLASH_V0 = 0.03125F;
   private static final float FLASH_V1 = 0.46875F;
   private static final float IMPACT_U0 = 0.53125F;
   private static final float IMPACT_U1 = 0.96875F;
   private static final float IMPACT_V0 = 0.53125F;
   private static final float IMPACT_V1 = 0.96875F;
   private final ModelPart root = createModelData().bakeRoot();

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("slide", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -3.0F, -5.5F, 2.0F, 2.0F, 7.0F), PartPose.ZERO);
      root.addOrReplaceChild("frame", CubeListBuilder.create().texOffs(0, 10).addBox(-1.0F, -1.0F, -4.5F, 2.0F, 1.0F, 6.0F), PartPose.ZERO);
      root.addOrReplaceChild("barrel", CubeListBuilder.create().texOffs(20, 0).addBox(-0.5F, -2.5F, -7.2F, 1.0F, 1.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild(
         "grip",
         CubeListBuilder.create().texOffs(20, 4).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 4.0F, 2.0F),
         PartPose.offsetAndRotation(0.0F, -0.2F, 0.4F, 0.22F, 0.0F, 0.0F)
      );
      root.addOrReplaceChild("trigger_guard", CubeListBuilder.create().texOffs(20, 11).addBox(-0.5F, 0.0F, -2.5F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
      root.addOrReplaceChild("front_sight", CubeListBuilder.create().texOffs(28, 0).addBox(-0.5F, -3.6F, -5.0F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
      return LayerDefinition.create(data, 64, 64);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public RenderType getVfxRenderLayer() {
      return RenderTypes.entityTranslucentEmissive(TEXTURE);
   }

   public static float gunshotFlashStrength(float elapsedSeconds) {
      if (elapsedSeconds < 0.64F || elapsedSeconds > 1.12F) {
         return 0.0F;
      }

      if (elapsedSeconds <= 0.68F) {
         return Mth.clamp((elapsedSeconds - 0.64F) / 0.04F, 0.0F, 1.0F);
      }

      float decay = (elapsedSeconds - 0.68F) / 0.44F;
      return Mth.clamp(1.0F - Easing.EASE_OUT_CUBIC.apply(decay), 0.0F, 1.0F);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, int color) {
      this.root.render(matrices, vertices, light, overlay, color);
   }

   public void renderAttachedVfx(PoseStack matrices, VertexConsumer vertices, float elapsedSeconds, float alpha) {
      if (!(alpha <= 0.01F)) {
         Pose entry = matrices.last();
         if (elapsedSeconds >= 0.65F && elapsedSeconds <= 0.82F) {
            float t = (elapsedSeconds - 0.65F) / 0.17F;
            float env = (float)Math.sin(t * Math.PI);
            float size = 0.14F + 0.12F * env;
            int coreCol = ARGB.color(toByte(alpha * env), 255, 248, 178);
            int flameCol = ARGB.color(toByte(alpha * env * 0.82F), 255, 132, 34);
            emitStarburstPlanes(entry, vertices, 0.0F, -0.125F, -0.4875F, size, 0.53125F, 0.03125F, 0.96875F, 0.46875F, coreCol, flameCol);
         }

         if (elapsedSeconds >= 0.67F && elapsedSeconds <= 1.05F) {
            float ct = (elapsedSeconds - 0.67F) / 0.38F;
            float cx = 0.075F + ct * 0.42F;
            float cy = -0.2F - (float)Math.sin(ct * Math.PI) * 0.28F + ct * ct * 0.45F;
            float cz = -0.1F + ct * 0.18F;
            float fade = 1.0F - Mth.clamp((ct - 0.72F) / 0.28F, 0.0F, 1.0F);
            int brassCol = ARGB.color(toByte(alpha * fade), 255, 206, 86);
            emitTinyBoxSpark(entry, vertices, cx, cy, cz, 0.028F, 0.045F, brassCol, 0.53125F, 0.03125F, 0.96875F, 0.46875F);
         }
      }
   }

   public void renderImpactVfx(PoseStack matrices, VertexConsumer vertices, float elapsedSeconds, float alpha) {
      if (!(alpha <= 0.01F) && !(elapsedSeconds < 0.57F) && !(elapsedSeconds > 1.24F)) {
         Pose entry = matrices.last();
         float hitX = 0.0F;
         float hitY = 0.3375F;
         float hitZ = 0.1F;
         if (elapsedSeconds >= 0.57F && elapsedSeconds <= 0.695F) {
            float tt = Mth.clamp((elapsedSeconds - 0.57F) / 0.115F, 0.0F, 1.0F);
            float zHead = -1.75F + (hitZ - -1.75F) * tt;
            float zTail = zHead - 0.52F;
            float fade = elapsedSeconds > 0.67F ? Mth.clamp(1.0F - (elapsedSeconds - 0.67F) / 0.025F, 0.0F, 1.0F) : 1.0F;
            int tracerCol = ARGB.color(toByte(alpha * fade), 255, 212, 92);
            int tailCol = ARGB.color(toByte(alpha * fade * 0.45F), 255, 76, 36);
            emitTracerBeam(entry, vertices, hitX, hitY - 0.03F + tt * 0.03F, zTail, zHead, 0.036F, tracerCol, tailCol);
         }

         if (elapsedSeconds >= 0.65F) {
            float post = elapsedSeconds - 0.65F;
            if (post <= 0.24F) {
               float burstT = post / 0.24F;
               float burstEnv = (float)Math.sin(burstT * Math.PI);
               float radius = 0.22F + 0.34F * Easing.EASE_OUT_CUBIC.apply(burstT);
               int hotCore = ARGB.color(toByte(alpha * burstEnv), 255, 232, 165);
               int crimsonRim = ARGB.color(toByte(alpha * burstEnv * 0.9F), 255, 58, 38);
               emitStarburstPlanes(entry, vertices, hitX, hitY, hitZ - 0.06F, radius, 0.53125F, 0.53125F, 0.96875F, 0.96875F, hotCore, crimsonRim);
            }

            if (post <= 0.42F) {
               float waveT = post / 0.42F;
               float outerR = 0.12F + 0.85F * Easing.EASE_OUT_CUBIC.apply(waveT);
               float innerR = Math.max(0.04F, outerR - 0.14F * (1.0F - waveT * 0.55F));
               float waveAlpha = alpha * (1.0F - Easing.EASE_IN_QUAD.apply(waveT)) * 0.85F;
               int cIn = ARGB.color(toByte(waveAlpha), 255, 118, 52);
               int cOut = ARGB.color(toByte(waveAlpha * 0.22F), 210, 16, 36);
               emitVerticalRing(entry, vertices, hitX, hitY, hitZ - 0.08F, innerR, outerR, 20, cIn, cOut);
            }

            if (post <= 0.58F) {
               float st = post / 0.58F;
               float sparkFade = 1.0F - Easing.EASE_IN_CUBIC.apply(st);
               int sparkCount = 14;

               for (int i = 0; i < sparkCount; i++) {
                  float a = (float) (Math.PI * 2) * i / sparkCount + i % 3 * 0.19F;
                  float speed = 0.65F + i % 4 * 0.24F;
                  float vx = (float)Math.cos(a) * speed;
                  float vy = (float)Math.sin(a) * speed * 0.72F - 0.35F;
                  float vz = -0.35F - i % 3 * 0.22F;
                  float px = hitX + vx * post;
                  float py = hitY + vy * post + 2.4F * post * post;
                  float pz = hitZ + vz * post;
                  float sz = i % 3 == 0 ? 0.042F : 0.03F;
                  int sparkCol = i % 3 == 0 ? ARGB.color(toByte(alpha * sparkFade), 255, 208, 88) : ARGB.color(toByte(alpha * sparkFade), 245, 38, 42);
                  emitTinyBoxSpark(entry, vertices, px, py, pz, sz, sz, sparkCol, 0.53125F, 0.53125F, 0.96875F, 0.96875F);
               }
            }
         }
      }
   }

   private static void emitTracerBeam(
      Pose entry, VertexConsumer vertices, float cx, float cy, float zTail, float zHead, float halfWidth, int headCol, int tailCol
   ) {
      Vector3f h0 = new Vector3f(cx - halfWidth, cy, zHead);
      Vector3f h1 = new Vector3f(cx + halfWidth, cy, zHead);
      Vector3f t1 = new Vector3f(cx + halfWidth * 0.3F, cy, zTail);
      Vector3f t0 = new Vector3f(cx - halfWidth * 0.3F, cy, zTail);
      Vector3f nUp = new Vector3f(0.0F, -1.0F, 0.0F);
      Vector3f nDn = new Vector3f(0.0F, 1.0F, 0.0F);
      emitQuad(entry, vertices, t0, h0, h1, t1, nUp, 0.53125F, 0.03125F, 0.96875F, 0.46875F, tailCol, headCol, headCol, tailCol);
      emitQuad(entry, vertices, t1, h1, h0, t0, nDn, 0.53125F, 0.03125F, 0.96875F, 0.46875F, tailCol, headCol, headCol, tailCol);
      Vector3f v0 = new Vector3f(cx, cy - halfWidth, zHead);
      Vector3f v1 = new Vector3f(cx, cy + halfWidth, zHead);
      Vector3f b1 = new Vector3f(cx, cy + halfWidth * 0.3F, zTail);
      Vector3f b0 = new Vector3f(cx, cy - halfWidth * 0.3F, zTail);
      Vector3f nL = new Vector3f(-1.0F, 0.0F, 0.0F);
      Vector3f nR = new Vector3f(1.0F, 0.0F, 0.0F);
      emitQuad(entry, vertices, b0, v0, v1, b1, nL, 0.53125F, 0.03125F, 0.96875F, 0.46875F, tailCol, headCol, headCol, tailCol);
      emitQuad(entry, vertices, b1, v1, v0, b0, nR, 0.53125F, 0.03125F, 0.96875F, 0.46875F, tailCol, headCol, headCol, tailCol);
   }

   private static void emitStarburstPlanes(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, float u0, float v0, float u1, float v1, int centerCol, int edgeCol
   ) {
      Vector3f nz = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nzb = new Vector3f(0.0F, 0.0F, 1.0F);
      emitDiamondPlane(entry, vertices, cx, cy, cz, r, 0.0F, nz, nzb, u0, v0, u1, v1, centerCol, edgeCol);
      Vector3f nx = new Vector3f(1.0F, 0.0F, 0.0F);
      Vector3f nxb = new Vector3f(-1.0F, 0.0F, 0.0F);
      Vector3f top = new Vector3f(cx, cy - r, cz);
      Vector3f bot = new Vector3f(cx, cy + r, cz);
      Vector3f fwd = new Vector3f(cx, cy, cz - r);
      Vector3f bak = new Vector3f(cx, cy, cz + r);
      emitQuad(entry, vertices, top, fwd, bot, bak, nx, u0, v0, u1, v1, edgeCol, centerCol, edgeCol, centerCol);
      emitQuad(entry, vertices, bak, bot, fwd, top, nxb, u0, v0, u1, v1, centerCol, edgeCol, centerCol, edgeCol);
   }

   private static void emitDiamondPlane(
      Pose entry,
      VertexConsumer vertices,
      float cx,
      float cy,
      float cz,
      float r,
      float angleOffset,
      Vector3f nf,
      Vector3f nb,
      float u0,
      float v0,
      float u1,
      float v1,
      int centerCol,
      int edgeCol
   ) {
      Vector3f p0 = new Vector3f(cx, cy - r, cz);
      Vector3f p1 = new Vector3f(cx + r, cy, cz);
      Vector3f p2 = new Vector3f(cx, cy + r, cz);
      Vector3f p3 = new Vector3f(cx - r, cy, cz);
      emitQuad(entry, vertices, p0, p1, p2, p3, nf, u0, v0, u1, v1, centerCol, edgeCol, centerCol, edgeCol);
      emitQuad(entry, vertices, p3, p2, p1, p0, nb, u0, v0, u1, v1, edgeCol, centerCol, edgeCol, centerCol);
   }

   private static void emitVerticalRing(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float innerR, float outerR, int segments, int inCol, int outCol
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
         Vector3f i0 = new Vector3f(cx + c0 * innerR, cy + s0 * innerR, cz);
         Vector3f o0 = new Vector3f(cx + c0 * outerR, cy + s0 * outerR, cz);
         Vector3f o1 = new Vector3f(cx + c1 * outerR, cy + s1 * outerR, cz);
         Vector3f i1 = new Vector3f(cx + c1 * innerR, cy + s1 * innerR, cz);
         emitQuad(entry, vertices, i0, o0, o1, i1, nf, 0.53125F, 0.53125F, 0.96875F, 0.96875F, inCol, outCol, outCol, inCol);
         emitQuad(entry, vertices, i1, o1, o0, i0, nb, 0.53125F, 0.53125F, 0.96875F, 0.96875F, inCol, outCol, outCol, inCol);
      }
   }

   private static void emitTinyBoxSpark(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float hw, float hl, int col, float u0, float v0, float u1, float v1
   ) {
      Vector3f a = new Vector3f(cx - hw, cy - hw, cz);
      Vector3f b = new Vector3f(cx + hw, cy - hw, cz);
      Vector3f c = new Vector3f(cx + hw, cy + hw, cz + hl);
      Vector3f d = new Vector3f(cx - hw, cy + hw, cz + hl);
      Vector3f nf = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, 1.0F);
      emitQuad(entry, vertices, a, b, c, d, nf, u0, v0, u1, v1, col, col, col, col);
      emitQuad(entry, vertices, d, c, b, a, nb, u0, v0, u1, v1, col, col, col, col);
   }

   private static void emitQuad(
      Pose entry,
      VertexConsumer vertices,
      Vector3f p0,
      Vector3f p1,
      Vector3f p2,
      Vector3f p3,
      Vector3f n,
      float u0,
      float v0,
      float u1,
      float v1,
      int c0,
      int c1,
      int c2,
      int c3
   ) {
      putVertex(entry, vertices, p0, u0, v0, c0, n);
      putVertex(entry, vertices, p1, u1, v0, c1, n);
      putVertex(entry, vertices, p2, u1, v1, c2, n);
      putVertex(entry, vertices, p3, u0, v1, c3, n);
   }

   private static void putVertex(Pose entry, VertexConsumer vertices, Vector3f pos, float u, float v, int argb, Vector3f n) {
      vertices.addVertex(entry, pos.x, pos.y, pos.z)
         .setColor(ARGB.red(argb), ARGB.green(argb), ARGB.blue(argb), ARGB.alpha(argb))
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(15728880)
         .setNormal(entry, n.x, n.y, n.z);
   }

   private static int toByte(float v) {
      return Math.max(0, Math.min(255, Math.round(Mth.clamp(v, 0.0F, 1.0F) * 255.0F)));
   }
}
