package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TPS module: the server's game time, sent about once a second. */
@Mixin(ClientPacketListener.class)
public abstract class ServerTimeMixin {
	@Inject(method = "handleSetTime", at = @At("TAIL"))
	private void nocturne$tps(ClientboundSetTimePacket packet, CallbackInfo ci) {
		if (Hooks.tps != null && Hooks.tps.isEnabled()) Hooks.tps.onTimePacket(packet.gameTime());
	}
}
