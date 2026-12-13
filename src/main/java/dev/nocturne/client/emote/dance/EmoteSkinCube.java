package dev.nocturne.client.emote.dance;

import java.util.Set;
import net.minecraft.core.Direction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Vector3f;

final class EmoteSkinCube extends ModelPart.Cube {
   EmoteSkinCube(int u, int v, float x, float y, float z, float width, float height, float depth, float inflateX, float inflateY, float inflateZ, boolean mirror, float textureWidth, float textureHeight, Set<Direction> faces) {
      super(u, v, x, y, z, width, height, depth, inflateX, inflateY, inflateZ, mirror, textureWidth, textureHeight, faces);
   }

   public void compile(PoseStack.Pose pose, VertexConsumer output, int light, int overlay, int color) {
      Vector3f scratch = new Vector3f();

      for(ModelPart.Polygon face : this.polygons) {
         if (face != null) {
            pose.transformNormal(face.normal(), scratch);
            float nx = scratch.x;
            float ny = scratch.y;
            float nz = scratch.z;

            for(ModelPart.Vertex vertex : face.vertices()) {
               pose.pose().transformPosition(vertex.worldX(), vertex.worldY(), vertex.worldZ(), scratch);
               output.addVertex(scratch.x, scratch.y, scratch.z, color, vertex.u(), vertex.v(), overlay, light, nx, ny, nz);
            }
         }
      }

   }
}
