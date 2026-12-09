package dev.nocturne.client.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;

public final class NocturneLogo3DModel extends PlayerModel {
   public static final Identifier MESH_ID = Identifier.fromNamespaceAndPath("nocturne", "models/nocturne_logo_3d.bin");
   public static final Identifier TEXTURE_ID = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/nocturne_logo_3d.png");
   private static float[] cachedMesh;
   private static int cachedTriCount = 0;
   private static boolean loaded = false;
   private float alpha = 1.0F;
   private float rollDeg = 0.0F;

   public NocturneLogo3DModel(ModelPart dummyRoot) {
      super(dummyRoot, false);
      ensureLoaded();
   }

   public void setRenderParams(float alpha, float rollDeg) {
      this.alpha = Math.max(0.0F, Math.min(1.0F, alpha));
      this.rollDeg = rollDeg;
   }

   public float getAlpha() {
      return this.alpha;
   }

   public float getRollDeg() {
      return this.rollDeg;
   }

   private static void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.getResourceManager() != null) {
            try {
               Optional<Resource> res = mc.getResourceManager().getResource(MESH_ID);
               if (!res.isEmpty()) {
                  try (DataInputStream in = new DataInputStream(new BufferedInputStream(res.get().open()))) {
                     int tris = in.readInt();
                     if (tris > 0 && tris <= 100000) {
                        float[] data = new float[tris * 24];

                        for (int i = 0; i < data.length; i++) {
                           data[i] = in.readFloat();
                        }

                        cachedMesh = data;
                        cachedTriCount = tris;
                        return;
                     }
                  }
               }
            } catch (Throwable var8) {
            }
         }
      }
   }

   public void renderMesh(PoseStack matrices, VertexConsumer vc, int light) {
      if (cachedMesh != null && cachedTriCount > 0 && !(this.alpha <= 0.01F)) {
         int a = Math.max(0, Math.min(255, Math.round(this.alpha * 255.0F)));
         Pose entry = matrices.last();
         Matrix4f pm = entry.pose();
         float[] d = cachedMesh;
         int tris = cachedTriCount;

         for (int t = 0; t < tris; t++) {
            int o = t * 24;
            float x0 = d[o];
            float y0 = d[o + 1];
            float z0 = d[o + 2];
            float nx0 = d[o + 3];
            float ny0 = d[o + 4];
            float nz0 = d[o + 5];
            float u0 = d[o + 6];
            float v0 = d[o + 7];
            float x1 = d[o + 8];
            float y1 = d[o + 9];
            float z1 = d[o + 10];
            float nx1 = d[o + 11];
            float ny1 = d[o + 12];
            float nz1 = d[o + 13];
            float u1 = d[o + 14];
            float v1 = d[o + 15];
            float x2 = d[o + 16];
            float y2 = d[o + 17];
            float z2 = d[o + 18];
            float nx2 = d[o + 19];
            float ny2 = d[o + 20];
            float nz2 = d[o + 21];
            float u2 = d[o + 22];
            float v2 = d[o + 23];
            vc.addVertex(pm, x0, y0, z0)
               .setColor(255, 255, 255, a)
               .setUv(u0, v0)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(entry, nx0, ny0, nz0);
            vc.addVertex(pm, x1, y1, z1)
               .setColor(255, 255, 255, a)
               .setUv(u1, v1)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(entry, nx1, ny1, nz1);
            vc.addVertex(pm, x2, y2, z2)
               .setColor(255, 255, 255, a)
               .setUv(u2, v2)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(entry, nx2, ny2, nz2);
            vc.addVertex(pm, x2, y2, z2)
               .setColor(255, 255, 255, a)
               .setUv(u2, v2)
               .setOverlay(OverlayTexture.NO_OVERLAY)
               .setLight(light)
               .setNormal(entry, nx2, ny2, nz2);
         }
      }
   }
}
