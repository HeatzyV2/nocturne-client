package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Cosmos: the armour of a player. */
@Mixin(HumanoidArmorLayer.class)
public abstract class CosmicArmorMixin {
	@ModifyVariable(method = "renderArmorPiece", at = @At("HEAD"), argsOnly = true)
	private SubmitNodeCollector nocturne$cosmicArmor(SubmitNodeCollector collector, @Local(argsOnly = true) HumanoidRenderState state) {
		return Hooks.cosmos != null && state instanceof AvatarRenderState avatar ? Hooks.cosmos.armor(collector, avatar.id) : collector;
	}
}
