package dev.nocturne.client.mixin;

import dev.nocturne.client.cosmos.Constellation;
import dev.nocturne.client.module.combat.TotemPopModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Totem pops for the Totem Pop Counter and the constellation: entity event 35, on the client thread (after the thread hop). */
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
			if (entity instanceof LivingEntity saved) Constellation.get().totem(saved);
		} catch (RuntimeException e) {
			// Never break packet handling for a counter.
		}
	}

	/** The sound of a shield disabled by an axe, for Broken Shield. */
	@Inject(method = "handleSoundEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
			shift = At.Shift.AFTER), require = 0)
	private void nocturne$shieldBreak(net.minecraft.network.protocol.game.ClientboundSoundPacket packet, CallbackInfo ci) {
		if (dev.nocturne.client.module.Hooks.shieldBreak == null || !packet.getSound().equals(net.minecraft.sounds.SoundEvents.SHIELD_BREAK)) return;
		dev.nocturne.client.module.Hooks.shieldBreak.onBreakSound(packet.getX(), packet.getY(), packet.getZ());
	}

	/** The "x2" button of Payments: its click is handled here and never sent as a command. */
	@Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
	private void nocturne$payButton(String command, net.minecraft.client.gui.screens.Screen screen, CallbackInfo ci) {
		if (dev.nocturne.client.module.utility.PaymentsModule.onClick(command)) ci.cancel();
	}
}
