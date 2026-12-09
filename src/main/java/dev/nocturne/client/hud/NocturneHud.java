package dev.nocturne.client.hud;

import dev.nocturne.client.hud.compat.HudConfig;
import dev.nocturne.client.hud.impl.CombatTracker;
import dev.nocturne.client.hud.impl.HudDataImpl;
import dev.nocturne.client.hud.impl.PickupTracker;
import dev.nocturne.client.hud.compat.ModuleManager;
import main.walksy.lib.core.render.WLGraphics2D;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.world.InteractionResult;

/** The HUD elements layer (FPS, coordinates, keystrokes, armour...): ticked once per client tick, drawn every frame. */
public final class NocturneHud {
   private static final TickHudData DATA = new TickHudData(new HudDataImpl());
   private static boolean initialized;
   private static int saveTicks;

   private NocturneHud() {
   }

   public static void init() {
      if (initialized) {
         return;
      }

      initialized = true;
      ClientTickEvents.END_CLIENT_TICK.register(mc -> {
         DATA.onTick();
         CombatTracker.tick();
         PickupTracker.tick(ModuleManager.active("hud_itemtracker"));
         if (++saveTicks >= 200) {
            saveTicks = 0;
            HudConfig.get().save();
         }
      });
      AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
         if (level.isClientSide()) {
            CombatTracker.onAttack(entity);
         }

         return InteractionResult.PASS;
      });
      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
         CombatTracker.reset();
         OverlayManager.save();
         HudConfig.get().save();
      });
   }

   public static void render(WLGraphics2D graphics) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.options.hideGui || mc.player == null) {
         OverlayManager.lastBounds().clear();
         return;
      }

      if (mc.screen != null && !(mc.screen instanceof ChatScreen)) {
         OverlayManager.lastBounds().clear();
         return;
      }

      OverlayManager.setGuiScale((float)mc.getWindow().getGuiScale());
      OverlayManager.render(new HudCanvas(graphics), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), DATA, mc.screen instanceof ChatScreen);
   }
}
