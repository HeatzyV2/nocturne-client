package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CS Knives: a sword held in first person is drawn as a CS knife held by the player's own arm. */
@Mixin(value = ItemInHandRenderer.class, priority = 500)
public abstract class ItemInHandRendererMixin {
	@Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
	private void nocturne$knife(AbstractClientPlayer player, float partialTick, float pitch, InteractionHand hand, float swing,
			ItemStack stack, float equip, PoseStack poseStack, SubmitNodeCollector collector, int light, CallbackInfo ci) {
		if (hand != InteractionHand.MAIN_HAND || Hooks.knives == null || !Hooks.knives.isEnabled()) return;
		boolean drawn;
		poseStack.pushPose();
		try {
			drawn = Hooks.knives.render(player, stack, poseStack, Hooks.cosmos == null ? collector : Hooks.cosmos.knife(collector), light);
		} catch (RuntimeException e) {
			drawn = false;
		} finally {
			poseStack.popPose();
		}
		if (drawn) ci.cancel();
	}
}
