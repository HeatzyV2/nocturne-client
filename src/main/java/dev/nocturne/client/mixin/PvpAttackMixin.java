package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class PvpAttackMixin {
	/** After the attack packet left and the vanilla attack ran: hide the crystal that was hit. */
	@Inject(method = "attack", at = @At("TAIL"))
	private void nocturne$attacked(Player player, Entity target, CallbackInfo ci) {
		if (Hooks.crystalOptimizer != null && player instanceof LocalPlayer local) {
			Hooks.crystalOptimizer.attacked(local, target,
					((BlockSequenceAccessor) local.level()).nocturne$predictions().currentSequence());
		}
	}
}
