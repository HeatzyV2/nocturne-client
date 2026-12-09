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
import net.minecraft.util.Mth;
import org.joml.Vector3f;

public final class GraveyardPropModel {
   public static final Identifier GRAVE_TEXTURE = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/entity/graveyard.png");
   public static final Identifier ZOMBIE_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/zombie/zombie.png");
   public static final Identifier SKELETON_TEXTURE = Identifier.fromNamespaceAndPath("minecraft", "textures/entity/skeleton/skeleton.png");
   private static final int FULL_BRIGHT_LIGHT = 15728880;
   private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
   private static final float TWO_PI = (float) (Math.PI * 2);
   private static final float MIST_U0 = 0.03125F;
   private static final float MIST_U1 = 0.46875F;
   private static final float MIST_V0 = 0.53125F;
   private static final float MIST_V1 = 0.96875F;
   private static final float CLOD_U0 = 0.5625F;
   private static final float CLOD_U1 = 0.9375F;
   private static final float CLOD_V0 = 0.5625F;
   private static final float CLOD_V1 = 0.9375F;
   private static final float[][] GRAVES = new float[][]{{-20.0F, 4.0F, -18.0F}, {24.0F, 6.0F, 24.0F}, {4.0F, 26.0F, -6.0F}};
   private final ModelPart tombstoneRoot = createTombstoneModelData().bakeRoot();
   private final ModelPart zombieRoot;
   private final ModelPart zombieHead;
   private final ModelPart zombieBody;
   private final ModelPart zombieLeftArm;
   private final ModelPart zombieRightArm;
   private final ModelPart zombieLeftLeg;
   private final ModelPart zombieRightLeg;
   private final ModelPart skeletonRoot;
   private final ModelPart skeletonHead;
   private final ModelPart skeletonBody;
   private final ModelPart skeletonLeftArm;
   private final ModelPart skeletonRightArm;
   private final ModelPart skeletonLeftLeg;
   private final ModelPart skeletonRightLeg;

   public GraveyardPropModel() {
      ModelPart zFull = createZombieModelData().bakeRoot();
      this.zombieRoot = zFull;
      this.zombieHead = zFull.getChild("head");
      this.zombieBody = zFull.getChild("body");
      this.zombieLeftArm = zFull.getChild("left_arm");
      this.zombieRightArm = zFull.getChild("right_arm");
      this.zombieLeftLeg = zFull.getChild("left_leg");
      this.zombieRightLeg = zFull.getChild("right_leg");
      ModelPart sFull = createSkeletonModelData().bakeRoot();
      this.skeletonRoot = sFull;
      this.skeletonHead = sFull.getChild("head");
      this.skeletonBody = sFull.getChild("body");
      this.skeletonLeftArm = sFull.getChild("left_arm");
      this.skeletonRightArm = sFull.getChild("right_arm");
      this.skeletonLeftLeg = sFull.getChild("left_leg");
      this.skeletonRightLeg = sFull.getChild("right_leg");
   }

   public static LayerDefinition createTombstoneModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      PartDefinition grave = root.addOrReplaceChild("grave", CubeListBuilder.create(), PartPose.offset(0.0F, 24.0F, 0.0F));
      grave.addOrReplaceChild("plinth", CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -2.0F, 6.5F, 12.0F, 2.0F, 5.0F), PartPose.ZERO);
      grave.addOrReplaceChild("slab", CubeListBuilder.create().texOffs(0, 8).addBox(-5.0F, -14.0F, 7.2F, 10.0F, 12.0F, 3.6F), PartPose.ZERO);
      grave.addOrReplaceChild("arch_top", CubeListBuilder.create().texOffs(4, 2).addBox(-3.5F, -16.5F, 7.4F, 7.0F, 2.5F, 3.2F), PartPose.ZERO);
      grave.addOrReplaceChild("cross_vert", CubeListBuilder.create().texOffs(10, 12).addBox(-0.8F, -12.5F, 6.6F, 1.6F, 7.5F, 0.7F), PartPose.ZERO);
      grave.addOrReplaceChild("cross_bar", CubeListBuilder.create().texOffs(8, 12).addBox(-2.8F, -10.5F, 6.6F, 5.6F, 1.5F, 0.7F), PartPose.ZERO);
      grave.addOrReplaceChild("dirt_mound", CubeListBuilder.create().texOffs(32, 0).addBox(-6.5F, -2.2F, -5.0F, 13.0F, 2.2F, 11.0F), PartPose.ZERO);
      grave.addOrReplaceChild("dirt_ridge_l", CubeListBuilder.create().texOffs(36, 4).addBox(5.5F, -1.6F, -4.0F, 2.0F, 1.6F, 9.0F), PartPose.ZERO);
      grave.addOrReplaceChild("dirt_ridge_r", CubeListBuilder.create().texOffs(36, 4).addBox(-7.5F, -1.6F, -4.0F, 2.0F, 1.6F, 9.0F), PartPose.ZERO);
      return LayerDefinition.create(data, 64, 64);
   }

   public static LayerDefinition createZombieModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
      root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
      root.addOrReplaceChild(
         "right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-5.0F, 2.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "left_arm", CubeListBuilder.create().texOffs(32, 48).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(5.0F, 2.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "left_leg", CubeListBuilder.create().texOffs(16, 48).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F)
      );
      return LayerDefinition.create(data, 64, 64);
   }

   public static LayerDefinition createSkeletonModelData() {
      MeshDefinition data = new MeshDefinition();
      PartDefinition root = data.getRoot();
      root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
      root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(16, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
      root.addOrReplaceChild(
         "right_arm", CubeListBuilder.create().texOffs(40, 16).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(-5.0F, 2.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "left_arm", CubeListBuilder.create().texOffs(40, 16).mirror().addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(5.0F, 2.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "right_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(-2.0F, 12.0F, 0.0F)
      );
      root.addOrReplaceChild(
         "left_leg", CubeListBuilder.create().texOffs(0, 16).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F), PartPose.offset(2.0F, 12.0F, 0.0F)
      );
      return LayerDefinition.create(data, 64, 32);
   }

   public RenderType getGraveRenderLayer() {
      return RenderTypes.entityTranslucent(GRAVE_TEXTURE);
   }

   public RenderType getZombieRenderLayer() {
      return RenderTypes.entityTranslucent(ZOMBIE_TEXTURE);
   }

   public RenderType getSkeletonRenderLayer() {
      return RenderTypes.entityTranslucent(SKELETON_TEXTURE);
   }

   public RenderType getVfxRenderLayer() {
      return RenderTypes.entityTranslucentEmissive(GRAVE_TEXTURE);
   }

   public void renderTombstones(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F)) {
         for (int i = 0; i < GRAVES.length; i++) {
            float stagger = i * 0.03F;
            float rise = Easing.EASE_OUT_CUBIC.apply(clamp01((t - stagger) / 0.14F));
            float sink = t >= 0.8F ? Easing.EASE_IN_CUBIC.apply(clamp01((t - 0.8F) / 0.19F)) : 0.0F;
            float graveScale = Math.max(0.01F, rise * (1.0F - sink));
            float graveAlpha = effectiveAlpha * graveScale;
            if (!(graveAlpha <= 0.01F)) {
               int tint = ARGB.color(toByte(graveAlpha), 255, 255, 255);
               matrices.pushPose();
               matrices.translate(GRAVES[i][0] / 16.0F, 1.5F, GRAVES[i][1] / 16.0F);
               matrices.mulPose(Axis.YP.rotationDegrees(GRAVES[i][2]));
               matrices.scale(graveScale, graveScale, graveScale);
               matrices.translate(0.0F, -1.5F, 0.0F);
               this.tombstoneRoot.render(matrices, vertices, light, overlay, tint);
               matrices.popPose();
            }
         }
      }
   }

   public void renderZombies(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F) && !(t < 0.12F) && !(t > 0.86F)) {
         this.renderGrabberZombie(matrices, vertices, light, overlay, t, effectiveAlpha);
         this.renderFlankZombie(matrices, vertices, light, overlay, t, effectiveAlpha);
      }
   }

   private void renderGrabberZombie(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float t, float alpha) {
      float gx = GRAVES[0][0];
      float gz = GRAVES[0][1];
      float gyOffset = 0.0F;
      float yawDeg = -72.0F;
      float armPitch = -92.0F;
      float bodyPitch = 10.0F;
      float localScale = 1.0F;
      float localAlpha = alpha;
      boolean showLegs = false;
      if (t < 0.36F) {
         float e = Easing.EASE_OUT_CUBIC.apply(clamp01((t - 0.12F) / 0.24F));
         gyOffset = (1.0F - e) * 14.0F;
         localScale = 0.35F + 0.65F * e;
         localAlpha *= e;
         yawDeg = -22.0F - e * 50.0F;
         armPitch = -138.0F + e * 46.0F;
         showLegs = e > 0.55F;
      } else if (t < 0.5F) {
         float l = Easing.EASE_IN_OUT_CUBIC.apply((t - 0.36F) / 0.14F);
         gx = GRAVES[0][0] + l * 10.5F;
         gz = GRAVES[0][1] - l * 2.5F;
         yawDeg = -72.0F - l * 12.0F;
         armPitch = -92.0F - l * 8.0F;
         bodyPitch = 10.0F + l * 8.0F;
         showLegs = true;
      } else {
         if (!(t < 0.78F)) {
            return;
         }

         float d = Easing.EASE_IN_CUBIC.apply((t - 0.5F) / 0.28F);
         gx = -9.5F - d * 10.5F;
         gz = 1.5F + d * 2.5F;
         float sink = Math.max(0.0F, (t - 0.56F) / 0.22F);
         float sinkEase = Easing.EASE_IN_QUAD.apply(clamp01(sink));
         gyOffset = sinkEase * 15.0F;
         localScale = 1.0F - sinkEase * 0.45F;
         localAlpha *= 1.0F - sinkEase;
         yawDeg = -84.0F + d * 16.0F;
         armPitch = -100.0F + d * 18.0F;
         bodyPitch = 18.0F - d * 12.0F;
         showLegs = sinkEase < 0.45F;
      }

      if (!(localAlpha <= 0.01F)) {
         poseUndead(
            this.zombieHead,
            this.zombieBody,
            this.zombieLeftArm,
            this.zombieRightArm,
            this.zombieLeftLeg,
            this.zombieRightLeg,
            armPitch,
            bodyPitch,
            t * 8.0F,
            showLegs
         );
         int tint = ARGB.color(toByte(localAlpha), 255, 255, 255);
         matrices.pushPose();
         matrices.translate(gx / 16.0F, (24.0F + gyOffset) / 16.0F, gz / 16.0F);
         matrices.mulPose(Axis.YP.rotationDegrees(yawDeg));
         matrices.scale(localScale, localScale, localScale);
         matrices.translate(0.0F, -1.5F, 0.0F);
         this.zombieRoot.render(matrices, vertices, light, overlay, tint);
         matrices.popPose();
      }
   }

   private void renderFlankZombie(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float t, float alpha) {
      if (!(t < 0.16F) && !(t > 0.84F)) {
         float emerge = Easing.EASE_OUT_CUBIC.apply(clamp01((t - 0.16F) / 0.22F));
         float sink = t >= 0.62F ? Easing.EASE_IN_CUBIC.apply(clamp01((t - 0.62F) / 0.2F)) : 0.0F;
         float visibleAmt = emerge * (1.0F - sink);
         float localAlpha = alpha * visibleAmt;
         if (!(localAlpha <= 0.01F)) {
            float gyOffset = (1.0F - visibleAmt) * 14.0F;
            float localScale = 0.4F + 0.6F * visibleAmt;
            float sway = (float)Math.sin(t * 14.0F) * 8.0F;
            poseUndead(
               this.zombieHead,
               this.zombieBody,
               this.zombieLeftArm,
               this.zombieRightArm,
               this.zombieLeftLeg,
               this.zombieRightLeg,
               -94.0F + sway,
               12.0F,
               t * 7.0F,
               visibleAmt > 0.55F
            );
            int tint = ARGB.color(toByte(localAlpha), 255, 255, 255);
            matrices.pushPose();
            matrices.translate(GRAVES[2][0] / 16.0F, (24.0F + gyOffset) / 16.0F, GRAVES[2][1] / 16.0F);
            matrices.mulPose(Axis.YP.rotationDegrees(8.0F));
            matrices.scale(localScale, localScale, localScale);
            matrices.translate(0.0F, -1.5F, 0.0F);
            this.zombieRoot.render(matrices, vertices, light, overlay, tint);
            matrices.popPose();
         }
      }
   }

   public void renderSkeleton(PoseStack matrices, VertexConsumer vertices, int light, int overlay, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.002F) && !(t < 0.14F) && !(t > 0.84F)) {
         float emerge = Easing.EASE_OUT_CUBIC.apply(clamp01((t - 0.14F) / 0.22F));
         float sink = t >= 0.6F ? Easing.EASE_IN_CUBIC.apply(clamp01((t - 0.6F) / 0.2F)) : 0.0F;
         float visibleAmt = emerge * (1.0F - sink);
         float localAlpha = effectiveAlpha * visibleAmt;
         if (!(localAlpha <= 0.01F)) {
            float gyOffset = (1.0F - visibleAmt) * 14.0F;
            float localScale = 0.4F + 0.6F * visibleAmt;
            float reach = -96.0F + (float)Math.sin(t * 16.0F) * 10.0F;
            poseUndead(
               this.skeletonHead,
               this.skeletonBody,
               this.skeletonLeftArm,
               this.skeletonRightArm,
               this.skeletonLeftLeg,
               this.skeletonRightLeg,
               reach,
               10.0F,
               t * 7.5F,
               visibleAmt > 0.55F
            );
            int tint = ARGB.color(toByte(localAlpha), 255, 255, 255);
            matrices.pushPose();
            matrices.translate(GRAVES[1][0] / 16.0F, (24.0F + gyOffset) / 16.0F, GRAVES[1][1] / 16.0F);
            matrices.mulPose(Axis.YP.rotationDegrees(78.0F));
            matrices.scale(localScale, localScale, localScale);
            matrices.translate(0.0F, -1.5F, 0.0F);
            this.skeletonRoot.render(matrices, vertices, light, overlay, tint);
            matrices.popPose();
         }
      }
   }

   public void renderGraveVfx(PoseStack matrices, VertexConsumer vertices, float progress, float alpha) {
      float t = clamp01(progress);
      float effectiveAlpha = clamp01(alpha);
      if (!(effectiveAlpha <= 0.005F)) {
         Pose entry = matrices.last();
         float groundY = 1.49375F;
         float pitEnv = clamp01(t / 0.16F) * (t > 0.78F ? clamp01(1.0F - (t - 0.78F) / 0.22F) : 1.0F);
         if (pitEnv > 0.01F) {
            float pulse = 0.8F + 0.2F * (float)Math.sin(t * Math.PI * 10.0);
            int coreCol = ARGB.color(toByte(effectiveAlpha * pitEnv * 0.72F * pulse), 35, 130, 255);
            int outerCol = ARGB.color(0, 10, 45, 160);

            for (float[] grave : GRAVES) {
               emitFlatGroundRing(entry, vertices, grave[0] / 16.0F, groundY, grave[1] / 16.0F, 0.08F, 0.72F * pitEnv, t * 1.4F, 12, coreCol, outerCol);
            }
         }

         if (t >= 0.03F && t <= 0.38F) {
            float ct = (t - 0.03F) / 0.35F;
            float clodFade = 1.0F - Easing.EASE_IN_CUBIC.apply(ct);
            int clodCol = ARGB.color(toByte(effectiveAlpha * clodFade * 0.92F), 255, 255, 255);

            for (int g = 0; g < GRAVES.length; g++) {
               float gx = GRAVES[g][0] / 16.0F;
               float gz = GRAVES[g][1] / 16.0F;

               for (int k = 0; k < 5; k++) {
                  float angle = (float) (Math.PI * 2) * k / 5.0F + g * 1.1F;
                  float dist = 0.15F + 0.55F * ct;
                  float px = gx + (float)Math.cos(angle) * dist;
                  float py = groundY - (float)Math.sin(ct * Math.PI) * (0.48F + k % 2 * 0.2F);
                  float pz = gz + (float)Math.sin(angle) * dist;
                  emitDoubleSidedQuad(entry, vertices, px, py, pz, 0.045F, 0.5625F, 0.5625F, 0.9375F, 0.9375F, clodCol);
               }
            }
         }

         int wispCount = 18;

         for (int i = 0; i < wispCount; i++) {
            float[] grave = GRAVES[i % GRAVES.length];
            float seed = (float)i / wispCount;
            float cycle = (t * 1.55F + seed * 3.4F) % 1.0F;
            float life = (float)Math.sin(cycle * Math.PI);
            float angle = seed * (float) (Math.PI * 2) + cycle * 2.5F;
            float r = 0.22F + 0.4F * life;
            float wx = grave[0] / 16.0F + (float)Math.cos(angle) * r;
            float wy = groundY - cycle * 1.85F;
            float wz = grave[1] / 16.0F + (float)Math.sin(angle) * r;
            float size = 0.06F + 0.05F * life;
            int wispCol = ARGB.color(toByte(effectiveAlpha * life * 0.78F), 110, 195, 255);
            emitDoubleSidedQuad(entry, vertices, wx, wy, wz, size, 0.03125F, 0.53125F, 0.46875F, 0.96875F, wispCol);
         }
      }
   }

   private static void poseUndead(
      ModelPart head,
      ModelPart body,
      ModelPart leftArm,
      ModelPart rightArm,
      ModelPart leftLeg,
      ModelPart rightLeg,
      float armPitchDeg,
      float bodyPitchDeg,
      float walkPhase,
      boolean showLegs
   ) {
      head.resetPose();
      body.resetPose();
      leftArm.resetPose();
      rightArm.resetPose();
      leftLeg.resetPose();
      rightLeg.resetPose();
      leftLeg.visible = showLegs;
      rightLeg.visible = showLegs;
      head.setPos(0.0F, 0.0F, 0.0F);
      head.setRotation((bodyPitchDeg - 6.0F) * (float) (Math.PI / 180.0), (float)Math.sin(walkPhase * 0.5F) * 0.14F, 0.0F);
      body.setPos(0.0F, 0.0F, 0.0F);
      body.setRotation(bodyPitchDeg * (float) (Math.PI / 180.0), 0.0F, 0.0F);
      float armSwing = (float)Math.sin(walkPhase) * 0.12F;
      leftArm.setPos(5.0F, 2.0F, 0.0F);
      leftArm.setRotation(armPitchDeg * (float) (Math.PI / 180.0) + armSwing, 0.1F, -0.08F);
      rightArm.setPos(-5.0F, 2.0F, 0.0F);
      rightArm.setRotation(armPitchDeg * (float) (Math.PI / 180.0) - armSwing, -0.1F, 0.08F);
      float legSwing = (float)Math.sin(walkPhase) * 0.4F;
      leftLeg.setPos(1.9F, 12.0F, 0.0F);
      leftLeg.setRotation(legSwing, 0.0F, -0.05F);
      rightLeg.setPos(-1.9F, 12.0F, 0.0F);
      rightLeg.setRotation(-legSwing, 0.0F, 0.05F);
   }

   private static void emitFlatGroundRing(
      Pose entry, VertexConsumer vertices, float cx, float y, float cz, float innerR, float outerR, float rot, int segments, int cInner, int cOuter
   ) {
      Vector3f up = new Vector3f(0.0F, 1.0F, 0.0F);
      Vector3f down = new Vector3f(0.0F, -1.0F, 0.0F);
      float step = (float) (Math.PI * 2) / segments;

      for (int i = 0; i < segments; i++) {
         float a0 = rot + i * step;
         float a1 = rot + (i + 1) * step;
         float c0 = (float)Math.cos(a0);
         float s0 = (float)Math.sin(a0);
         float c1 = (float)Math.cos(a1);
         float s1 = (float)Math.sin(a1);
         Vector3f p0 = new Vector3f(cx + c0 * innerR, y, cz + s0 * innerR);
         Vector3f p1 = new Vector3f(cx + c0 * outerR, y, cz + s0 * outerR);
         Vector3f p2 = new Vector3f(cx + c1 * outerR, y, cz + s1 * outerR);
         Vector3f p3 = new Vector3f(cx + c1 * innerR, y, cz + s1 * innerR);
         emitQuad(entry, vertices, p0, p1, p2, p3, up, 0.03125F, 0.53125F, 0.46875F, 0.96875F, cInner, cOuter, cOuter, cInner);
         emitQuad(entry, vertices, p3, p2, p1, p0, down, 0.03125F, 0.53125F, 0.46875F, 0.96875F, cInner, cOuter, cOuter, cInner);
      }
   }

   private static void emitDoubleSidedQuad(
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
