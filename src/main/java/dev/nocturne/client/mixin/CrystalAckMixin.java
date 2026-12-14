package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public abstract class CrystalAckMixin {
	@Inject(method = "handleBlockChangedAck", at = @At("HEAD"))
	private void nocturne$acknowledged(int sequence, CallbackInfo ci) {
		if (Hooks.crystalOptimizer != null) Hooks.crystalOptimizer.acknowledged(sequence);
	}
}
