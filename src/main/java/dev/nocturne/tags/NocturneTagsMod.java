package dev.nocturne.tags;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import dev.nocturne.tags.config.NocturneTagsConfig;
import dev.nocturne.tags.model.CustomTag;
import dev.nocturne.tags.sync.HierarchySyncManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class NocturneTagsMod implements ClientModInitializer {
   public static final String MOD_ID = "nocturne_tags";
   public static final String MOD_NAME = "Nocturne Tags";
   private static NocturneTagsMod instance;

   public static NocturneTagsMod getInstance() {
      return instance;
   }

   public void onInitializeClient() {
      instance = this;
      NocturneTagsConfig.getInstance();
      HierarchySyncManager.getInstance();
      ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
         HierarchySyncManager.getInstance().resetOnlineTracking();
         HierarchySyncManager.getInstance().fetchLatestFromRemote();
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> HierarchySyncManager.getInstance().resetOnlineTracking());
      ClientTickEvents.END_CLIENT_TICK.register(client -> HierarchySyncManager.getInstance().tickOnlineMemberProbe(client));
      ClientCommandRegistrationCallback.EVENT
         .register(
            (dispatcher, registryAccess) -> {
               LiteralArgumentBuilder<FabricClientCommandSource> tagsNode = (LiteralArgumentBuilder<FabricClientCommandSource>)ClientCommandManager.literal(
                     "tags"
                  )
                  .executes(ctx -> {
                     CustomTag factionTag = HierarchySyncManager.getInstance().getLocalFactionTag();
                     if (factionTag != null) {
                        sendClientMessage("§aVotre grade est actif : §e" + factionTag.getName() + " §7(synchronisé avec le registre Nocturne).");
                     } else {
                        sendClientMessage("§cVous n'êtes pas répertorié dans la hiérarchie Nocturne.");
                     }

                     return 1;
                  });
               LiteralCommandNode<FabricClientCommandSource> registeredTagsNode = dispatcher.register(tagsNode);
               dispatcher.register((LiteralArgumentBuilder)ClientCommandManager.literal("nocturne_tags").redirect(registeredTagsNode));
            }
         );
   }

   public static void sendClientMessage(String message) {
      Minecraft client = Minecraft.getInstance();
      if (client != null && client.player != null) {
         client.player.displayClientMessage(Component.literal("§6\ud83c\udf69 Nocturne §8» §f" + message), false);
      }
   }
}
