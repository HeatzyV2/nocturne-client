package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	/** Hit Color: limits how long the damage tint stays visible (client-side rendering only). */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void nocturne$hitDuration(LivingEntity entity, LivingEntityRenderState state, float partialTick, CallbackInfo ci) {
		if (Hooks.hitColor != null && Hooks.hitColor.isEnabled()) {
			state.hasRedOverlay = Hooks.hitColor.showOverlay(entity.hurtTime, entity.deathTime);
		}
	}

	/** Custom Nametags: optionally show your own name in third person. */
	@Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("RETURN"), cancellable = true)
	private void nocturne$ownName(LivingEntity entity, double distanceSq, CallbackInfoReturnable<Boolean> cir) {
		if (cir.getReturnValueZ() || Hooks.nametags == null || !Hooks.nametags.showOwn()) return;
		Minecraft mc = Minecraft.getInstance();
		if (entity == mc.player && entity == mc.getCameraEntity() && !mc.options.getCameraType().isFirstPerson()
				&& Minecraft.renderNames() && !entity.isInvisible()) {
			cir.setReturnValue(true);
		}
	}

	/** Transparent Players. */
	@Inject(method = "getModelTint", at = @At("RETURN"), cancellable = true)
	private void nocturne$transparentTint(LivingEntityRenderState state, CallbackInfoReturnable<Integer> cir) {
		int alpha = Hooks.transparentPlayers == null ? 0 : Hooks.transparentPlayers.alphaFor(state);
		if (alpha != 0) cir.setReturnValue(cir.getReturnValueI() & 0xFFFFFF | alpha << 24);
	}

	@Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
	private void nocturne$transparentType(LivingEntityRenderState state, boolean visible, boolean ghost, boolean glowing, CallbackInfoReturnable<RenderType> cir) {
		if (visible && Hooks.transparentPlayers != null && Hooks.transparentPlayers.alphaFor(state) != 0) {
			cir.setReturnValue(RenderTypes.entityTranslucent(getTextureLocation(state)));
		}
	}

	@Shadow
	public abstract Identifier getTextureLocation(LivingEntityRenderState state);
}
