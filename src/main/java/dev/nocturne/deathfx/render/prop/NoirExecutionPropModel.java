package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import dev.nocturne.deathfx.animation.engine.Easing;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class NoirExecutionPropModel {
   public static final Identifier MAFIOSO_TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/mafioso_skin.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float FLASH_U0 = 0.53125F;
   private static final float FLASH_U1 = 0.96875F;
   private static final float FLASH_V0 = 0.03125F;
   private static final float FLASH_V1 = 0.46875F;
   private static final float IMPACT_U0 = 0.53125F;
   private static final float IMPACT_U1 = 0.96875F;
   private static final float IMPACT_V0 = 0.53125F;
   private static final float IMPACT_V1 = 0.96875F;
   private final PlayerModel mafiosoModel;

   public NoirExecutionPropModel() {
      ModelPart root = LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, false), 64, 64).bakeRoot();
      this.mafiosoModel = new PlayerModel(root, false);
      enableAllOverlays(this.mafiosoModel);
   }

   public RenderType getMafiosoRenderLayer() {
      return RenderTypes.entityTranslucent(MAFIOSO_TEXTURE);
   }

   public static float executionShotFlashStrength(float elapsedSeconds) {
      if (elapsedSeconds < 1.2F || elapsedSeconds > 1.62F) {
         return 0.0F;
      }

      if (elapsedSeconds <= 1.24F) {
         return Mth.clamp((elapsedSeconds - 1.2F) / 0.04F, 0.0F, 1.0F);
      }

      float decay = (elapsedSeconds - 1.24F) / 0.38F;
      return Mth.clamp(1.0F - Easing.EASE_OUT_CUBIC.apply(decay), 0.0F, 1.0F);
   }

   public void renderMafioso(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         float zPos = this.poseMafioso(t);
         int tint = ARGB.color(toByte(effectiveAlpha), 255, 255, 255);
         matrices.pushPose();
         matrices.translate(0.35F, 0.0F, zPos / 16.0F);
         this.mafiosoModel.renderToBuffer(matrices, vertices, light, overlay, tint);
         matrices.popPose();
      }
   }

   public void renderPistol(PoseStack matrices, VertexConsumer vertices, GunPropModel gunModel, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float gunReveal = clamp01((t - 0.05F) / 0.09F);
      float effectiveAlpha = clamp01(alpha * gunReveal);
      if (!(effectiveAlpha <= 0.002F)) {
         float zPos = this.poseMafioso(t);
         int tint = ARGB.color(toByte(effectiveAlpha), 255, 255, 255);
         matrices.pushPose();
         matrices.translate(0.35F, 0.0F, zPos / 16.0F);
         this.mafiosoModel.rightArm.translateAndRotate(matrices);
         matrices.translate(-0.05F, 0.59375F, -0.075F);
         matrices.mulPose(Axis.XP.rotationDegrees(90.0F));
         gunModel.render(matrices, vertices, light, overlay, tint);
         matrices.popPose();
      }
   }

   public void renderExecutionVfx(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.01F) && !(t < 0.375F) && !(t > 0.72F)) {
         float zPos = this.poseMafioso(t);
         matrices.pushPose();
         matrices.translate(0.35F, 0.0F, zPos / 16.0F);
         this.mafiosoModel.rightArm.translateAndRotate(matrices);
         matrices.translate(-0.05F, 0.59375F, -0.075F);
         matrices.mulPose(Axis.XP.rotationDegrees(90.0F));
         Pose barrelEntry = matrices.last();
         if (t >= 0.38F && t <= 0.45F) {
            float ft = (t - 0.38F) / 0.07F;
            float env = (float)Math.sin(ft * Math.PI);
            float r = 0.14F + 0.12F * env;
            int coreCol = ARGB.color(toByte(effectiveAlpha * env), 255, 248, 178);
            int rimCol = ARGB.color(toByte(effectiveAlpha * env * 0.85F), 255, 128, 32);
            emitStarburst(barrelEntry, vertices, 0.0F, -0.125F, -0.4875F, r, 0.53125F, 0.03125F, 0.96875F, 0.46875F, coreCol, rimCol);
         }

         if (t >= 0.385F && t <= 0.52F) {
            float ct = (t - 0.385F) / 0.135F;
            float cx = 0.075F + ct * 0.36F;
            float cy = -0.2F - (float)Math.sin(ct * Math.PI) * 0.24F + ct * ct * 0.42F;
            float cz = -0.1F + ct * 0.16F;
            float fade = 1.0F - Mth.clamp((ct - 0.7F) / 0.3F, 0.0F, 1.0F);
            int brass = ARGB.color(toByte(effectiveAlpha * fade), 255, 206, 86);
            emitTinyBox(barrelEntry, vertices, cx, cy, cz, 0.024F, 0.04F, brass, 0.53125F, 0.03125F, 0.96875F, 0.46875F);
         }

         if (t >= 0.4F && t <= 0.72F) {
            float st = (t - 0.4F) / 0.32F;

            for (int i = 0; i < 6; i++) {
               float seed = i / 6.0F;
               float cycle = (st + seed * 0.55F) % 1.0F;
               float fade = (float)Math.sin(cycle * Math.PI) * (1.0F - st * 0.55F);
               float sx = (float)Math.sin(cycle * 5.0F + i) * 0.03F;
               float sy = -0.1375F + cycle * 0.18F;
               float sz = -0.4875F - cycle * 0.08F;
               int smokeCol = ARGB.color(toByte(effectiveAlpha * fade * 0.48F), 205, 208, 216);
               emitTinyBox(barrelEntry, vertices, sx, sy, sz, 0.032F + cycle * 0.025F, 0.032F, smokeCol, 0.53125F, 0.03125F, 0.96875F, 0.46875F);
            }
         }

         matrices.popPose();
         if (t >= 0.38F && t <= 0.56F) {
            float post = (t - 0.38F) / 0.18F;
            Pose worldEntry = matrices.last();
            float hitX = 0.0F;
            float hitY = 0.325F;
            float hitZ = 0.125F;
            if (post <= 0.45F) {
               float bt = post / 0.45F;
               float env = (float)Math.sin(bt * Math.PI);
               float radius = 0.18F + 0.28F * Easing.EASE_OUT_CUBIC.apply(bt);
               int hotCore = ARGB.color(toByte(effectiveAlpha * env), 255, 228, 155);
               int crimsonRim = ARGB.color(toByte(effectiveAlpha * env * 0.9F), 255, 42, 34);
               emitStarburst(worldEntry, vertices, hitX, hitY, hitZ, radius, 0.53125F, 0.53125F, 0.96875F, 0.96875F, hotCore, crimsonRim);
            }

            if (post <= 0.65F) {
               float wt = post / 0.65F;
               float outerR = 0.1F + 0.62F * Easing.EASE_OUT_CUBIC.apply(wt);
               float innerR = Math.max(0.03F, outerR - 0.11F * (1.0F - wt * 0.5F));
               float waveAlpha = effectiveAlpha * (1.0F - Easing.EASE_IN_QUAD.apply(wt)) * 0.85F;
               int cIn = ARGB.color(toByte(waveAlpha), 255, 96, 48);
               int cOut = ARGB.color(toByte(waveAlpha * 0.22F), 205, 18, 34);
               emitVerticalRing(worldEntry, vertices, hitX, hitY, hitZ, innerR, outerR, 16, cIn, cOut);
            }

            float sparkFade = 1.0F - Easing.EASE_IN_CUBIC.apply(post);

            for (int i = 0; i < 12; i++) {
               float a = (float) (Math.PI * 2) * i / 12.0F + i % 3 * 0.21F;
               float speed = 0.55F + i % 4 * 0.2F;
               float realPost = post * 0.57600003F;
               float px = hitX + (float)Math.cos(a) * speed * realPost;
               float py = hitY + ((float)Math.sin(a) * speed * 0.65F - 0.3F) * realPost + 2.2F * realPost * realPost;
               float pz = hitZ - (0.35F + i % 3 * 0.22F) * realPost;
               float sz = i % 3 == 0 ? 0.036F : 0.026F;
               int sparkCol = i % 3 == 0
                  ? ARGB.color(toByte(effectiveAlpha * sparkFade), 255, 205, 84)
                  : ARGB.color(toByte(effectiveAlpha * sparkFade), 240, 32, 38);
               emitTinyBox(worldEntry, vertices, px, py, pz, sz, sz, sparkCol, 0.53125F, 0.53125F, 0.96875F, 0.96875F);
            }
         }
      }
   }

   private float poseMafioso(float t) {
      this.mafiosoModel.resetPose();
      enableAllOverlays(this.mafiosoModel);
      float zPos = 22.0F;
      float torsoPitch = 2.0F;
      float headPitch = 10.0F;
      float rightArmPitch = 18.0F;
      float rightArmYaw = -16.0F;
      float leftArmPitch = 12.0F;
      float leftLegPitch = -6.0F;
      float rightLegPitch = 6.0F;
      if (t < 0.16F) {
         float p = Easing.EASE_OUT_CUBIC.apply(t / 0.16F);
         zPos = 28.0F - p * 6.0F;
         float stride = (float)Math.sin(p * Math.PI * 1.5) * 20.0F;
         leftLegPitch = -stride;
         rightLegPitch = stride;
         rightArmPitch = 24.0F - p * 36.0F;
         rightArmYaw = -18.0F + p * 6.0F;
         leftArmPitch = stride * 0.4F;
      } else if (t < 0.38F) {
         float p = Easing.EASE_IN_OUT_CUBIC.apply(Math.min(1.0F, (t - 0.16F) / 0.14F));
         zPos = 22.0F;
         torsoPitch = 2.0F + p * 3.0F;
         headPitch = 10.0F + p * 6.0F;
         rightArmPitch = -12.0F - p * 56.0F;
         rightArmYaw = -12.0F + p * 8.0F;
         leftArmPitch = 10.0F;
         leftLegPitch = -8.0F;
         rightLegPitch = 8.0F;
      } else if (t < 0.46F) {
         float st = (t - 0.38F) / 0.08F;
         float recoil = (float)Math.sin(st * Math.PI);
         zPos = 22.0F + recoil * 0.8F;
         torsoPitch = 5.0F - recoil * 7.0F;
         headPitch = 16.0F - recoil * 8.0F;
         rightArmPitch = -68.0F - recoil * 22.0F;
         rightArmYaw = -4.0F;
         leftArmPitch = 10.0F - recoil * 6.0F;
         leftLegPitch = -8.0F;
         rightLegPitch = 8.0F;
      } else if (t < 0.72F) {
         float p = Easing.EASE_OUT_CUBIC.apply((t - 0.46F) / 0.26F);
         zPos = 22.0F;
         torsoPitch = 5.0F - p * 3.0F;
         headPitch = 16.0F + p * 8.0F;
         rightArmPitch = -68.0F + p * 60.0F;
         rightArmYaw = -4.0F - p * 8.0F;
         leftArmPitch = 10.0F;
         leftLegPitch = -8.0F;
         rightLegPitch = 8.0F;
      } else {
         float p = Easing.EASE_IN_OUT_SINE.apply((t - 0.72F) / 0.28F);
         zPos = 22.0F + p * 4.5F;
         headPitch = 24.0F - p * 12.0F;
         rightArmPitch = -8.0F + p * 22.0F;
         leftLegPitch = -8.0F + p * 18.0F;
         rightLegPitch = 8.0F - p * 16.0F;
      }

      this.mafiosoModel.body.setPos(0.0F, 0.0F, 0.0F);
      this.mafiosoModel.body.setRotation(torsoPitch * (float) (Math.PI / 180.0), 0.0F, 0.0F);
      this.mafiosoModel.head.setPos(0.0F, 0.0F, 0.0F);
      this.mafiosoModel.head.setRotation(headPitch * (float) (Math.PI / 180.0), 0.0F, 0.0F);
      this.mafiosoModel.rightArm.setPos(-5.0F, 2.0F, 0.0F);
      this.mafiosoModel.rightArm.setRotation(rightArmPitch * (float) (Math.PI / 180.0), rightArmYaw * (float) (Math.PI / 180.0), 0.034906585F);
      this.mafiosoModel.leftArm.setPos(5.0F, 2.0F, 0.0F);
      this.mafiosoModel.leftArm.setRotation(leftArmPitch * (float) (Math.PI / 180.0), 0.0F, -0.10471976F);
      this.mafiosoModel.leftLeg.setPos(1.9F, 12.0F, 0.0F);
      this.mafiosoModel.leftLeg.setRotation(leftLegPitch * (float) (Math.PI / 180.0), 0.0F, -0.05235988F);
      this.mafiosoModel.rightLeg.setPos(-1.9F, 12.0F, 0.0F);
      this.mafiosoModel.rightLeg.setRotation(rightLegPitch * (float) (Math.PI / 180.0), 0.0F, 0.05235988F);
      return zPos;
   }

   private static void enableAllOverlays(PlayerModel model) {
      model.setAllVisible(true);
      model.hat.visible = true;
      model.jacket.visible = true;
      model.leftSleeve.visible = true;
      model.rightSleeve.visible = true;
      model.leftPants.visible = true;
      model.rightPants.visible = true;
   }

   private static void emitStarburst(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, float u0, float v0, float u1, float v1, int centerCol, int edgeCol
   ) {
      Vector3f nf = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, 1.0F);
      Vector3f p0 = new Vector3f(cx, cy - r, cz);
      Vector3f p1 = new Vector3f(cx + r, cy, cz);
      Vector3f p2 = new Vector3f(cx, cy + r, cz);
      Vector3f p3 = new Vector3f(cx - r, cy, cz);
      emitQuad(entry, vertices, p0, p1, p2, p3, nf, u0, v0, u1, v1, centerCol, edgeCol, centerCol, edgeCol);
      emitQuad(entry, vertices, p3, p2, p1, p0, nb, u0, v0, u1, v1, edgeCol, centerCol, edgeCol, centerCol);
      Vector3f nx = new Vector3f(1.0F, 0.0F, 0.0F);
      Vector3f nxb = new Vector3f(-1.0F, 0.0F, 0.0F);
      Vector3f q1 = new Vector3f(cx, cy, cz - r);
      Vector3f q3 = new Vector3f(cx, cy, cz + r);
      emitQuad(entry, vertices, p0, q1, p2, q3, nx, u0, v0, u1, v1, edgeCol, centerCol, edgeCol, centerCol);
      emitQuad(entry, vertices, q3, p2, q1, p0, nxb, u0, v0, u1, v1, centerCol, edgeCol, centerCol, edgeCol);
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

   private static void emitTinyBox(
      Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float hw, float hl, int col, float u0, float v0, float u1, float v1
   ) {
      Vector3f a = new Vector3f(cx - hw, cy - hw, cz);
      Vector3f b = new Vector3f(cx + hw, cy - hw, cz);
      Vector3f c = new Vector3f(cx + hw, cy + hw, cz + hl);
      Vector3f d = new Vector3f(cx - hw, cy + hw, cz + hl);
      emitQuad(entry, vertices, a, b, c, d, new Vector3f(0.0F, 0.0F, -1.0F), u0, v0, u1, v1, col, col, col, col);
      emitQuad(entry, vertices, d, c, b, a, new Vector3f(0.0F, 0.0F, 1.0F), u0, v0, u1, v1, col, col, col, col);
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

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(v) ? v : 0.0F));
   }

   private static int toByte(float v) {
      return Math.max(0, Math.min(255, Math.round(Mth.clamp(v, 0.0F, 1.0F) * 255.0F)));
   }
}
