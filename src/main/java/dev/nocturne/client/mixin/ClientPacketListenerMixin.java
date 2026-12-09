package dev.nocturne.client.mixin;

import dev.nocturne.client.module.combat.TotemPopModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem pops for the Totem Pop Counter: entity event 35, on the client thread (after the thread hop). */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "handleEntityEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
			shift = At.Shift.AFTER), require = 0)
	private void nocturne$totemPop(ClientboundEntityEventPacket packet, CallbackInfo ci) {
		try {
			if (packet.getEventId() != 35) return;
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null) return;
			Entity entity = packet.getEntity(mc.level);
			if (entity != null) TotemPopModule.onTotem(entity);
		} catch (RuntimeException e) {
			// Never break packet handling for a counter.
		}
	}
}
