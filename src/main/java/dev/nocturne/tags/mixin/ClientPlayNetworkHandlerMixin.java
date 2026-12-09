package dev.nocturne.tags.mixin;

import dev.nocturne.tags.sync.HierarchySyncManager;
import java.util.UUID;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPlayNetworkHandlerMixin {
   @Shadow
   public abstract PlayerInfo getPlayerInfo(UUID var1);

   @Inject(method = "handlePlayerInfoRemove", at = @At("HEAD"))
   private void onPlayerRemove(ClientboundPlayerInfoRemovePacket packet, CallbackInfo ci) {
      if (packet != null && packet.profileIds() != null) {
         HierarchySyncManager sync = HierarchySyncManager.getInstance();

         for (UUID id : packet.profileIds()) {
            if (id != null) {
               PlayerInfo entry = this.getPlayerInfo(id);
               String name = entry != null && entry.getProfile() != null ? entry.getProfile().name() : null;
               sync.onPlayerDisconnected(id, name);
            }
         }
      }
   }

   @Inject(method = "handleSystemChat", at = @At("HEAD"))
   private void onGameMessage(ClientboundSystemChatPacket packet, CallbackInfo ci) {
      if (packet != null && packet.content() != null) {
         HierarchySyncManager.getInstance().onSystemChatMessage(packet.content().getString());
      }
   }
}
