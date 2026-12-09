package dev.nocturne.deathfx.render.prop;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import net.minecraft.util.ARGB;

public final class True3dMesh {
   private final float[] vertexData;
   private final int vertexCount;
   private final int triangleCount;

   public True3dMesh(float[] vertexData) {
      this.vertexData = vertexData;
      this.vertexCount = vertexData.length / 8;
      this.triangleCount = this.vertexCount / 3;
   }

   public static True3dMesh load(InputStream in) throws Exception {
      if (in == null) {
         throw new IllegalArgumentException("InputStream is null");
      }

      try (DataInputStream dis = new DataInputStream(new BufferedInputStream(in))) {
         byte[] magic = new byte[4];
         dis.readFully(magic);
         if (magic[0] != 77 || magic[1] != 69 || magic[2] != 83 || magic[3] != 72) {
            throw new IllegalStateException("Invalid mesh magic header");
         }

         int version = Integer.reverseBytes(dis.readInt());
         int triCount = Integer.reverseBytes(dis.readInt());
         int totalFloats = triCount * 3 * 8;
         float[] data = new float[totalFloats];

         for (int i = 0; i < totalFloats; i++) {
            data[i] = Float.intBitsToFloat(Integer.reverseBytes(dis.readInt()));
         }

         return new True3dMesh(data);
      }
   }

   public int getTriangleCount() {
      return this.triangleCount;
   }

   public int getVertexCount() {
      return this.vertexCount;
   }

   public void render(Pose entry, VertexConsumer vertices, int light, int overlay, int argb) {
      int r = ARGB.red(argb);
      int g = ARGB.green(argb);
      int b = ARGB.blue(argb);
      int a = ARGB.alpha(argb);
      if (a > 1) {
         int tris = this.triangleCount;

         for (int t = 0; t < tris; t++) {
            int off0 = t * 3 * 8;
            int off1 = (t * 3 + 1) * 8;
            int off2 = (t * 3 + 2) * 8;
            this.emitVertex(entry, vertices, off0, r, g, b, a, light, overlay);
            this.emitVertex(entry, vertices, off1, r, g, b, a, light, overlay);
            this.emitVertex(entry, vertices, off2, r, g, b, a, light, overlay);
            this.emitVertex(entry, vertices, off2, r, g, b, a, light, overlay);
         }
      }
   }

   private void emitVertex(Pose entry, VertexConsumer vertices, int off, int r, int g, int b, int a, int light, int overlay) {
      float x = this.vertexData[off];
      float y = this.vertexData[off + 1];
      float z = this.vertexData[off + 2];
      float nx = this.vertexData[off + 3];
      float ny = this.vertexData[off + 4];
      float nz = this.vertexData[off + 5];
      float u = this.vertexData[off + 6];
      float v = this.vertexData[off + 7];
      float dot = Math.abs(nx * 0.354F + ny * 0.86F + nz * 0.366F);
      float diff = Math.max(0.42F, 0.52F + 0.48F * dot);
      int vr = Math.min(255, (int)(r * diff));
      int vg = Math.min(255, (int)(g * diff));
      int vb = Math.min(255, (int)(b * diff));
      vertices.addVertex(entry, x, y, z).setColor(vr, vg, vb, a).setUv(u, v).setOverlay(overlay).setLight(light).setNormal(entry, nx, ny, nz);
   }
}
