package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.visual.AnimationsModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Animations module: first-person swing shape (ported from 67Client). */
@Mixin(ItemInHandRenderer.class)
public abstract class HandAnimationsMixin {
	@Unique
	private float nocturne$swingProgress;

	@ModifyVariable(method = "renderArmWithItem", at = @At("HEAD"), argsOnly = true, ordinal = 3)
	private float nocturne$lockRotateHeight(float equipProgress) {
		AnimationsModule a = nocturne$animations();
		return a != null && a.isRotateMotion() ? 0.0F : equipProgress;
	}

	@Inject(method = "renderArmWithItem", at = @At("HEAD"))
	private void nocturne$captureSwing(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swingProgress,
			ItemStack stack, float equipProgress, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		this.nocturne$swingProgress = swingProgress;
	}

	@ModifyReturnValue(method = "shouldInstantlyReplaceVisibleItem", at = @At("RETURN"))
	private boolean nocturne$replaceRotateItemInPlace(boolean original) {
		AnimationsModule a = nocturne$animations();
		return original || a != null && a.isRotateMotion();
	}

	@Inject(method = "swingArm", at = @At("HEAD"), cancellable = true)
	private void nocturne$swingMotion(float swingProgress, PoseStack poseStack, int direction, HumanoidArm arm, CallbackInfo ci) {
		AnimationsModule a = nocturne$animations();
		if (a == null) return;
		switch (a.motion()) {
			case ROTATE, STATIC -> ci.cancel();
			case COMPACT -> {
				float envelope = Mth.sin(Mth.sqrt(a.remapSwingProgress(swingProgress)) * Mth.PI);
				float arc = a.swingArcScale();
				poseStack.translate(direction * -0.1F * envelope * arc, 0.055F * envelope * arc, 0.0F);
				poseStack.mulPose(Axis.ZP.rotationDegrees(direction * -9.0F * envelope * arc));
				ci.cancel();
			}
			case VANILLA -> {
			}
		}
	}

	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
	private float nocturne$keepRaisedAfterAttack(float original) {
		AnimationsModule a = nocturne$animations();
		return a != null && a.keepsItemRaised() ? 1.0F : original;
	}

	@Inject(method = "itemUsed", at = @At("HEAD"), cancellable = true)
	private void nocturne$skipEquipReset(InteractionHand hand, CallbackInfo ci) {
		AnimationsModule a = nocturne$animations();
		if (a != null && a.keepsItemRaised()) ci.cancel();
	}

	@Inject(method = "applyEatTransform", at = @At("HEAD"), cancellable = true)
	private void nocturne$keepEatPosition(PoseStack poseStack, float partialTick, HumanoidArm arm, ItemStack stack, Player player, CallbackInfo ci) {
		AnimationsModule a = nocturne$animations();
		if (a != null && a.isRotateMotion()) ci.cancel();
	}

	@Inject(method = "applyItemArmTransform", at = @At("TAIL"))
	private void nocturne$rotateSwing(PoseStack poseStack, HumanoidArm arm, float equipProgress, CallbackInfo ci) {
		AnimationsModule a = nocturne$animations();
		if (a == null || !a.isRotateMotion()) return;
		float pitch = (arm == HumanoidArm.RIGHT ? -1.0F : 1.0F) * a.pitchSwingOffset(this.nocturne$swingProgress);
		if (pitch != 0.0F) poseStack.mulPose(Axis.XP.rotationDegrees(pitch));
	}

	@Unique
	private static AnimationsModule nocturne$animations() {
		return Hooks.animations != null && Hooks.animations.isEnabled() && Minecraft.getInstance().player != null ? Hooks.animations : null;
	}
}
