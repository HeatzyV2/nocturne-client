package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class ThunderstormPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/thunderstorm.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float CORE_U0 = 0.1875F;
   private static final float CORE_U1 = 0.8125F;
   private static final float CORE_V0 = 0.625F;
   private static final float CORE_V1 = 0.71875F;

   public RenderType getWorldRenderLayer() {
      return RenderTypes.lightning();
   }

   public RenderType getPreviewRenderLayer() {
      return RenderTypes.entityTranslucentEmissive(TEXTURE);
   }

   public static float lightningFlashStrength(float progress) {
      if (progress < 0.145F || progress > 0.44F) {
         return 0.0F;
      } else if (progress < 0.175F) {
         return (progress - 0.145F) / 0.03F;
      } else if (progress > 0.34F) {
         return Math.max(0.0F, 1.0F - (progress - 0.34F) / 0.1F);
      } else {
         return progress > 0.24F && progress < 0.265F ? 0.55F : 1.0F;
      }
   }

   public void renderWorld(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      this.renderBoltInternal(matrices, vertices, progress, alpha, 0.88F, 15728880, true);
   }

   public void renderPreview(PoseStack matrices, VertexConsumer vertices, float progress, float alpha, int light) {
      this.renderBoltInternal(matrices, vertices, progress, alpha, 0.145F, 15728880, false);
   }

   private void renderBoltInternal(PoseStack matrices, VertexConsumer vertices, float progress, float alpha, float boltScale, int light, boolean vanillaWorld) {
      float t = Mth.clamp(progress, 0.0F, 1.0F);
      float a = Mth.clamp(alpha, 0.0F, 1.0F);
      if (!(a <= 0.004F)) {
         if (!(t < 0.145F) && !(t > 0.43F)) {
            float envelope;
            if (t < 0.175F) {
               envelope = (t - 0.145F) / 0.03F;
            } else if (t > 0.34F) {
               envelope = 1.0F - (t - 0.34F) / 0.09F;
            } else {
               envelope = 1.0F;
            }

            envelope = Mth.clamp(envelope, 0.0F, 1.0F) * a;
            if (!(envelope <= 0.01F)) {
               float localPhase = (t - 0.145F) / 0.285F;
               long seed = 83921L + (long)(localPhase * 16.0F) * 7919L;
               float flicker = t > 0.24F && t < 0.265F ? 0.55F : 1.0F;
               float finalAlpha = Mth.clamp(envelope * flicker, 0.0F, 1.0F);
               matrices.pushPose();
               matrices.translate(0.0F, 1.5F, 0.0F);
               matrices.scale(-boltScale, -boltScale, boltScale);
               Pose entry = matrices.last();
               renderVanillaLightningGeometry(entry, vertices, seed, finalAlpha, light, vanillaWorld);
               renderGroundImpactFlash(entry, vertices, finalAlpha, light, vanillaWorld);
               matrices.popPose();
            }
         }
      }
   }

   private static void renderVanillaLightningGeometry(Pose entry, VertexConsumer vertices, long baseSeed, float alphaFactor, int light, boolean vanillaWorld) {
      float[] branchOffsetX = new float[8];
      float[] branchOffsetZ = new float[8];
      float runningX = 0.0F;
      float runningZ = 0.0F;
      RandomSource seedGen = RandomSource.create(baseSeed);

      for (int j = 7; j >= 0; j--) {
         branchOffsetX[j] = runningX;
         branchOffsetZ[j] = runningZ;
         runningX += seedGen.nextInt(11) - 5;
         runningZ += seedGen.nextInt(11) - 5;
      }

      Matrix4f posMat = entry.pose();

      for (int layer = 0; layer < 4; layer++) {
         RandomSource random = RandomSource.create(baseSeed);

         for (int branch = 0; branch < 3; branch++) {
            int startSegment = 7;
            int endSegment = 0;
            if (branch > 0) {
               startSegment = 7 - branch;
               endSegment = startSegment - 2;
            }

            float segX = branchOffsetX[startSegment] - runningX;
            float segZ = branchOffsetZ[startSegment] - runningZ;

            for (int j = startSegment; j >= endSegment; j--) {
               float prevX = segX;
               float prevZ = segZ;
               if (branch == 0) {
                  segX += random.nextInt(11) - 5;
                  segZ += random.nextInt(11) - 5;
               } else {
                  segX += random.nextInt(31) - 15;
                  segZ += random.nextInt(31) - 15;
               }

               float halfWidthBottom = 0.1F + layer * 0.2F;
               if (branch == 0) {
                  halfWidthBottom *= j * 0.1F + 1.0F;
               }

               float halfWidthTop = 0.1F + layer * 0.2F;
               if (branch == 0) {
                  halfWidthTop *= (j - 1) * 0.1F + 1.0F;
               }

               float r = vanillaWorld ? 0.45F : (layer == 0 ? 1.0F : 0.62F);
               float g = vanillaWorld ? 0.45F : (layer == 0 ? 1.0F : 0.72F);
               float b = vanillaWorld ? 0.5F : 1.0F;
               float a = vanillaWorld ? 0.3F * alphaFactor : (layer == 0 ? 0.95F : 0.24F) * alphaFactor;
               drawBranchFace(
                  posMat,
                  entry,
                  vertices,
                  segX,
                  segZ,
                  j,
                  prevX,
                  prevZ,
                  r,
                  g,
                  b,
                  a,
                  halfWidthTop,
                  halfWidthBottom,
                  false,
                  false,
                  true,
                  false,
                  light,
                  vanillaWorld
               );
               drawBranchFace(
                  posMat, entry, vertices, segX, segZ, j, prevX, prevZ, r, g, b, a, halfWidthTop, halfWidthBottom, true, false, true, true, light, vanillaWorld
               );
               drawBranchFace(
                  posMat, entry, vertices, segX, segZ, j, prevX, prevZ, r, g, b, a, halfWidthTop, halfWidthBottom, true, true, false, true, light, vanillaWorld
               );
               drawBranchFace(
                  posMat,
                  entry,
                  vertices,
                  segX,
                  segZ,
                  j,
                  prevX,
                  prevZ,
                  r,
                  g,
                  b,
                  a,
                  halfWidthTop,
                  halfWidthBottom,
                  false,
                  true,
                  false,
                  false,
                  light,
                  vanillaWorld
               );
            }
         }
      }
   }

   private static void drawBranchFace(
      Matrix4f posMat,
      Pose entry,
      VertexConsumer vertices,
      float x1,
      float z1,
      int segmentIndex,
      float x2,
      float z2,
      float r,
      float g,
      float b,
      float a,
      float offsetTop,
      float offsetBottom,
      boolean xNeg1,
      boolean zNeg1,
      boolean xNeg2,
      boolean zNeg2,
      int light,
      boolean vanillaWorld
   ) {
      float yBottom = segmentIndex * 16.0F;
      float yTop = (segmentIndex + 1) * 16.0F;
      float p0x = x1 + (xNeg1 ? offsetBottom : -offsetBottom);
      float p0z = z1 + (zNeg1 ? offsetBottom : -offsetBottom);
      float p1x = x2 + (xNeg1 ? offsetTop : -offsetTop);
      float p1z = z2 + (zNeg1 ? offsetTop : -offsetTop);
      float p2x = x2 + (xNeg2 ? offsetTop : -offsetTop);
      float p2z = z2 + (zNeg2 ? offsetTop : -offsetTop);
      float p3x = x1 + (xNeg2 ? offsetBottom : -offsetBottom);
      float p3z = z1 + (zNeg2 ? offsetBottom : -offsetBottom);
      if (vanillaWorld) {
         vertices.addVertex(posMat, p0x, yBottom, p0z).setColor(r, g, b, a);
         vertices.addVertex(posMat, p1x, yTop, p1z).setColor(r, g, b, a);
         vertices.addVertex(posMat, p2x, yTop, p2z).setColor(r, g, b, a);
         vertices.addVertex(posMat, p3x, yBottom, p3z).setColor(r, g, b, a);
      } else {
         int argb = ARGB.color(
            Math.round(Mth.clamp(a, 0.0F, 1.0F) * 255.0F),
            Math.round(Mth.clamp(r, 0.0F, 1.0F) * 255.0F),
            Math.round(Mth.clamp(g, 0.0F, 1.0F) * 255.0F),
            Math.round(Mth.clamp(b, 0.0F, 1.0F) * 255.0F)
         );
         Vector3f n = new Vector3f(p1x - p0x, yTop - yBottom, p1z - p0z).cross(p3x - p0x, 0.0F, p3z - p0z);
         if (n.lengthSquared() < 1.0E-6F) {
            n.set(0.0F, 0.0F, 1.0F);
         } else {
            n.normalize();
         }

         emitTexturedVertex(entry, vertices, p0x, yBottom, p0z, 0.1875F, 0.71875F, argb, light, n);
         emitTexturedVertex(entry, vertices, p1x, yTop, p1z, 0.1875F, 0.625F, argb, light, n);
         emitTexturedVertex(entry, vertices, p2x, yTop, p2z, 0.8125F, 0.625F, argb, light, n);
         emitTexturedVertex(entry, vertices, p3x, yBottom, p3z, 0.8125F, 0.71875F, argb, light, n);
      }
   }

   private static void renderGroundImpactFlash(Pose entry, VertexConsumer vertices, float alphaFactor, int light, boolean vanillaWorld) {
      Matrix4f posMat = entry.pose();
      float[] radii = new float[]{0.75F, 1.6F};
      if (!vanillaWorld) {
         radii = new float[]{4.2F, 8.8F};
      }

      float y = 0.08F;

      for (int i = 0; i < radii.length; i++) {
         float rad = radii[i];
         float a = (i == 0 ? 0.55F : 0.25F) * alphaFactor;
         if (vanillaWorld) {
            vertices.addVertex(posMat, -rad, y, -rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, rad, y, -rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, rad, y, rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, -rad, y, rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, -rad, y, rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, rad, y, rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, rad, y, -rad).setColor(0.7F, 0.82F, 1.0F, a);
            vertices.addVertex(posMat, -rad, y, -rad).setColor(0.7F, 0.82F, 1.0F, a);
         } else {
            int argb = ARGB.color(Math.round(a * 255.0F), 190, 225, 255);
            Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
            emitTexturedVertex(entry, vertices, -rad, y, -rad, 0.1875F, 0.625F, argb, light, up);
            emitTexturedVertex(entry, vertices, -rad, y, rad, 0.1875F, 0.71875F, argb, light, up);
            emitTexturedVertex(entry, vertices, rad, y, rad, 0.8125F, 0.71875F, argb, light, up);
            emitTexturedVertex(entry, vertices, rad, y, -rad, 0.8125F, 0.625F, argb, light, up);
         }
      }
   }

   private static void emitTexturedVertex(
      Pose entry, VertexConsumer vertices, float x, float y, float z, float u, float v, int argb, int light, Vector3f normal
   ) {
      vertices.addVertex(entry, x, y, z)
         .setColor(argb)
         .setUv(u, v)
         .setOverlay(OverlayTexture.NO_OVERLAY)
         .setLight(light)
         .setNormal(entry, normal.x, normal.y, normal.z);
   }
}
