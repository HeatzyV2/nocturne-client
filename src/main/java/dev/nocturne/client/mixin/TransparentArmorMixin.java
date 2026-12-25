package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.combat.TransparentPlayersModule;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Transparent Players: marks the armour of a transparent player while it is submitted. */
@Mixin(HumanoidArmorLayer.class)
public abstract class TransparentArmorMixin {
	@Inject(method = "renderArmorPiece", at = @At("HEAD"))
	private void nocturne$begin(PoseStack pose, SubmitNodeCollector out, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		TransparentPlayersModule.armorAlpha = Hooks.transparentPlayers == null ? 0 : Hooks.transparentPlayers.alphaFor(state);
	}

	@Inject(method = "renderArmorPiece", at = @At("RETURN"))
	private void nocturne$end(PoseStack pose, SubmitNodeCollector out, ItemStack stack, EquipmentSlot slot, int light, HumanoidRenderState state, CallbackInfo ci) {
		TransparentPlayersModule.armorAlpha = 0;
	}
}
