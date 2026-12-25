package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Cosmos: the weapon in the hand of a player seen from outside. */
@Mixin(ItemInHandLayer.class)
public abstract class CosmicHeldItemMixin {
	@ModifyVariable(method = "submitArmWithItem", at = @At("HEAD"), argsOnly = true)
	private SubmitNodeCollector nocturne$cosmicItem(SubmitNodeCollector collector, @Local(argsOnly = true) ArmedEntityRenderState state,
			@Local(argsOnly = true) ItemStack stack) {
		return Hooks.cosmos != null && state instanceof AvatarRenderState avatar ? Hooks.cosmos.weapon(collector, avatar.id, stack, false) : collector;
	}
}
