package dev.nocturne.client.mixin;

import dev.nocturne.client.emote.DuoEmotes;
import dev.nocturne.client.emote.dance.ArticulatedEmoteRig;
import dev.nocturne.client.emote.dance.Dances;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class DanceAvatarRendererMixin {
	/** The first-person arm must not keep a dance bend. */
	@Inject(method = "renderHand", at = @At("HEAD"))
	private void nocturne$resetDanceHand(CallbackInfo ci) {
		ArticulatedEmoteRig.reset((HumanoidModel<?>) ((AvatarRenderer<?>) (Object) this).getModel());
	}

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void nocturne$emptyDanceHands(Avatar player, AvatarRenderState state, float partial, CallbackInfo ci) {
		boolean duo = player instanceof Player p && DuoEmotes.playing(p.getUUID());
		if (duo) DuoEmotes.place((Player) player, state, partial);
		if (!duo && !Dances.hidesHeldItems(player.getId())) return;
		state.rightHandItemState.clear();
		state.leftHandItemState.clear();
		state.rightHandItemStack = ItemStack.EMPTY;
		state.leftHandItemStack = ItemStack.EMPTY;
		state.heldOnHead.clear();
		state.rightArmPose = state.leftArmPose = HumanoidModel.ArmPose.EMPTY;
		state.attackTime = 0.0F;
		state.isUsingItem = false;
		state.ticksUsingItem = 0.0F;
	}
}
