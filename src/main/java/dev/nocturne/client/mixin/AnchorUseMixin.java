package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.combat.CombatTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RespawnAnchorBlock.class)
public abstract class AnchorUseMixin {
	@Inject(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/RespawnAnchorBlock;charge(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
	private void nocturne$charging(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		if (level.isClientSide() && Hooks.anchorOptimizer != null) Hooks.anchorOptimizer.charging(level, pos);
	}

	@Inject(method = "useWithoutItem", at = @At("HEAD"))
	private void nocturne$using(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit,
			CallbackInfoReturnable<InteractionResult> cir) {
		if (!level.isClientSide()) return;
		if (Hooks.anchorOptimizer != null) Hooks.anchorOptimizer.using(level, pos, state);
		if (state.getValue(RespawnAnchorBlock.CHARGE) > 0) CombatTracker.get().blast(pos.getCenter());
	}
}
