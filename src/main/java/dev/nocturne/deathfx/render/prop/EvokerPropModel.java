package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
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
import org.joml.Vector3f;

public final class EvokerPropModel {
   public static final Identifier EVOKER_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/illager/evoker.png");
   public static final Identifier BOOK_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/enchanting_table_book.png");
   public static final Identifier MAGIC_CIRCLE_TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/magic_circle_purple.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private final ModelPart evokerRoot;
   private final ModelPart head;
   private final ModelPart torso;
   private final ModelPart leftArm;
   private final ModelPart rightArm;
   private final ModelPart bookRoot;
   private final ModelPart spine;
   private final ModelPart leftCover;
   private final ModelPart rightCover;
   private final ModelPart leftPages;
   private final ModelPart rightPages;

   public EvokerPropModel() {
      ModelPart evokerFull = createEvokerModelData().bakeRoot();
      this.evokerRoot = evokerFull.getChild("evoker_root");
      this.head = this.evokerRoot.getChild("head");
      this.torso = this.evokerRoot.getChild("torso");
      this.leftArm = this.evokerRoot.getChild("left_arm");
      this.rightArm = this.evokerRoot.getChild("right_arm");
      ModelPart bookFull = createBookModelData().bakeRoot();
      this.bookRoot = bookFull.getChild("book_root");
      this.spine = this.bookRoot.getChild("spine");
      this.leftCover = this.bookRoot.getChild("left_cover");
      this.rightCover = this.bookRoot.getChild("right_cover");
      this.leftPages = this.bookRoot.getChild("left_pages");
      this.rightPages = this.bookRoot.getChild("right_pages");
   }

   public static LayerDefinition createEvokerModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      PartDefinition evoker = root.addOrReplaceChild("evoker_root", CubeListBuilder.create(), PartPose.offset(20.0F, 24.0F, 4.0F));
      PartDefinition head = evoker.addOrReplaceChild(
         "head",
         CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F).texOffs(24, 0).addBox(-1.0F, -3.0F, -6.0F, 2.0F, 4.0F, 2.0F),
         PartPose.offset(0.0F, -14.0F, 0.0F)
      );
      evoker.addOrReplaceChild(
         "torso",
         CubeListBuilder.create().texOffs(16, 20).addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F).texOffs(0, 38).addBox(-4.5F, 0.0F, -3.5F, 9.0F, 19.0F, 7.0F),
         PartPose.offset(0.0F, -14.0F, 0.0F)
      );
      evoker.addOrReplaceChild(
         "left_arm", CubeListBuilder.create().texOffs(40, 46).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(5.0F, -12.0F, 0.0F)
      );
      evoker.addOrReplaceChild(
         "right_arm", CubeListBuilder.create().texOffs(40, 46).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-5.0F, -12.0F, 0.0F)
      );
      evoker.addOrReplaceChild(
         "left_leg", CubeListBuilder.create().texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(2.0F, -2.0F, 0.0F)
      );
      evoker.addOrReplaceChild(
         "right_leg", CubeListBuilder.create().texOffs(0, 22).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.0F, -2.0F, 0.0F)
      );
      return LayerDefinition.create(data, 64, 64);
   }

   public static LayerDefinition createBookModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      PartDefinition book = root.addOrReplaceChild("book_root", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
      book.addOrReplaceChild("spine", CubeListBuilder.create().texOffs(0, 0).addBox(-1.0F, -5.0F, -0.5F, 2.0F, 10.0F, 1.0F), PartPose.ZERO);
      book.addOrReplaceChild(
         "left_cover",
         CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -5.0F, -0.2F, 7.0F, 10.0F, 0.4F),
         PartPose.offsetAndRotation(0.8F, 0.0F, 0.0F, 0.0F, 0.38F, 0.0F)
      );
      book.addOrReplaceChild(
         "right_cover",
         CubeListBuilder.create().texOffs(16, 0).addBox(-7.0F, -5.0F, -0.2F, 7.0F, 10.0F, 0.4F),
         PartPose.offsetAndRotation(-0.8F, 0.0F, 0.0F, 0.0F, -0.38F, 0.0F)
      );
      book.addOrReplaceChild(
         "left_pages",
         CubeListBuilder.create().texOffs(0, 10).addBox(0.0F, -4.2F, -0.8F, 6.2F, 8.4F, 0.8F),
         PartPose.offsetAndRotation(0.8F, 0.0F, 0.0F, 0.0F, 0.38F, 0.0F)
      );
      book.addOrReplaceChild(
         "right_pages",
         CubeListBuilder.create().texOffs(12, 10).addBox(-6.2F, -4.2F, -0.8F, 6.2F, 8.4F, 0.8F),
         PartPose.offsetAndRotation(-0.8F, 0.0F, 0.0F, 0.0F, -0.38F, 0.0F)
      );
      return LayerDefinition.create(data, 64, 32);
   }

   public RenderType getEvokerRenderLayer() {
      return RenderTypes.entityTranslucent(EVOKER_TEXTURE);
   }

   public RenderType getBookRenderLayer() {
      return RenderTypes.entityTranslucent(BOOK_TEXTURE);
   }

   public RenderType getMagicCircleRenderLayer() {
      return RenderTypes.entityTranslucent(MAGIC_CIRCLE_TEXTURE);
   }

   public void renderEvoker(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         this.poseEvoker(t);
         int tint = ARGB.color(toAlphaByte(effectiveAlpha), 255, 255, 255);
         matrices.pushPose();
         this.evokerRoot.render(matrices, vertices, light, overlay, tint);
         matrices.popPose();
      }
   }

   public void renderBook(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         int bookLight = Math.max(light, 12583104);
         int tint = ARGB.color(toAlphaByte(effectiveAlpha), 255, 255, 255);
         matrices.pushPose();
         this.positionBookInHands(matrices, t);
         this.bookRoot.render(matrices, vertices, bookLight, overlay, tint);
         matrices.popPose();
      }
   }

   private void poseEvoker(float t) {
      this.evokerRoot.resetPose();
      this.head.resetPose();
      this.torso.resetPose();
      this.leftArm.resetPose();
      this.rightArm.resetPose();
      float posX = 0.0F;
      float posY = 24.0F;
      float posZ = 19.5F;
      float bodyYaw = 0.0F;
      float armPitch = -55.0F;
      float armYaw = 18.0F;
      float headPitch = 8.0F;
      float headYaw = -15.0F;
      if (t < 0.2F) {
         float appear = Easing.EASE_OUT_CUBIC.apply(t / 0.2F);
         armPitch = -25.0F - appear * 30.0F;
      } else if (t < 0.55F) {
         float castT = (t - 0.2F) / 0.35F;
         float cast = Easing.EASE_IN_OUT_CUBIC.apply(castT);
         armPitch = -55.0F - cast * 25.0F;
         headPitch = 8.0F - cast * 18.0F;
      } else if (t < 0.85F) {
         float holdT = (t - 0.55F) / 0.3F;
         float pulse = (float)Math.sin(holdT * Math.PI * 6.0) * 2.5F;
         armPitch = -80.0F + pulse;
         headPitch = -10.0F + pulse * 0.5F;
      } else {
         float endT = (t - 0.85F) / 0.15F;
         float settle = Easing.EASE_OUT_QUAD.apply(endT);
         armPitch = -80.0F + settle * 45.0F;
         headPitch = -10.0F + settle * 20.0F;
      }

      this.evokerRoot.loadPose(PartPose.offsetAndRotation(posX, posY, posZ, 0.0F, bodyYaw * (float) (Math.PI / 180.0), 0.0F));
      this.head.loadPose(PartPose.offsetAndRotation(0.0F, -14.0F, 0.0F, headPitch * (float) (Math.PI / 180.0), headYaw * (float) (Math.PI / 180.0), 0.0F));
      this.leftArm
         .loadPose(
            PartPose.offsetAndRotation(5.0F, -12.0F, 0.0F, armPitch * (float) (Math.PI / 180.0), -armYaw * (float) (Math.PI / 180.0), (float) (-Math.PI / 12))
         );
      this.rightArm
         .loadPose(
            PartPose.offsetAndRotation(-5.0F, -12.0F, 0.0F, armPitch * (float) (Math.PI / 180.0), armYaw * (float) (Math.PI / 180.0), (float) (Math.PI / 12))
         );
   }

   private void positionBookInHands(PoseStack matrices, float t) {
      float posX = 0.0F;
      float posY = 1.5F;
      float posZ = 1.21875F;
      matrices.translate(posX, posY, posZ);
      matrices.mulPose(Axis.YP.rotationDegrees(0.0F));
      float bookY = -0.75F;
      float bookZ = -0.45F;
      float bookPitch = 32.0F;
      if (t >= 0.2F && t < 0.55F) {
         float castT = (t - 0.2F) / 0.35F;
         float cast = Easing.EASE_IN_OUT_CUBIC.apply(castT);
         bookY -= cast * 0.22F;
         bookPitch += cast * 18.0F;
      } else if (t >= 0.55F && t < 0.85F) {
         bookY -= 0.22F;
         bookPitch += 18.0F;
      }

      matrices.translate(0.0F, bookY, bookZ);
      matrices.mulPose(Axis.XP.rotationDegrees(bookPitch));
      matrices.scale(0.0625F, 0.0625F, 0.0625F);
   }

   public void renderMagicCircle(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         Pose entry = matrices.last();
         float grow = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, t / 0.32F));
         float maxRadius = 2.5F * grow;
         float groundY = 1.495F;
         float pulse = 0.85F + 0.15F * (float)Math.sin(t * Math.PI * 6.0);
         if (grow > 0.05F) {
            float lightRadius = maxRadius * 1.15F;
            int coreLight = ARGB.color(toAlphaByte(effectiveAlpha * grow * 0.22F * pulse), 195, 65, 255);
            int outerLight = ARGB.color(0, 110, 15, 180);
            this.emitDoubleSidedRing(entry, vertices, groundY + 0.005F, 0.1F, lightRadius, t * 0.4F, 20, coreLight, outerLight);
         }

         float rotClockwise = t * 1.35F;
         float rotCounter = -t * 1.85F;
         int circleColor = ARGB.color(toAlphaByte(effectiveAlpha * grow * pulse), 255, 255, 255);
         this.emitTexturedCircle(entry, vertices, 0.0F, groundY, 0.0F, maxRadius, rotClockwise, circleColor);
         if (grow > 0.4F) {
            float innerRadius = maxRadius * 0.58F;
            int innerColor = ARGB.color(toAlphaByte(effectiveAlpha * grow * 0.65F * pulse), 220, 140, 255);
            this.emitTexturedCircle(entry, vertices, 0.0F, groundY - 0.002F, 0.0F, innerRadius, rotCounter, innerColor);
         }

         this.renderAscendingRunes(entry, vertices, groundY, maxRadius, t, effectiveAlpha);
         if (t >= 0.45F && t <= 0.75F) {
            float strikeT = (t - 0.45F) / 0.3F;
            this.renderArcaneFangs(entry, vertices, groundY, maxRadius * 0.65F, strikeT, effectiveAlpha);
         }
      }
   }

   private void emitTexturedCircle(Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float radius, float rotation, int color) {
      float cos = (float)Math.cos(rotation);
      float sin = (float)Math.sin(rotation);
      float dx1 = -radius * cos - -radius * sin;
      float dz1 = -radius * sin + -radius * cos;
      float dx2 = radius * cos - -radius * sin;
      float dz2 = radius * sin + -radius * cos;
      float dx3 = radius * cos - radius * sin;
      float dz3 = radius * sin + radius * cos;
      float dx4 = -radius * cos - radius * sin;
      float dz4 = -radius * sin + radius * cos;
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f down = new Vector3f(0.0F, -1.0F, 0.0F);
      Vector3f p0 = new Vector3f(cx + dx1, cy, cz + dz1);
      Vector3f p1 = new Vector3f(cx + dx2, cy, cz + dz2);
      Vector3f p2 = new Vector3f(cx + dx3, cy, cz + dz3);
      Vector3f p3 = new Vector3f(cx + dx4, cy, cz + dz4);
      this.emitQuad(entry, vertices, p0, p1, p2, p3, up, 0.0F, 0.0F, 1.0F, 1.0F, color);
      this.emitQuad(entry, vertices, p3, p2, p1, p0, down, 0.0F, 0.0F, 1.0F, 1.0F, color);
   }

   private void renderAscendingRunes(Pose entry, VertexConsumer vertices, float baseY, float radius, float t, float alpha) {
      int count = 32;
      Vector3f normal = new Vector3f(0.0F, 0.0F, 1.0F);

      for (int i = 0; i < count; i++) {
         float seed = (float)i / count;
         float cycle = (t * 1.4F + seed * 3.7F) % 1.0F;
         float angle = seed * (float) (Math.PI * 2) + cycle * 3.0F;
         float r = radius * (0.35F + 0.6F * (float)Math.sin(cycle * Math.PI));
         float rx = (float)Math.cos(angle) * r;
         float ry = baseY - cycle * 2.8F;
         float rz = (float)Math.sin(angle) * r;
         float life = (float)Math.sin(cycle * Math.PI);
         float size = 0.065F + life * 0.045F;
         int col = i % 3 == 0 ? ARGB.color(toAlphaByte(alpha * life * 0.95F), 245, 140, 255) : ARGB.color(toAlphaByte(alpha * life * 0.85F), 170, 45, 245);
         Vector3f p0 = new Vector3f(rx - size, ry - size, rz);
         Vector3f p1 = new Vector3f(rx + size, ry - size, rz);
         Vector3f p2 = new Vector3f(rx + size, ry + size, rz);
         Vector3f p3 = new Vector3f(rx - size, ry + size, rz);
         this.emitQuad(entry, vertices, p0, p1, p2, p3, normal, 0.2F, 0.2F, 0.8F, 0.8F, col);
      }
   }

   private void renderArcaneFangs(Pose entry, VertexConsumer vertices, float baseY, float radius, float strikeT, float alpha) {
      float snap = (float)Math.sin(strikeT * Math.PI);
      float fangHeight = snap * 1.55F;
      int fangCount = 5;
      Vector3f normal = new Vector3f(0.0F, 1.0F, 0.0F);

      for (int i = 0; i < fangCount; i++) {
         float angle = (float)i / fangCount * (float) (Math.PI * 2) + 0.35F;
         float fx = (float)Math.cos(angle) * (radius * (1.0F - snap * 0.35F));
         float fz = (float)Math.sin(angle) * (radius * (1.0F - snap * 0.35F));
         int colBase = ARGB.color(toAlphaByte(alpha * snap * 0.95F), 220, 80, 255);
         int colTip = ARGB.color(toAlphaByte(alpha * snap * 0.85F), 255, 180, 255);
         float w = 0.12F;
         Vector3f p0 = new Vector3f(fx - w, baseY, fz - w);
         Vector3f p1 = new Vector3f(fx + w, baseY, fz - w);
         Vector3f p2 = new Vector3f(fx, baseY - fangHeight, fz);
         Vector3f p3 = new Vector3f(fx, baseY - fangHeight, fz);
         this.emitQuad(entry, vertices, p0, p1, p2, p3, normal, 0.0F, 0.0F, 1.0F, 1.0F, colBase, colBase, colTip, colTip);
      }
   }

   private void emitDoubleSidedRing(Pose entry, VertexConsumer vertices, float y, float innerR, float outerR, float rot, int segments, int cInner, int cOuter) {
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f down = new Vector3f(0.0F, -1.0F, 0.0F);
      float step = (float) (Math.PI * 2) / segments;

      for (int i = 0; i < segments; i++) {
         float a0 = rot + i * step;
         float a1 = rot + (i + 1) * step;
         float cos0 = (float)Math.cos(a0);
         float sin0 = (float)Math.sin(a0);
         float cos1 = (float)Math.cos(a1);
         float sin1 = (float)Math.sin(a1);
         Vector3f p0 = new Vector3f(cos0 * innerR, y, sin0 * innerR);
         Vector3f p1 = new Vector3f(cos0 * outerR, y, sin0 * outerR);
         Vector3f p2 = new Vector3f(cos1 * outerR, y, sin1 * outerR);
         Vector3f p3 = new Vector3f(cos1 * innerR, y, sin1 * innerR);
         this.emitQuad(entry, vertices, p0, p1, p2, p3, up, 0.5F, 0.5F, 0.5F, 0.5F, cInner, cOuter, cOuter, cInner);
         this.emitQuad(entry, vertices, p3, p2, p1, p0, down, 0.5F, 0.5F, 0.5F, 0.5F, cInner, cOuter, cOuter, cInner);
      }
   }

   private void emitQuad(
      Pose entry, VertexConsumer vertices, Vector3f p0, Vector3f p1, Vector3f p2, Vector3f p3, Vector3f normal, float u0, float v0, float u1, float v1, int c
   ) {
      this.emitQuad(entry, vertices, p0, p1, p2, p3, normal, u0, v0, u1, v1, c, c, c, c);
   }

   private void emitQuad(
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

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static int toAlphaByte(float a) {
      return Math.max(0, Math.min(255, Math.round(a * 255.0F)));
   }
}
