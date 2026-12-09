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
import org.joml.Vector3f;

public final class ReaperPropModel {
   public static final Identifier TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/reaper.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final float VFX_U0 = 0.65625F;
   private static final float VFX_U1 = 0.96875F;
   private static final float VFX_V0 = 0.53125F;
   private static final float VFX_V1 = 0.96875F;
   private final ModelPart root = createModelData().bakeRoot();
   private final ModelPart reaperBody = this.root.getChild("reaper_body");
   private final ModelPart headGroup;
   private final ModelPart torsoGroup = this.reaperBody.getChild("torso_group");
   private final ModelPart leftArmGroup;
   private final ModelPart rightArmGroup;
   private final ModelPart scytheGroup;
   private final ModelPart wraithTailGroup;

   public ReaperPropModel() {
      this.headGroup = this.torsoGroup.getChild("head_group");
      this.leftArmGroup = this.torsoGroup.getChild("left_arm_group");
      this.rightArmGroup = this.torsoGroup.getChild("right_arm_group");
      this.scytheGroup = this.rightArmGroup.getChild("scythe_group");
      this.wraithTailGroup = this.reaperBody.getChild("wraith_tail_group");
   }

   public static LayerDefinition createModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition modelRoot = data.getRoot();
      PartDefinition body = modelRoot.addOrReplaceChild("reaper_body", CubeListBuilder.create(), PartPose.offset(0.0F, 4.0F, 14.0F));
      PartDefinition torso = body.addOrReplaceChild(
         "torso_group",
         CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -12.0F, -3.0F, 9.0F, 13.0F, 6.0F).texOffs(28, 0).addBox(-4.0F, 1.0F, -2.5F, 8.0F, 7.0F, 5.0F),
         PartPose.ZERO
      );
      torso.addOrReplaceChild(
         "shoulder_l",
         CubeListBuilder.create().texOffs(28, 12).addBox(-1.8F, -3.0F, -2.5F, 4.2F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(4.8F, -11.5F, 0.0F, 0.0F, 0.0F, -0.2F)
      );
      torso.addOrReplaceChild(
         "shoulder_r",
         CubeListBuilder.create().texOffs(28, 12).addBox(-2.4F, -3.0F, -2.5F, 4.2F, 5.0F, 5.0F),
         PartPose.offsetAndRotation(-4.8F, -11.5F, 0.0F, 0.0F, 0.0F, 0.2F)
      );
      torso.addOrReplaceChild(
         "skirt_front",
         CubeListBuilder.create().texOffs(0, 34).addBox(-4.5F, 0.0F, -2.6F, 9.0F, 17.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, -0.18F, 0.0F, 0.0F)
      );
      torso.addOrReplaceChild(
         "skirt_back",
         CubeListBuilder.create().texOffs(14, 34).addBox(-4.5F, 0.0F, 1.8F, 9.0F, 18.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, 0.22F, 0.0F, 0.0F)
      );
      PartDefinition head = torso.addOrReplaceChild(
         "head_group",
         CubeListBuilder.create()
            .texOffs(64, 0)
            .addBox(-3.5F, -7.5F, -3.5F, 7.0F, 7.0F, 7.0F)
            .texOffs(64, 20)
            .addBox(-4.6F, -9.0F, -4.6F, 9.2F, 9.5F, 9.5F)
            .texOffs(96, 0)
            .addBox(-3.0F, -11.2F, -1.0F, 6.0F, 3.5F, 6.0F),
         PartPose.offset(0.0F, -11.8F, -0.4F)
      );
      head.addOrReplaceChild(
         "hood_back_drape",
         CubeListBuilder.create().texOffs(100, 42).addBox(-4.5F, 0.0F, -0.5F, 9.0F, 14.0F, 1.0F),
         PartPose.offsetAndRotation(0.0F, -7.0F, 5.0F, 0.22F, 0.0F, 0.0F)
      );
      PartDefinition leftArm = torso.addOrReplaceChild(
         "left_arm_group", CubeListBuilder.create().texOffs(48, 0).addBox(-1.5F, -1.0F, -1.5F, 3.2F, 11.0F, 3.2F), PartPose.offset(5.5F, -10.5F, 0.0F)
      );
      leftArm.addOrReplaceChild(
         "left_forearm",
         CubeListBuilder.create().texOffs(48, 16).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 11.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.35F, 0.0F, 0.08F)
      );
      PartDefinition rightArm = torso.addOrReplaceChild(
         "right_arm_group", CubeListBuilder.create().texOffs(48, 0).addBox(-1.7F, -1.0F, -1.5F, 3.2F, 11.0F, 3.2F), PartPose.offset(-5.5F, -10.5F, 0.0F)
      );
      rightArm.addOrReplaceChild(
         "right_forearm",
         CubeListBuilder.create().texOffs(48, 16).addBox(-1.5F, -0.5F, -1.5F, 3.0F, 11.0F, 3.0F),
         PartPose.offsetAndRotation(0.0F, 9.5F, 0.0F, -0.45F, 0.0F, -0.1F)
      );
      PartDefinition scythe = rightArm.addOrReplaceChild(
         "scythe_group",
         CubeListBuilder.create()
            .texOffs(0, 65)
            .addBox(-1.0F, -26.0F, -1.0F, 2.0F, 44.0F, 2.0F)
            .texOffs(42, 65)
            .addBox(-2.0F, -28.0F, -2.0F, 4.0F, 4.0F, 4.0F)
            .texOffs(0, 96)
            .addBox(-1.0F, -34.0F, -1.0F, 2.0F, 7.0F, 2.0F)
            .texOffs(20, 65)
            .addBox(-1.0F, -28.0F, -11.0F, 2.0F, 4.5F, 10.0F)
            .texOffs(20, 65)
            .addBox(-0.7F, -22.5F, -19.0F, 1.4F, 3.2F, 9.0F),
         PartPose.offsetAndRotation(0.0F, 18.5F, -3.5F, 1.35F, 0.0F, 0.0F)
      );
      PartDefinition wraithTail = body.addOrReplaceChild(
         "wraith_tail_group", CubeListBuilder.create().texOffs(0, 34).addBox(-3.0F, 0.0F, -2.0F, 6.0F, 10.0F, 4.0F), PartPose.offset(0.0F, 5.0F, 0.2F)
      );
      return LayerDefinition.create(data, 128, 128);
   }

   public RenderType getRenderLayer() {
      return RenderTypes.entityTranslucent(TEXTURE);
   }

   public void render(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         this.poseReaper(t);
         int bodyTint = ARGB.color(toAlphaByte(effectiveAlpha), 255, 255, 255);
         this.reaperBody.render(matrices, vertices, light, overlay, bodyTint);
         matrices.pushPose();
         this.reaperBody.translateAndRotate(matrices);
         this.torsoGroup.translateAndRotate(matrices);
         this.headGroup.translateAndRotate(matrices);
         this.renderGlowingEyeFlares(matrices.last(), vertices, effectiveAlpha);
         matrices.popPose();
         matrices.pushPose();
         this.reaperBody.translateAndRotate(matrices);
         this.renderNebulaCocoon(matrices.last(), vertices, t, effectiveAlpha);
         matrices.popPose();
         this.renderDarkDeathVfx(matrices.last(), vertices, t, effectiveAlpha);
      }
   }

   private void poseReaper(float t) {
      this.reaperBody.resetPose();
      this.torsoGroup.resetPose();
      this.headGroup.resetPose();
      this.leftArmGroup.resetPose();
      this.rightArmGroup.resetPose();
      this.scytheGroup.resetPose();
      this.wraithTailGroup.resetPose();
      float emerge = Easing.EASE_OUT_CUBIC.apply(Math.min(1.0F, t / 0.18F));
      float posY = 4.0F + (1.0F - emerge) * 32.0F;
      float posX = 0.0F;
      float posZ = 14.0F;
      float rootYawDeg = 0.0F;
      float torsoPitchDeg = 6.0F;
      float torsoYawDeg = -14.0F;
      float headPitchDeg = 12.0F;
      float headYawDeg = 4.0F;
      float leftArmPitchDeg = -24.0F;
      float leftArmRollDeg = -14.0F;
      float rightArmPitchDeg = -120.0F;
      float rightArmYawDeg = -42.0F;
      float rightArmRollDeg = 24.0F;
      if (t < 0.2F) {
         float windup = Easing.EASE_OUT_QUAD.apply(t / 0.2F);
         torsoPitchDeg -= 14.0F * windup;
         headPitchDeg += 10.0F * windup;
         rightArmPitchDeg -= 28.0F * windup;
         rightArmYawDeg += 18.0F * windup;
      } else if (t < 0.42F) {
         float slashP = (t - 0.2F) / 0.22F;
         float slash = Easing.EASE_IN_OUT_CUBIC.apply(slashP);
         posX -= slash * 4.5F;
         posZ -= slash * 14.5F;
         torsoPitchDeg += slash * 38.0F;
         torsoYawDeg += slash * 32.0F;
         headPitchDeg += slash * 16.0F;
         headYawDeg -= slash * 18.0F;
         rightArmPitchDeg += slash * 155.0F;
         rightArmYawDeg -= slash * 35.0F;
         rightArmRollDeg -= slash * 42.0F;
         leftArmPitchDeg += slash * 45.0F;
      } else if (t < 0.65F) {
         float settleP = (t - 0.42F) / 0.23F;
         float settle = Easing.EASE_OUT_QUAD.apply(settleP);
         posX = -4.5F + settle * 1.0F;
         posZ = -0.5F - settle * 1.5F;
         torsoPitchDeg = 30.0F - settle * 8.0F;
         torsoYawDeg = 18.0F - settle * 8.0F;
         rightArmPitchDeg = 35.0F - settle * 15.0F;
      } else {
         float fadeP = clamp01((t - 0.65F) / 0.35F);
         float fade = Easing.EASE_IN_QUAD.apply(fadeP);
         posY += fade * 36.0F;
         torsoPitchDeg = 22.0F - fade * 10.0F;
      }

      this.reaperBody.loadPose(PartPose.offsetAndRotation(posX, posY, posZ, 0.0F, rootYawDeg * (float) (Math.PI / 180.0), 0.0F));
      this.torsoGroup
         .loadPose(PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, torsoPitchDeg * (float) (Math.PI / 180.0), torsoYawDeg * (float) (Math.PI / 180.0), 0.0F));
      this.headGroup
         .loadPose(PartPose.offsetAndRotation(0.0F, -11.8F, -0.4F, headPitchDeg * (float) (Math.PI / 180.0), headYawDeg * (float) (Math.PI / 180.0), 0.0F));
      this.leftArmGroup
         .loadPose(
            PartPose.offsetAndRotation(5.5F, -10.5F, 0.0F, leftArmPitchDeg * (float) (Math.PI / 180.0), 0.0F, leftArmRollDeg * (float) (Math.PI / 180.0))
         );
      this.rightArmGroup
         .loadPose(
            PartPose.offsetAndRotation(
               -5.5F,
               -10.5F,
               0.0F,
               rightArmPitchDeg * (float) (Math.PI / 180.0),
               rightArmYawDeg * (float) (Math.PI / 180.0),
               rightArmRollDeg * (float) (Math.PI / 180.0)
            )
         );
   }

   private void renderNebulaCocoon(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      int nebulaQuads = 16;

      for (int i = 0; i < nebulaQuads; i++) {
         float seed = (float)i / nebulaQuads;
         float cycle = (progress * 1.5F + seed * 3.5F) % 1.0F;
         float angle = seed * (float) (Math.PI * 2) + cycle * 3.0F;
         float orbitR = 4.0F + 2.5F * (float)Math.sin(cycle * Math.PI);
         float mx = (float)Math.cos(angle) * orbitR;
         float my = 8.0F + seed * 28.0F;
         float mz = (float)Math.sin(angle) * orbitR;
         float life = (float)Math.sin(cycle * Math.PI);
         float quadSize = 1.6F + life * 1.6F;

         int nebulaColor = switch (i % 3) {
            case 0 -> ARGB.color(toAlphaByte(alpha * life * 0.42F), 175, 45, 255);
            case 1 -> ARGB.color(toAlphaByte(alpha * life * 0.38F), 65, 10, 115);
            default -> ARGB.color(toAlphaByte(alpha * life * 0.46F), 8, 4, 14);
         };
         this.emitDiamond(entry, vertices, mx, my, mz, quadSize, nebulaColor);
      }
   }

   private void renderGlowingEyeFlares(Pose entry, VertexConsumer vertices, float alpha) {
      int coreCol = ARGB.color(toAlphaByte(alpha * 0.98F), 255, 60, 95);
      int outerCol = ARGB.color(toAlphaByte(alpha * 0.6F), 200, 20, 220);
      float z = -0.255F;
      float y = -0.25F;
      float lx = 0.084375F;
      this.emitDiamond(entry, vertices, lx, y, z, 0.04F, outerCol);
      this.emitDiamond(entry, vertices, lx, y, z - 0.002F, 0.022F, coreCol);
      float rx = -0.084375F;
      this.emitDiamond(entry, vertices, rx, y, z, 0.04F, outerCol);
      this.emitDiamond(entry, vertices, rx, y, z - 0.002F, 0.022F, coreCol);
   }

   private void renderDarkDeathVfx(Pose entry, VertexConsumer vertices, float progress, float alpha) {
      float poolGrow = Easing.EASE_OUT_CUBIC.apply(clamp01(progress / 0.16F));
      if (poolGrow > 0.01F) {
         float radius = 1.65F * poolGrow;
         int coreBlack = ARGB.color(toAlphaByte(alpha * 0.85F), 6, 4, 10);
         int outerFade = ARGB.color(0, 70, 10, 120);
         float y = 1.48875F;
         this.emitDoubleSidedRing(entry, vertices, y, 0.1F, radius, progress * 0.6F, 12, coreBlack, outerFade);
      }

      int smokeCount = 16;

      for (int i = 0; i < smokeCount; i++) {
         float seed = (float)i / smokeCount;
         float cycle = (progress * 1.35F + seed * 3.0F) % 1.0F;
         float angle = seed * (float) (Math.PI * 2) + cycle * 2.8F;
         float r = i % 2 == 0 ? 0.75F : 1.25F;
         float sx = (float)Math.cos(angle) * r;
         float sy = 1.45F - cycle * 2.9F;
         float sz = (float)Math.sin(angle) * r - 0.25F;
         float life = (float)Math.sin(cycle * Math.PI);
         float size = i % 3 == 0 ? 0.12F : 0.08F;

         int col = switch (i % 3) {
            case 0 -> ARGB.color(toAlphaByte(alpha * life * 0.85F), 195, 50, 245);
            case 1 -> ARGB.color(toAlphaByte(alpha * life * 0.75F), 75, 12, 135);
            default -> ARGB.color(toAlphaByte(alpha * life * 0.9F), 6, 4, 10);
         };
         this.emitDiamond(entry, vertices, sx, sy, sz, size, col);
      }

      if (progress >= 0.18F && progress <= 0.42F) {
         float slashT = (progress - 0.18F) / 0.24F;
         float fade = (float)Math.sin(slashT * Math.PI);
         this.renderCrescentScytheArc(entry, vertices, slashT, alpha * fade);
      }

      if (progress >= 0.22F && progress <= 0.72F) {
         float soulT = (progress - 0.22F) / 0.5F;
         float soulFade = (float)Math.sin(soulT * Math.PI);
         float wx = 0.45F * Easing.EASE_IN_OUT_SINE.apply(soulT);
         float wy = 0.45F - soulT * 1.25F;
         float wz = 0.35F * soulT;
         int soulCol = ARGB.color(toAlphaByte(alpha * soulFade * 0.95F), 235, 120, 255);
         this.emitDiamond(entry, vertices, wx, wy, wz, 0.09F, soulCol);
      }
   }

   private void renderCrescentScytheArc(Pose entry, VertexConsumer vertices, float t, float alpha) {
      int segments = 12;
      float baseRadius = 1.45F;
      float sweepStart = -1.25F + t * 0.65F;
      float sweepAngle = 2.65F;
      Vector3f normal = new Vector3f(0.24F, 0.88F, 0.4F);
      normal.normalize();

      for (int i = 0; i < segments; i++) {
         float f0 = (float)i / segments;
         float f1 = (float)(i + 1) / segments;
         float a0 = sweepStart + f0 * sweepAngle;
         float a1 = sweepStart + f1 * sweepAngle;
         float r0 = baseRadius + (float)Math.sin(f0 * Math.PI) * 0.25F;
         float r1 = baseRadius + (float)Math.sin(f1 * Math.PI) * 0.25F;
         float w0 = 0.18F * (float)Math.sin(f0 * Math.PI);
         float w1 = 0.18F * (float)Math.sin(f1 * Math.PI);
         float cx = -0.15F + f0 * 0.35F;
         float cy = 0.25F - f0 * 0.45F;
         float cz = -0.1F;
         Vector3f p0 = new Vector3f(cx + (float)Math.cos(a0) * (r0 - w0), cy + (float)Math.sin(a0) * 0.42F, cz + (float)Math.sin(a0) * (r0 - w0) * 0.55F);
         Vector3f p1 = new Vector3f(cx + (float)Math.cos(a0) * (r0 + w0), cy + (float)Math.sin(a0) * 0.42F + w0, cz + (float)Math.sin(a0) * (r0 + w0) * 0.55F);
         Vector3f p2 = new Vector3f(cx + (float)Math.cos(a1) * (r1 + w1), cy + (float)Math.sin(a1) * 0.42F + w1, cz + (float)Math.sin(a1) * (r1 + w1) * 0.55F);
         Vector3f p3 = new Vector3f(cx + (float)Math.cos(a1) * (r1 - w1), cy + (float)Math.sin(a1) * 0.42F, cz + (float)Math.sin(a1) * (r1 - w1) * 0.55F);
         float intensity = (float)Math.sin(f0 * Math.PI);
         int colInner = ARGB.color(toAlphaByte(alpha * intensity * 0.98F), 225, 65, 255);
         int colOuter = ARGB.color(toAlphaByte(alpha * intensity * 0.4F), 25, 6, 40);
         this.emitQuadWithNormal(entry, vertices, p0, p1, p2, p3, normal, 0.65625F, 0.53125F, 0.96875F, 0.96875F, colInner, colOuter, colOuter, colInner);
         this.emitQuadWithNormal(
            entry,
            vertices,
            p3,
            p2,
            p1,
            p0,
            new Vector3f(-normal.x, -normal.y, -normal.z),
            0.65625F,
            0.53125F,
            0.96875F,
            0.96875F,
            colInner,
            colOuter,
            colOuter,
            colInner
         );
      }
   }

   private void emitDiamond(Pose entry, VertexConsumer vertices, float cx, float cy, float cz, float r, int col) {
      Vector3f nf = new Vector3f(0.0F, 0.0F, 1.0F);
      Vector3f nb = new Vector3f(0.0F, 0.0F, -1.0F);
      Vector3f p0 = new Vector3f(cx - r, cy - r * 0.55F, cz);
      Vector3f p1 = new Vector3f(cx + r, cy - r * 0.55F, cz);
      Vector3f p2 = new Vector3f(cx + r, cy + r * 0.55F, cz);
      Vector3f p3 = new Vector3f(cx - r, cy + r * 0.55F, cz);
      this.emitQuadWithNormal(entry, vertices, p0, p1, p2, p3, nf, 0.65625F, 0.53125F, 0.96875F, 0.96875F, col, col, col, col);
      this.emitQuadWithNormal(entry, vertices, p3, p2, p1, p0, nb, 0.65625F, 0.53125F, 0.96875F, 0.96875F, col, col, col, col);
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
         this.emitQuadWithNormal(entry, vertices, p0, p1, p2, p3, up, 0.65625F, 0.53125F, 0.96875F, 0.96875F, cInner, cOuter, cOuter, cInner);
         this.emitQuadWithNormal(entry, vertices, p3, p2, p1, p0, down, 0.65625F, 0.53125F, 0.96875F, 0.96875F, cInner, cOuter, cOuter, cInner);
      }
   }

   private void emitQuadWithNormal(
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
