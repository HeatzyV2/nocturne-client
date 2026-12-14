package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.EndCrystalItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EndCrystalItem.class)
public abstract class CrystalPlaceMixin {
	@ModifyVariable(method = "useOn", at = @At("STORE"), ordinal = 0)
	private List<Entity> nocturne$broken(List<Entity> entities, UseOnContext context) {
		return context.getLevel().isClientSide() && Hooks.crystalOptimizer != null ? Hooks.crystalOptimizer.obstructing(entities) : entities;
	}
}
