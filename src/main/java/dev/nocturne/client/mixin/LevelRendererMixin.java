package dev.nocturne.client.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.LevelRenderState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Block Outline: recolours and thickens the regular outline (the second renderHitOutline call site; the first is
 * the high-contrast backing line, left as it is) and optionally fills the targeted shape.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	private static final String HIT_OUTLINE = "Lnet/minecraft/client/renderer/LevelRenderer;renderHitOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;DDDLnet/minecraft/client/renderer/state/BlockOutlineRenderState;IF)V";

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = HIT_OUTLINE, ordinal = 1), index = 6)
	private int nocturne$outlineColor(int color) {
		return Hooks.blockOutline == null ? color : Hooks.blockOutline.lineColor(color);
	}

	@ModifyArg(method = "renderBlockOutline", at = @At(value = "INVOKE", target = HIT_OUTLINE, ordinal = 1), index = 7)
	private float nocturne$outlineWidth(float width) {
		return Hooks.blockOutline == null ? width : Hooks.blockOutline.lineWidth(width);
	}

	@Inject(method = "renderBlockOutline", at = @At(value = "INVOKE", target = HIT_OUTLINE, ordinal = 1, shift = At.Shift.AFTER))
	private void nocturne$outlineFill(MultiBufferSource.BufferSource bufferSource, PoseStack poseStack, boolean translucent,
			LevelRenderState state, CallbackInfo ci) {
		if (Hooks.blockOutline == null || !Hooks.blockOutline.fills()) return;
		BlockOutlineRenderState outline = state.blockOutlineRenderState;
		if (outline == null) return;
		Vec3 cam = state.cameraRenderState.pos;
		Hooks.blockOutline.renderFill(poseStack, bufferSource.getBuffer(RenderTypes.debugQuads()), outline.shape(), outline.pos(), cam.x, cam.y, cam.z);
	}

	/** Reflections: a screen-space pass over the finished world, before the hand is drawn. */
	@Inject(method = "renderLevel", at = @At("TAIL"))
	private void nocturne$reflections(GraphicsResourceAllocator allocator, DeltaTracker delta, boolean outlines, Camera camera,
			Matrix4f view, Matrix4f projection, Matrix4f culling, GpuBufferSlice fog, Vector4f fogColor, boolean sky, CallbackInfo ci) {
		if (Hooks.reflections != null && Hooks.reflections.isEnabled()) Hooks.reflections.render(camera, view, projection, fogColor);
	}
}
