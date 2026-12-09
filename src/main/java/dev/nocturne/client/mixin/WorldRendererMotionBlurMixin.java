package dev.nocturne.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.nocturne.client.motionblur.NaturalMotionBlurController;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMotionBlurMixin {
   @Inject(method = "renderLevel", at = @At("HEAD"))
   private void nocturne$motionBlurHead(
      GraphicsResourceAllocator allocator,
      DeltaTracker tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      Matrix4f positionMatrix,
      Matrix4f projectionMatrix,
      Matrix4f frustumMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean shouldRenderSky,
      CallbackInfo ci
   ) {
      Vec3 pos = camera.position();
      NaturalMotionBlurController.onRenderWorldHead(allocator, positionMatrix, projectionMatrix, pos.x, pos.y, pos.z);
   }

   @Inject(method = "renderLevel", at = @At("TAIL"))
   private void nocturne$motionBlurTail(
      GraphicsResourceAllocator allocator,
      DeltaTracker tickCounter,
      boolean renderBlockOutline,
      Camera camera,
      Matrix4f positionMatrix,
      Matrix4f projectionMatrix,
      Matrix4f frustumMatrix,
      GpuBufferSlice fogBuffer,
      Vector4f fogColor,
      boolean shouldRenderSky,
      CallbackInfo ci
   ) {
      Vec3 pos = camera.position();
      NaturalMotionBlurController.onRenderWorldTail(positionMatrix, projectionMatrix, pos.x, pos.y, pos.z);
   }
}
