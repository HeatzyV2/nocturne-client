package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.emote.dance.ArticulatedEmoteRig;
import dev.nocturne.client.emote.dance.EmoteRigAccess;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Held items follow the bent forearm during a dance. */
@Mixin(PlayerModel.class)
public abstract class DancePlayerHandMixin {
	@Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
	private void nocturne$followElbow(AvatarRenderState state, HumanoidArm arm, PoseStack poses, CallbackInfo ci) {
		ArticulatedEmoteRig.translateHand((PlayerModel) (Object) this, arm, poses);
		((EmoteRigAccess) this).nocturne$orangeJusticeHand(arm, poses);
	}
}
