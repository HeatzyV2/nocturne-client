package dev.nocturne.client.mixin.online;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.online.NocturneOnline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nocturne Online capes: when a player has a cape equipped on the Nocturne backend, it is drawn with the
 * vanilla cape model instead of their Mojang cape. Players wearing an elytra keep the vanilla behaviour.
 */
@Mixin(CapeLayer.class)
public abstract class OnlineCapeLayerMixin {
	@Shadow
	@Final
	private HumanoidModel<AvatarRenderState> model;

	@Inject(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
			at = @At("HEAD"), cancellable = true)
	private void nocturne$onlineCape(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float f1, float f2, CallbackInfo ci) {
		if (state.isInvisible || !state.showCape) return;
		if (state.chestEquipment != null && !state.chestEquipment.isEmpty() && state.chestEquipment.is(Items.ELYTRA)) return;
		ClientLevel level = Minecraft.getInstance().level;
		if (level == null) return;
		Entity e = level.getEntity(state.id);
		if (!(e instanceof AbstractClientPlayer player) || player.isInvisible()) return;
		Identifier frame = NocturneOnline.capeFrame(player.getUUID());
		if (frame == null) return;
		pose.pushPose();
		collector.submitModel(this.model, state, pose, RenderTypes.entitySolid(frame), light, OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		pose.popPose();
		ci.cancel();
	}
}
