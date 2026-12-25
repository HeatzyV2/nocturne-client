package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.emote.DuoEmotes;
import dev.nocturne.client.emote.dance.ArticulatedEmoteRig;
import dev.nocturne.client.emote.dance.BendableEmoteRig;
import dev.nocturne.client.emote.dance.Dances;
import dev.nocturne.client.emote.dance.EmoteRigAccess;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dances (ported from 67Client): undo last frame's limb bends, then pose any dancing player. */
@Mixin(HumanoidModel.class)
public abstract class DanceHumanoidModelMixin implements EmoteRigAccess {
	@Unique
	private BendableEmoteRig nocturne$orangeJusticeRig;

	@Override
	public BendableEmoteRig nocturne$orangeJusticeRig() {
		if (nocturne$orangeJusticeRig == null) nocturne$orangeJusticeRig = new BendableEmoteRig((HumanoidModel<?>) (Object) this);
		return nocturne$orangeJusticeRig;
	}

	@Override
	public void nocturne$orangeJusticeHand(HumanoidArm arm, PoseStack poses) {
		if (nocturne$orangeJusticeRig != null) nocturne$orangeJusticeRig.translateHand(arm, poses);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("HEAD"))
	private void nocturne$resetDanceRig(HumanoidRenderState state, CallbackInfo ci) {
		if (nocturne$orangeJusticeRig != null) nocturne$orangeJusticeRig.restore();
		ArticulatedEmoteRig.reset((HumanoidModel<?>) (Object) this);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void nocturne$applyDance(HumanoidRenderState state, CallbackInfo ci) {
		if (!(state instanceof AvatarRenderState avatar)) return;
		Dances.apply((HumanoidModel<?>) (Object) this, avatar);
		DuoEmotes.apply((HumanoidModel<?>) (Object) this, avatar);
	}
}
