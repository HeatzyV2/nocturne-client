package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Cosmos: the weapon in your hand, in first person. */
@Mixin(ItemInHandRenderer.class)
public abstract class CosmicHandMixin {
	@ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true)
	private SubmitNodeCollector nocturne$cosmicHand(SubmitNodeCollector collector, @Local(argsOnly = true) LivingEntity holder,
			@Local(argsOnly = true) ItemStack stack, @Local(argsOnly = true) ItemDisplayContext context) {
		return Hooks.cosmos == null ? collector : Hooks.cosmos.weapon(collector, holder.getId(), stack, context.firstPerson());
	}
}
