package dev.nocturne.client.emote.dance;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.joml.Vector3f;

public final class EmoteConfettiRenderer {
   private static final RenderType PAPER;

   private EmoteConfettiRenderer() {
   }

   public static void render(MultiBufferSource.BufferSource buffers, PoseStack stack, Vec3 camera, EmoteConfetti confetti) {
      if (!confetti.pieces().isEmpty()) {
         float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
         VertexConsumer vertices = buffers.getBuffer(PAPER);
         PoseStack.Pose pose = stack.last();

         for(EmoteConfetti.Piece p : confetti.pieces()) {
            Vec3 center = p.previous.lerp(p.position, (double)partial).subtract(camera);
            float roll = Mth.lerp(partial, p.previousRoll, p.roll);
            float tilt = Mth.lerp(partial, p.previousTilt, p.tilt);
            Vector3f along = (new Vector3f(p.halfLength, 0.0F, 0.0F)).rotateZ(roll).rotateX(tilt).rotateY(p.phase);
            Vector3f across = (new Vector3f(0.0F, p.halfWidth, 0.0F)).rotateZ(roll).rotateX(tilt).rotateY(p.phase);
            Vector3f fold = (new Vector3f(0.0F, 0.0F, p.halfWidth * 0.17F)).rotateZ(roll).rotateX(tilt).rotateY(p.phase);
            int alpha = (int)(p.alpha(partial) * 255.0F);
            int shade = 222 + (int)((double)33.0F * Math.abs(Math.cos((double)tilt)));
            int light = alpha << 24 | shade << 16 | shade << 8 | shade;
            int dark = alpha << 24 | shade - 25 << 16 | shade - 25 << 8 | shade - 22;
            vertex(vertices, pose, center, along, across, fold, -1.0F, -1.0F, 0.0F, light);
            vertex(vertices, pose, center, along, across, fold, 1.0F, -1.0F, 0.0F, light);
            vertex(vertices, pose, center, along, across, fold, 1.0F, 0.0F, 1.0F, light);
            vertex(vertices, pose, center, along, across, fold, -1.0F, 0.0F, 1.0F, light);
            vertex(vertices, pose, center, along, across, fold, -1.0F, 0.0F, 1.0F, dark);
            vertex(vertices, pose, center, along, across, fold, 1.0F, 0.0F, 1.0F, dark);
            vertex(vertices, pose, center, along, across, fold, 1.0F, 1.0F, 0.0F, dark);
            vertex(vertices, pose, center, along, across, fold, -1.0F, 1.0F, 0.0F, dark);
         }

         buffers.endBatch(PAPER);
      }
   }

   private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 c, Vector3f a, Vector3f b, Vector3f fold, float u, float v, float crease, int color) {
      out.addVertex(pose, (float)c.x + a.x * u + b.x * v + fold.x * crease, (float)c.y + a.y * u + b.y * v + fold.y * crease, (float)c.z + a.z * u + b.z * v + fold.z * crease).setColor(color);
   }

   static {
      PAPER = RenderType.create("nocturne:emote_confetti", RenderSetup.builder(RenderPipeline.builder(new RenderPipeline.Snippet[]{RenderPipelines.DEBUG_FILLED_SNIPPET}).withLocation("nocturne/pipeline/emote_confetti").withCull(false).withDepthTestFunction(DepthTestFunction.LEQUAL_DEPTH_TEST).withDepthWrite(false).build()).sortOnUpload().createRenderSetup());
   }
}
