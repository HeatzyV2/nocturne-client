package dev.nocturne.client.knife;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class BedrockKnifeModel {
   private static final Map<KnifeType, BedrockKnifeModel> CACHE = new EnumMap<>(KnifeType.class);
   private final Identifier textureId;
   private final List<BedrockKnifeModel.Bone> rootBones;
   private final Map<String, BedrockKnifeModel.AnimClip> clips;
   private final float idleViewX;
   private final float idleViewY;
   private final float idleViewZ;

   private BedrockKnifeModel(
      Identifier textureId,
      List<BedrockKnifeModel.Bone> rootBones,
      Map<String, BedrockKnifeModel.AnimClip> clips,
      float idleViewX,
      float idleViewY,
      float idleViewZ
   ) {
      this.textureId = textureId;
      this.rootBones = rootBones;
      this.clips = clips;
      this.idleViewX = idleViewX;
      this.idleViewY = idleViewY;
      this.idleViewZ = idleViewZ;
   }

   public static BedrockKnifeModel get(KnifeType type) {
      return CACHE.computeIfAbsent(type, BedrockKnifeModel::load);
   }

   public static void clearCache() {
      CACHE.clear();
   }

   public float getClipLength(String name) {
      BedrockKnifeModel.AnimClip c = this.clips.get(name);
      return c != null ? c.length : 1.0F;
   }

   public boolean hasClip(String name) {
      return this.clips.containsKey(name);
   }

   public void renderFirstPersonRig(
      AbstractClientPlayer player, PoseStack matrices, SubmitNodeCollector queue, int light, String animName, float animTimeSec, float breathingTimeSec
   ) {
      if (!this.rootBones.isEmpty()) {
         BedrockKnifeModel.AnimClip activeClip = this.clips.get(animName);
         BedrockKnifeModel.AnimClip restClip = this.clips.get("draw");
         BedrockKnifeModel.AnimClip idleClip = this.clips.get("idle");
         boolean isIdle = "idle".equals(animName) || activeClip == null;
         RenderType knifeLayer = RenderTypes.entityCutoutNoCull(this.textureId);
         Identifier skinTex = player.getSkin().body().texturePath();
         RenderType skinLayer = RenderTypes.entityTranslucent(skinTex);
         matrices.pushPose();
         boolean leftHand = player != null && player.getMainArm() == HumanoidArm.LEFT;
         boolean slimSkin = player != null && player.getSkin().model() == PlayerModelType.SLIM;
         if (leftHand) {
            matrices.scale(-1.0F, 1.0F, 1.0F);
         }

         matrices.translate(this.idleViewX / 16.0F, -this.idleViewY / 16.0F, -this.idleViewZ / 16.0F);
         boolean isInspect = "inspect".equals(animName) && activeClip != null;
         float blendToRest = 0.0F;
         float inspectArmWeight = 0.0F;
         if (!isIdle && activeClip != null) {
            float clipLen = Math.max(0.25F, activeClip.length);
            if (isInspect) {
               float blendOutDur = Math.min(0.3F, clipLen * 0.12F);
               float blendInDur = Math.min(0.12F, clipLen * 0.05F);
               float rawOut = Math.max(0.0F, Math.min(1.0F, (animTimeSec - (clipLen - blendOutDur)) / blendOutDur));
               blendToRest = rawOut * rawOut * rawOut * (rawOut * (rawOut * 6.0F - 15.0F) + 10.0F);
               float rawIn = Math.max(0.0F, Math.min(1.0F, animTimeSec / blendInDur));
               float smoothIn = rawIn * rawIn * rawIn * (rawIn * (rawIn * 6.0F - 15.0F) + 10.0F);
               inspectArmWeight = smoothIn * (1.0F - blendToRest);
            } else {
               float blendOutDur = Math.min(0.14F, clipLen * 0.2F);
               float rawOut = Math.max(0.0F, Math.min(1.0F, (animTimeSec - (clipLen - blendOutDur)) / blendOutDur));
               blendToRest = rawOut * rawOut * (3.0F - 2.0F * rawOut);
            }
         }

         float restTime = restClip != null ? restClip.length : 0.0F;

         for (BedrockKnifeModel.Bone root : this.rootBones) {
            this.renderBone(
               root,
               matrices,
               queue,
               knifeLayer,
               skinLayer,
               light,
               isIdle ? restClip : activeClip,
               isIdle ? restTime : animTimeSec,
               isIdle ? idleClip : null,
               breathingTimeSec,
               restClip,
               restTime,
               idleClip,
               blendToRest,
               inspectArmWeight,
               leftHand,
               slimSkin
            );
         }

         matrices.popPose();
      }
   }

   private void renderBone(
      BedrockKnifeModel.Bone bone,
      PoseStack matrices,
      SubmitNodeCollector queue,
      RenderType knifeLayer,
      RenderType skinLayer,
      int light,
      BedrockKnifeModel.AnimClip primaryClip,
      float primaryTime,
      BedrockKnifeModel.AnimClip overlayIdleClip,
      float idleTime,
      BedrockKnifeModel.AnimClip restClip,
      float restTime,
      BedrockKnifeModel.AnimClip restIdleClip,
      float blendToRest,
      float inspectArmWeight,
      boolean leftHand,
      boolean slimSkin
   ) {
      matrices.pushPose();
      float px = -bone.pivotX / 16.0F;
      float py = bone.pivotY / 16.0F;
      float pz = bone.pivotZ / 16.0F;
      float aPosX = 0.0F;
      float aPosY = 0.0F;
      float aPosZ = 0.0F;
      float aRotX = 0.0F;
      float aRotY = 0.0F;
      float aRotZ = 0.0F;
      float aScaleX = 1.0F;
      float aScaleY = 1.0F;
      float aScaleZ = 1.0F;
      if (primaryClip != null) {
         BedrockKnifeModel.BoneAnim ba = primaryClip.bones.get(bone.name);
         if (ba != null) {
            if (ba.pos != null) {
               float[] v = ba.pos.sample(primaryTime);
               aPosX += -v[0] / 16.0F;
               aPosY += v[1] / 16.0F;
               aPosZ += v[2] / 16.0F;
            }

            if (ba.rot != null) {
               float[] r = ba.rot.sample(primaryTime);
               aRotX += r[0];
               aRotY += r[1];
               aRotZ += r[2];
            }

            if (ba.scale != null) {
               float[] sc = ba.scale.sample(primaryTime);
               aScaleX *= sc[0];
               aScaleY *= sc[1];
               aScaleZ *= sc[2];
            }
         }
      }

      if (overlayIdleClip != null) {
         BedrockKnifeModel.BoneAnim ia = overlayIdleClip.bones.get(bone.name);
         if (ia != null) {
            float tLoop = overlayIdleClip.length > 0.05F ? idleTime % overlayIdleClip.length : 0.0F;
            if (ia.pos != null) {
               float[] v = ia.pos.sample(tLoop);
               aPosX += -v[0] / 16.0F;
               aPosY += v[1] / 16.0F;
               aPosZ += v[2] / 16.0F;
            }

            if (ia.rot != null) {
               float[] r = ia.rot.sample(tLoop);
               aRotX += r[0];
               aRotY += r[1];
               aRotZ += r[2];
            }

            if (ia.scale != null) {
               float[] sc = ia.scale.sample(tLoop);
               aScaleX *= sc[0];
               aScaleY *= sc[1];
               aScaleZ *= sc[2];
            }
         }
      }

      Quaternionf finalRot = eulerToQuat(bone.rotX + aRotX, bone.rotY + aRotY, bone.rotZ + aRotZ);
      if (blendToRest > 1.0E-4F) {
         float rPosX = 0.0F;
         float rPosY = 0.0F;
         float rPosZ = 0.0F;
         float rRotX = 0.0F;
         float rRotY = 0.0F;
         float rRotZ = 0.0F;
         float rScaleX = 1.0F;
         float rScaleY = 1.0F;
         float rScaleZ = 1.0F;
         if (restClip != null) {
            BedrockKnifeModel.BoneAnim ra = restClip.bones.get(bone.name);
            if (ra != null) {
               if (ra.pos != null) {
                  float[] v = ra.pos.sample(restTime);
                  rPosX += -v[0] / 16.0F;
                  rPosY += v[1] / 16.0F;
                  rPosZ += v[2] / 16.0F;
               }

               if (ra.rot != null) {
                  float[] r = ra.rot.sample(restTime);
                  rRotX += r[0];
                  rRotY += r[1];
                  rRotZ += r[2];
               }

               if (ra.scale != null) {
                  float[] sc = ra.scale.sample(restTime);
                  rScaleX *= sc[0];
                  rScaleY *= sc[1];
                  rScaleZ *= sc[2];
               }
            }
         }

         if (restIdleClip != null) {
            BedrockKnifeModel.BoneAnim ria = restIdleClip.bones.get(bone.name);
            if (ria != null) {
               float tLoop = restIdleClip.length > 0.05F ? idleTime % restIdleClip.length : 0.0F;
               if (ria.pos != null) {
                  float[] v = ria.pos.sample(tLoop);
                  rPosX += -v[0] / 16.0F;
                  rPosY += v[1] / 16.0F;
                  rPosZ += v[2] / 16.0F;
               }

               if (ria.rot != null) {
                  float[] r = ria.rot.sample(tLoop);
                  rRotX += r[0];
                  rRotY += r[1];
                  rRotZ += r[2];
               }

               if (ria.scale != null) {
                  float[] sc = ria.scale.sample(tLoop);
                  rScaleX *= sc[0];
                  rScaleY *= sc[1];
                  rScaleZ *= sc[2];
               }
            }
         }

         float k = blendToRest;
         aPosX += (rPosX - aPosX) * k;
         aPosY += (rPosY - aPosY) * k;
         aPosZ += (rPosZ - aPosZ) * k;
         Quaternionf restRot = eulerToQuat(bone.rotX + rRotX, bone.rotY + rRotY, bone.rotZ + rRotZ);
         finalRot.slerp(restRot, k);
         aScaleX += (rScaleX - aScaleX) * k;
         aScaleY += (rScaleY - aScaleY) * k;
         aScaleZ += (rScaleZ - aScaleZ) * k;
      }

      matrices.translate(aPosX, aPosY, aPosZ);
      matrices.translate(px, py, pz);
      matrices.mulPose(finalRot);
      if (Math.abs(aScaleX - 1.0F) > 0.001F || Math.abs(aScaleY - 1.0F) > 0.001F || Math.abs(aScaleZ - 1.0F) > 0.001F) {
         matrices.scale(aScaleX, aScaleY, aScaleZ);
      }

      matrices.translate(-px, -py, -pz);
      if ("righthand_pos".equals(bone.name)) {
         renderSkinnedArm(matrices, queue, skinLayer, light, !leftHand, inspectArmWeight, leftHand, slimSkin);
      }

      if (bone.verts != null && bone.triCount > 0) {
         float[] verts = bone.verts;
         float[] norms = bone.norms;
         float[] uvs = bone.uvs;
         int tris = bone.triCount;
         boolean flipWinding = leftHand;
         queue.submitCustomGeometry(
            matrices,
            knifeLayer,
            (entry, vc) -> {
               Matrix4f pm = entry.pose();

               for (int t = 0; t < tris; t++) {
                  int vi = t * 9;
                  int ui = t * 6;
                  float x0 = verts[vi];
                  float y0 = verts[vi + 1];
                  float z0 = verts[vi + 2];
                  float x1 = verts[vi + 3];
                  float y1 = verts[vi + 4];
                  float z1 = verts[vi + 5];
                  float x2 = verts[vi + 6];
                  float y2 = verts[vi + 7];
                  float z2 = verts[vi + 8];
                  float nx0 = norms[vi];
                  float ny0 = norms[vi + 1];
                  float nz0 = norms[vi + 2];
                  float nx1 = norms[vi + 3];
                  float ny1 = norms[vi + 4];
                  float nz1 = norms[vi + 5];
                  float nx2 = norms[vi + 6];
                  float ny2 = norms[vi + 7];
                  float nz2 = norms[vi + 8];
                  float u0 = uvs[ui];
                  float v0 = uvs[ui + 1];
                  float u1 = uvs[ui + 2];
                  float v1 = uvs[ui + 3];
                  float u2 = uvs[ui + 4];
                  float v2 = uvs[ui + 5];
                  if (flipWinding) {
                     vc.addVertex(pm, x0, y0, z0)
                        .setColor(255, 255, 255, 255)
                        .setUv(u0, v0)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx0, ny0, nz0);
                     vc.addVertex(pm, x1, y1, z1)
                        .setColor(255, 255, 255, 255)
                        .setUv(u1, v1)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx1, ny1, nz1);
                     vc.addVertex(pm, x2, y2, z2)
                        .setColor(255, 255, 255, 255)
                        .setUv(u2, v2)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx2, ny2, nz2);
                     vc.addVertex(pm, x2, y2, z2)
                        .setColor(255, 255, 255, 255)
                        .setUv(u2, v2)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx2, ny2, nz2);
                  } else {
                     vc.addVertex(pm, x0, y0, z0)
                        .setColor(255, 255, 255, 255)
                        .setUv(u0, v0)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx0, ny0, nz0);
                     vc.addVertex(pm, x2, y2, z2)
                        .setColor(255, 255, 255, 255)
                        .setUv(u2, v2)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx2, ny2, nz2);
                     vc.addVertex(pm, x1, y1, z1)
                        .setColor(255, 255, 255, 255)
                        .setUv(u1, v1)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx1, ny1, nz1);
                     vc.addVertex(pm, x1, y1, z1)
                        .setColor(255, 255, 255, 255)
                        .setUv(u1, v1)
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(light)
                        .setNormal(entry, nx1, ny1, nz1);
                  }
               }
            }
         );
      }

      for (BedrockKnifeModel.Bone child : bone.children) {
         this.renderBone(
            child,
            matrices,
            queue,
            knifeLayer,
            skinLayer,
            light,
            primaryClip,
            primaryTime,
            overlayIdleClip,
            idleTime,
            restClip,
            restTime,
            restIdleClip,
            blendToRest,
            inspectArmWeight,
            leftHand,
            slimSkin
         );
      }

      matrices.popPose();
   }

   private static Quaternionf eulerToQuat(float rxDeg, float ryDeg, float rzDeg) {
      Quaternionf q = new Quaternionf();
      if (Math.abs(rzDeg) > 1.0E-4F) {
         q.mul(Axis.ZP.rotationDegrees(rzDeg));
      }

      if (Math.abs(ryDeg) > 1.0E-4F) {
         q.mul(Axis.YP.rotationDegrees(-ryDeg));
      }

      if (Math.abs(rxDeg) > 1.0E-4F) {
         q.mul(Axis.XP.rotationDegrees(-rxDeg));
      }

      return q;
   }

   private static void renderSkinnedArm(
      PoseStack matrices,
      SubmitNodeCollector queue,
      RenderType skinLayer,
      int light,
      boolean useRightArmUv,
      float inspectArmWeight,
      boolean mirroredX,
      boolean slimSkin
   ) {
      float inspectShiftX = -0.090625F * inspectArmWeight;
      float x0 = -0.4375F + inspectShiftX;
      float x1 = -0.25F + inspectShiftX;
      float y0 = 0.5F;
      float y1 = 1.25F;
      float z0 = -0.125F;
      float z1 = 0.125F;
      float uBase = useRightArmUv ? 40.0F : 32.0F;
      float vBase = useRightArmUv ? 16.0F : 48.0F;
      float uSleeve = useRightArmUv ? 40.0F : 48.0F;
      float vSleeve = useRightArmUv ? 32.0F : 48.0F;
      float uvArmW = slimSkin ? 3.0F : 4.0F;
      queue.submitCustomGeometry(matrices, skinLayer, (entry, vc) -> {
         drawSkinArmBox(entry, vc, x0, 0.5F, -0.125F, x1, 1.25F, 0.125F, uBase, vBase, uvArmW, light, mirroredX);
         float pad = 0.015625F;
         drawSkinArmBox(entry, vc, x0 - pad, 0.5F - pad, -0.125F - pad, x1 + pad, 1.25F + pad, 0.125F + pad, uSleeve, vSleeve, uvArmW, light, mirroredX);
      });
   }

   private static void drawSkinArmBox(
      Pose entry,
      VertexConsumer vc,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float u0Px,
      float v0Px,
      float armW,
      int light,
      boolean flipWinding
   ) {
      Matrix4f pm = entry.pose();
      float s = 0.015625F;
      emitQuad(
         pm,
         entry,
         vc,
         x0,
         y0,
         z1,
         x1,
         y0,
         z1,
         x1,
         y1,
         z1,
         x0,
         y1,
         z1,
         (u0Px + 4.0F) * s,
         (v0Px + 4.0F) * s,
         (u0Px + 4.0F + armW) * s,
         (v0Px + 16.0F) * s,
         0.0F,
         0.0F,
         1.0F,
         light,
         flipWinding
      );
      emitQuad(
         pm,
         entry,
         vc,
         x1,
         y0,
         z0,
         x0,
         y0,
         z0,
         x0,
         y1,
         z0,
         x1,
         y1,
         z0,
         (u0Px + 8.0F + armW) * s,
         (v0Px + 4.0F) * s,
         (u0Px + 8.0F + armW * 2.0F) * s,
         (v0Px + 16.0F) * s,
         0.0F,
         0.0F,
         -1.0F,
         light,
         flipWinding
      );
      emitQuad(
         pm,
         entry,
         vc,
         x1,
         y0,
         z1,
         x1,
         y0,
         z0,
         x1,
         y1,
         z0,
         x1,
         y1,
         z1,
         (u0Px + 4.0F + armW) * s,
         (v0Px + 4.0F) * s,
         (u0Px + 8.0F + armW) * s,
         (v0Px + 16.0F) * s,
         1.0F,
         0.0F,
         0.0F,
         light,
         flipWinding
      );
      emitQuad(
         pm,
         entry,
         vc,
         x0,
         y0,
         z0,
         x0,
         y0,
         z1,
         x0,
         y1,
         z1,
         x0,
         y1,
         z0,
         u0Px * s,
         (v0Px + 4.0F) * s,
         (u0Px + 4.0F) * s,
         (v0Px + 16.0F) * s,
         -1.0F,
         0.0F,
         0.0F,
         light,
         flipWinding
      );
      emitQuad(
         pm,
         entry,
         vc,
         x0,
         y1,
         z1,
         x1,
         y1,
         z1,
         x1,
         y1,
         z0,
         x0,
         y1,
         z0,
         (u0Px + 4.0F + armW) * s,
         (v0Px + 4.0F) * s,
         (u0Px + 4.0F + armW * 2.0F) * s,
         v0Px * s,
         0.0F,
         1.0F,
         0.0F,
         light,
         flipWinding
      );
      emitQuad(
         pm,
         entry,
         vc,
         x0,
         y0,
         z0,
         x1,
         y0,
         z0,
         x1,
         y0,
         z1,
         x0,
         y0,
         z1,
         (u0Px + 4.0F) * s,
         (v0Px + 4.0F) * s,
         (u0Px + 4.0F + armW) * s,
         v0Px * s,
         0.0F,
         -1.0F,
         0.0F,
         light,
         flipWinding
      );
   }

   private static void emitQuad(
      Matrix4f pm,
      Pose entry,
      VertexConsumer vc,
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
      float u0,
      float v0,
      float u1,
      float v1,
      float nx,
      float ny,
      float nz,
      int light,
      boolean flipWinding
   ) {
      if (flipWinding) {
         vc.addVertex(pm, x0, y0, z0)
            .setColor(255, 255, 255, 255)
            .setUv(u0, v0)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x3, y3, z3)
            .setColor(255, 255, 255, 255)
            .setUv(u0, v1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x2, y2, z2)
            .setColor(255, 255, 255, 255)
            .setUv(u1, v1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x1, y1, z1)
            .setColor(255, 255, 255, 255)
            .setUv(u1, v0)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
      } else {
         vc.addVertex(pm, x0, y0, z0)
            .setColor(255, 255, 255, 255)
            .setUv(u0, v0)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x1, y1, z1)
            .setColor(255, 255, 255, 255)
            .setUv(u1, v0)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x2, y2, z2)
            .setColor(255, 255, 255, 255)
            .setUv(u1, v1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
         vc.addVertex(pm, x3, y3, z3)
            .setColor(255, 255, 255, 255)
            .setUv(u0, v1)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light)
            .setNormal(entry, nx, ny, nz);
      }
   }

   private static BedrockKnifeModel load(KnifeType type) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.getResourceManager() != null) {
         List<BedrockKnifeModel.Bone> roots = new ArrayList<>();
         Map<String, BedrockKnifeModel.Bone> byName = new HashMap<>();
         float idleX = 3.4563F;
         float idleY = 3.4656F;
         float idleZ = -1.5F;

         try {
            Optional<Resource> res = mc.getResourceManager().getResource(type.getGeoId());
            if (res.isPresent()) {
               try (InputStreamReader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
                  JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
                  JsonArray geos = root.getAsJsonArray("minecraft:geometry");
                  if (geos != null && !geos.isEmpty()) {
                     JsonObject g0 = geos.get(0).getAsJsonObject();
                     JsonObject desc = g0.getAsJsonObject("description");
                     float texW = desc != null && desc.has("texture_width") ? desc.get("texture_width").getAsFloat() : 512.0F;
                     float texH = desc != null && desc.has("texture_height") ? desc.get("texture_height").getAsFloat() : 512.0F;
                     JsonArray bonesArr = g0.getAsJsonArray("bones");
                     if (bonesArr != null) {
                        List<String[]> parentLinks = new ArrayList<>();

                        for (JsonElement el : bonesArr) {
                           JsonObject bo = el.getAsJsonObject();
                           String name = bo.get("name").getAsString();
                           float[] piv = readVec3(bo.get("pivot"), 0.0F, 0.0F, 0.0F);
                           float[] rot = readVec3(bo.get("rotation"), 0.0F, 0.0F, 0.0F);
                           if ("idle_view".equals(name)) {
                              idleX = piv[0];
                              idleY = piv[1];
                              idleZ = piv[2];
                           } else {
                              String lower = name.toLowerCase();
                              if (!lower.equals("camera")
                                 && !lower.endsWith("_view")
                                 && !lower.equals("view")
                                 && !lower.equals("positioning")
                                 && !lower.equals("ground")
                                 && !lower.equals("thirdperson_hand")
                                 && !lower.equals("fixed")) {
                                 BedrockKnifeModel.Bone bone = new BedrockKnifeModel.Bone(name, piv[0], piv[1], piv[2], rot[0], rot[1], rot[2]);
                                 if (bo.has("poly_mesh")) {
                                    parsePolyMesh(bone, bo.getAsJsonObject("poly_mesh"), texW, texH);
                                 }

                                 byName.put(name, bone);
                                 String parent = bo.has("parent") ? bo.get("parent").getAsString() : null;
                                 parentLinks.add(new String[]{name, parent});
                              }
                           }
                        }

                        for (String[] link : parentLinks) {
                           BedrockKnifeModel.Bone b = byName.get(link[0]);
                           BedrockKnifeModel.Bone p = link[1] != null ? byName.get(link[1]) : null;
                           if (p != null) {
                              p.children.add(b);
                           } else {
                              roots.add(b);
                           }
                        }
                     }
                  }
               }
            }
         } catch (Throwable var28) {
         }

         Map<String, BedrockKnifeModel.AnimClip> clips = loadAnimations(mc, type.getAnimId());
         return new BedrockKnifeModel(type.getTextureId(), roots, clips, idleX, idleY, idleZ);
      } else {
         return new BedrockKnifeModel(type.getTextureId(), List.of(), Map.of(), 3.45F, 3.3F, -2.0F);
      }
   }

   private static void parsePolyMesh(BedrockKnifeModel.Bone bone, JsonObject pm, float texW, float texH) {
      boolean normUv = pm.has("normalized_uvs") && pm.get("normalized_uvs").getAsBoolean();
      JsonArray posArr = pm.getAsJsonArray("positions");
      JsonArray normArr = pm.getAsJsonArray("normals");
      JsonArray uvArr = pm.getAsJsonArray("uvs");
      JsonArray polyArr = pm.getAsJsonArray("polys");
      if (posArr != null && polyArr != null) {
         int nPos = posArr.size();
         float[] px = new float[nPos];
         float[] py = new float[nPos];
         float[] pz = new float[nPos];

         for (int i = 0; i < nPos; i++) {
            JsonArray p = posArr.get(i).getAsJsonArray();
            px[i] = -p.get(0).getAsFloat() / 16.0F;
            py[i] = p.get(1).getAsFloat() / 16.0F;
            pz[i] = p.get(2).getAsFloat() / 16.0F;
         }

         int nNorm = normArr != null ? normArr.size() : 0;
         float[] nx = new float[Math.max(1, nNorm)];
         float[] ny = new float[Math.max(1, nNorm)];
         float[] nz = new float[Math.max(1, nNorm)];
         ny[0] = 1.0F;

         for (int i = 0; i < nNorm; i++) {
            JsonArray n = normArr.get(i).getAsJsonArray();
            nx[i] = -n.get(0).getAsFloat();
            ny[i] = n.get(1).getAsFloat();
            nz[i] = n.get(2).getAsFloat();
         }

         int nUv = uvArr != null ? uvArr.size() : 0;
         float[] uu = new float[Math.max(1, nUv)];
         float[] vv = new float[Math.max(1, nUv)];

         for (int i = 0; i < nUv; i++) {
            JsonArray u = uvArr.get(i).getAsJsonArray();
            float uVal = u.get(0).getAsFloat();
            float vVal = u.get(1).getAsFloat();
            uu[i] = normUv ? uVal : uVal / texW;
            vv[i] = normUv ? 1.0F - vVal : 1.0F - vVal / texH;
         }

         int triCap = 0;

         for (JsonElement pe : polyArr) {
            int sz = pe.getAsJsonArray().size();
            if (sz >= 3) {
               triCap += sz - 2;
            }
         }

         float[] verts = new float[triCap * 9];
         float[] norms = new float[triCap * 9];
         float[] uvs = new float[triCap * 6];
         int ti = 0;

         for (JsonElement pe : polyArr) {
            JsonArray face = pe.getAsJsonArray();
            int fsz = face.size();
            if (fsz >= 3) {
               for (int k = 1; k < fsz - 1; k++) {
                  JsonArray f0 = face.get(0).getAsJsonArray();
                  JsonArray f1 = face.get(k).getAsJsonArray();
                  JsonArray f2 = face.get(k + 1).getAsJsonArray();
                  int p0 = clampIdx(f0.get(0).getAsInt(), nPos);
                  int p1 = clampIdx(f1.get(0).getAsInt(), nPos);
                  int p2 = clampIdx(f2.get(0).getAsInt(), nPos);
                  int n0 = nNorm > 0 ? clampIdx(f0.get(1).getAsInt(), nNorm) : 0;
                  int n1 = nNorm > 0 ? clampIdx(f1.get(1).getAsInt(), nNorm) : 0;
                  int n2 = nNorm > 0 ? clampIdx(f2.get(1).getAsInt(), nNorm) : 0;
                  int u0 = nUv > 0 ? clampIdx(f0.get(2).getAsInt(), nUv) : 0;
                  int u1 = nUv > 0 ? clampIdx(f1.get(2).getAsInt(), nUv) : 0;
                  int u2 = nUv > 0 ? clampIdx(f2.get(2).getAsInt(), nUv) : 0;
                  int vi = ti * 9;
                  int ui = ti * 6;
                  verts[vi] = px[p0];
                  verts[vi + 1] = py[p0];
                  verts[vi + 2] = pz[p0];
                  verts[vi + 3] = px[p1];
                  verts[vi + 4] = py[p1];
                  verts[vi + 5] = pz[p1];
                  verts[vi + 6] = px[p2];
                  verts[vi + 7] = py[p2];
                  verts[vi + 8] = pz[p2];
                  norms[vi] = nx[n0];
                  norms[vi + 1] = ny[n0];
                  norms[vi + 2] = nz[n0];
                  norms[vi + 3] = nx[n1];
                  norms[vi + 4] = ny[n1];
                  norms[vi + 5] = nz[n1];
                  norms[vi + 6] = nx[n2];
                  norms[vi + 7] = ny[n2];
                  norms[vi + 8] = nz[n2];
                  uvs[ui] = uu[u0];
                  uvs[ui + 1] = vv[u0];
                  uvs[ui + 2] = uu[u1];
                  uvs[ui + 3] = vv[u1];
                  uvs[ui + 4] = uu[u2];
                  uvs[ui + 5] = vv[u2];
                  ti++;
               }
            }
         }

         bone.verts = verts;
         bone.norms = norms;
         bone.uvs = uvs;
         bone.triCount = ti;
      }
   }

   private static Map<String, BedrockKnifeModel.AnimClip> loadAnimations(Minecraft mc, Identifier animId) {
      Map<String, BedrockKnifeModel.AnimClip> map = new HashMap<>();

      try {
         Optional<Resource> res = mc.getResourceManager().getResource(animId);
         if (res.isEmpty()) {
            return map;
         }

         try (InputStreamReader r = new InputStreamReader(res.get().open(), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(r).getAsJsonObject();
            JsonObject anims = root.getAsJsonObject("animations");
            if (anims != null) {
               for (Entry<String, JsonElement> e : anims.entrySet()) {
                  JsonObject ao = e.getValue().getAsJsonObject();
                  float len = ao.has("animation_length") ? ao.get("animation_length").getAsFloat() : 0.0F;
                  Map<String, BedrockKnifeModel.BoneAnim> bmap = new HashMap<>();
                  float maxKeyT = 0.0F;
                  if (ao.has("bones") && ao.get("bones").isJsonObject()) {
                     for (Entry<String, JsonElement> be : ao.getAsJsonObject("bones").entrySet()) {
                        if (be.getValue().isJsonObject()) {
                           JsonObject bo = be.getValue().getAsJsonObject();
                           BedrockKnifeModel.Channel pos = bo.has("position") ? parseChannel(bo.get("position")) : null;
                           BedrockKnifeModel.Channel rot = bo.has("rotation") ? parseChannel(bo.get("rotation")) : null;
                           BedrockKnifeModel.Channel scale = bo.has("scale") ? parseChannel(bo.get("scale")) : null;
                           if (pos != null) {
                              maxKeyT = Math.max(maxKeyT, pos.maxTime());
                           }

                           if (rot != null) {
                              maxKeyT = Math.max(maxKeyT, rot.maxTime());
                           }

                           if (scale != null) {
                              maxKeyT = Math.max(maxKeyT, scale.maxTime());
                           }

                           if (pos != null || rot != null || scale != null) {
                              bmap.put(be.getKey(), new BedrockKnifeModel.BoneAnim(pos, rot, scale));
                           }
                        }
                     }
                  }

                  if (len <= 0.01F) {
                     len = Math.max(0.1F, maxKeyT);
                  }

                  map.put(e.getKey(), new BedrockKnifeModel.AnimClip(len, bmap));
               }

               return map;
            } else {
               return map;
            }
         }
      } catch (Throwable var21) {
         return map;
      }
   }

   private static BedrockKnifeModel.Channel parseChannel(JsonElement el) {
      TreeMap<Float, float[]> keys = new TreeMap<>();
      if (el.isJsonArray()) {
         keys.put(0.0F, readVec3(el, 0.0F, 0.0F, 0.0F));
      } else if (el.isJsonObject()) {
         for (Entry<String, JsonElement> e : el.getAsJsonObject().entrySet()) {
            try {
               float t = Float.parseFloat(e.getKey());
               JsonElement val = e.getValue();
               if (val.isJsonObject() && val.getAsJsonObject().has("post")) {
                  val = val.getAsJsonObject().get("post");
               }

               keys.put(t, readVec3(val, 0.0F, 0.0F, 0.0F));
            } catch (NumberFormatException var7) {
            }
         }
      }

      if (keys.isEmpty()) {
         return null;
      }

      float[] times = new float[keys.size()];
      float[][] vals = new float[keys.size()][];
      int i = 0;

      for (Entry<Float, float[]> e : keys.entrySet()) {
         times[i] = e.getKey();
         vals[i] = e.getValue();
         i++;
      }

      return new BedrockKnifeModel.Channel(times, vals);
   }

   private static float[] readVec3(JsonElement el, float dx, float dy, float dz) {
      if (el != null && el.isJsonArray()) {
         JsonArray a = el.getAsJsonArray();
         if (a.size() >= 3) {
            return new float[]{safeFloat(a.get(0), dx), safeFloat(a.get(1), dy), safeFloat(a.get(2), dz)};
         }
      }

      return new float[]{dx, dy, dz};
   }

   private static float safeFloat(JsonElement e, float def) {
      try {
         return e.getAsFloat();
      } catch (Throwable t) {
         return def;
      }
   }

   private static int clampIdx(int idx, int len) {
      return Math.max(0, Math.min(len - 1, idx));
   }

   private record AnimClip(float length, Map<String, BedrockKnifeModel.BoneAnim> bones) {
   }

   private static final class Bone {
      final String name;
      final float pivotX;
      final float pivotY;
      final float pivotZ;
      final float rotX;
      final float rotY;
      final float rotZ;
      final List<BedrockKnifeModel.Bone> children = new ArrayList<>();
      float[] verts;
      float[] norms;
      float[] uvs;
      int triCount;

      Bone(String name, float px, float py, float pz, float rx, float ry, float rz) {
         this.name = name;
         this.pivotX = px;
         this.pivotY = py;
         this.pivotZ = pz;
         this.rotX = rx;
         this.rotY = ry;
         this.rotZ = rz;
      }
   }

   private record BoneAnim(BedrockKnifeModel.Channel pos, BedrockKnifeModel.Channel rot, BedrockKnifeModel.Channel scale) {
   }

   private static final class Channel {
      final float[] times;
      final float[][] vals;

      Channel(float[] times, float[][] vals) {
         this.times = times;
         this.vals = vals;
      }

      float maxTime() {
         return this.times.length > 0 ? this.times[this.times.length - 1] : 0.0F;
      }

      float[] sample(float t) {
         if (this.times.length != 1 && !(t <= this.times[0])) {
            int last = this.times.length - 1;
            if (t >= this.times[last]) {
               return this.vals[last];
            }

            int lo = 0;
            int hi = last;

            while (lo + 1 < hi) {
               int mid = lo + hi >>> 1;
               if (this.times[mid] <= t) {
                  lo = mid;
               } else {
                  hi = mid;
               }
            }

            float span = Math.max(1.0E-4F, this.times[hi] - this.times[lo]);
            float f = (t - this.times[lo]) / span;
            float[] a = this.vals[lo];
            float[] b = this.vals[hi];
            return new float[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
         } else {
            return this.vals[0];
         }
      }
   }
}
