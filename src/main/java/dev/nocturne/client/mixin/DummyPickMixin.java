package dev.nocturne.client.mixin;

import dev.nocturne.client.module.combat.TrainingDummyModule;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Training Dummy: a middle click on it must not ask the server for an entity it does not know. */
@Mixin(MultiPlayerGameMode.class)
public abstract class DummyPickMixin {
	@Inject(method = "handlePickItemFromEntity", at = @At("HEAD"), cancellable = true)
	private void nocturne$keepLocal(Entity entity, boolean includeData, CallbackInfo ci) {
		if (TrainingDummyModule.is(entity)) ci.cancel();
	}
}
