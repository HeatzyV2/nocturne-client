package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class CrystalClickMixin {
	@Inject(method = "startAttack", at = @At("HEAD"))
	private void nocturne$attackPast(CallbackInfoReturnable<Boolean> cir) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.attackStarted((Minecraft) (Object) this);
	}

	@Inject(method = "startAttack", at = @At("RETURN"))
	private void nocturne$attackEnded(CallbackInfoReturnable<Boolean> cir) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.attackEnded((Minecraft) (Object) this);
	}

	@Inject(method = "startUseItem", at = @At("HEAD"))
	private void nocturne$usePast(CallbackInfo ci) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.useStarted((Minecraft) (Object) this);
	}

	/** The stack of the hand being tried is stored before the crosshair is read. */
	@ModifyVariable(method = "startUseItem", at = @At("STORE"), ordinal = 0)
	private ItemStack nocturne$hand(ItemStack stack) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.handTried((Minecraft) (Object) this, stack);
		return stack;
	}

	@Inject(method = "startUseItem", at = @At("RETURN"))
	private void nocturne$useEnded(CallbackInfo ci) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.useEnded((Minecraft) (Object) this);
	}
}
