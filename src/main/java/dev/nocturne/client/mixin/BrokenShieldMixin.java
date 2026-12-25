package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Broken Shield: a shield you just disabled is drawn with the red hurt tint. */
@Mixin(ItemInHandLayer.class)
public abstract class BrokenShieldMixin {
	@ModifyArg(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"), index = 3)
	private int nocturne$redShield(int overlay, @Local(argsOnly = true) ArmedEntityRenderState state, @Local(argsOnly = true) ItemStack stack) {
		return state instanceof AvatarRenderState avatar && Hooks.shieldBreak != null && Hooks.shieldBreak.tints(avatar.id, stack)
				? OverlayTexture.pack(0, true) : overlay;
	}
}
