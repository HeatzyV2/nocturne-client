package dev.nocturne.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block Outline hides the vanilla outline; Reflections and the executions of Cosmos run a screen-space pass.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	/** Block Outline: the animated selector (drawn after the world) replaces the vanilla outline. */
	@Inject(method = "renderBlockOutline", at = @At("HEAD"), cancellable = true)
	private void nocturne$hideVanillaOutline(CallbackInfo ci) {
		if (Hooks.blockOutline != null && Hooks.blockOutline.replacesVanilla()) ci.cancel();
	}

	/** Reflections: a screen-space pass over the finished world, before the hand is drawn. */
	@Inject(method = "renderLevel", at = @At("TAIL"))
	private void nocturne$reflections(GraphicsResourceAllocator allocator, DeltaTracker delta, boolean outlines, Camera camera,
			Matrix4f view, Matrix4f projection, Matrix4f culling, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo ci) {
		if (Hooks.reflections != null && Hooks.reflections.isEnabled()) Hooks.reflections.render(camera, view, projection, fogColor);
		if (Hooks.cosmos != null) Hooks.cosmos.bend(camera.position(), view, projection);
	}
}
