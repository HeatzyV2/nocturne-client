package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class AnchorPacketMixin {
	@Inject(method = "handleBlockUpdate", at = @At("TAIL"))
	private void nocturne$block(ClientboundBlockUpdatePacket packet, CallbackInfo ci) {
		if (Hooks.anchorOptimizer != null) Hooks.anchorOptimizer.serverUpdated(packet.getPos());
	}

	@Inject(method = "handleChunkBlocksUpdate", at = @At("TAIL"))
	private void nocturne$blocks(ClientboundSectionBlocksUpdatePacket packet, CallbackInfo ci) {
		if (Hooks.anchorOptimizer != null) packet.runUpdates((pos, state) -> Hooks.anchorOptimizer.serverUpdated(pos));
	}

	/** At playback, on the client thread: your own charge was already heard. */
	@Inject(method = "handleSoundEvent", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/ClientLevel;playSeededSound(Lnet/minecraft/world/entity/Entity;DDDLnet/minecraft/core/Holder;Lnet/minecraft/sounds/SoundSource;FFJ)V"))
	private void nocturne$echo(ClientboundSoundPacket packet, CallbackInfo ci) {
		if (Hooks.anchorOptimizer != null && packet.getSound().value() == SoundEvents.RESPAWN_ANCHOR_CHARGE
				&& Hooks.anchorOptimizer.consumeEcho(packet.getX(), packet.getY(), packet.getZ())) ci.cancel();
	}
}
