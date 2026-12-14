package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Obeys the opt-out that servers already send to Marlow's Crystal Optimizer (its PROTOCOL.md), so a server that
 * forbids that behaviour forbids it here too without any change on its side.
 */
public final class CrystalOptOut {
	private static final CustomPacketPayload.Type<Request> REQUEST = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("marlowcrystal", "opt_out"));
	private static final CustomPacketPayload.Type<Ack> ACK = new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("marlowcrystal", "opt_out_ack"));

	private record Request() implements CustomPacketPayload {
		@Override
		public Type<Request> type() {
			return REQUEST;
		}
	}

	private record Ack() implements CustomPacketPayload {
		@Override
		public Type<Ack> type() {
			return ACK;
		}
	}

	private CrystalOptOut() {
	}

	public static void register() {
		// With Marlow's mod installed the channel is its own; two registrations would crash the game.
		if (FabricLoader.getInstance().isModLoaded("marlowcrystal")) return;
		StreamCodec<FriendlyByteBuf, Request> request = StreamCodec.unit(new Request());
		StreamCodec<FriendlyByteBuf, Ack> ack = StreamCodec.unit(new Ack());
		PayloadTypeRegistry.playS2C().register(REQUEST, request);
		PayloadTypeRegistry.playC2S().register(ACK, ack);
		ClientPlayNetworking.registerGlobalReceiver(REQUEST, (payload, context) -> {
			Hooks.crystalOptimizer.setOptedOut(true);
			context.responseSender().sendPacket(new Ack());
			Nocturne.get().notifications().push(Lang.t("nocturne.module.crystal_optimizer"), Lang.t("nocturne.crystal_optimizer.opted_out"),
					Icons.ALERT, Theme.WARNING);
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> Hooks.crystalOptimizer.setOptedOut(false));
	}
}
