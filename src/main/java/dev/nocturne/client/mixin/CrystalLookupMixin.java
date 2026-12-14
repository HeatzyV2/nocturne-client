package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Level.class)
public abstract class CrystalLookupMixin {
	@ModifyVariable(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
			at = @At("HEAD"), argsOnly = true)
	private Predicate<? super Entity> nocturne$pastCrystals(Predicate<? super Entity> predicate) {
		// The integrated server shares this class and must see everything.
		return ((Level) (Object) this).isClientSide() && Hooks.crystalOptimizer != null ? Hooks.crystalOptimizer.lookup(predicate) : predicate;
	}
}
