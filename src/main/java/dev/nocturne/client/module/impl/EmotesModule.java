package dev.nocturne.client.module.impl;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import dev.nocturne.client.gui.widget.EmotePreviewWidget;
import dev.nocturne.client.gui.widget.NocturneActionOptionWidget;
import dev.nocturne.client.gui.widget.NocturneInfoRowWidget;
import dev.nocturne.client.module.NocturneModule;
import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.types.BooleanOptionWidget;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;

public final class EmotesModule implements NocturneModule {
   private final EmoteManager manager = EmoteManager.getInstance();
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "emotes";
   }

   @Override
   public String name() {
      return "Emotes";
   }

   @Override
   public String subtitle() {
      return "Custom 3D vehicles, props & interactive animations";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean hasMasterToggle() {
      return false;
   }

   @Override
   public boolean isEnabled() {
      return this.manager.getLocalEmote() != EmoteType.NONE;
   }

   @Override
   public void setEnabled(boolean enabled) {
      if (!enabled) {
         this.manager.setLocalEmote(EmoteType.NONE);
      }
   }

   @Override
   public void init() {
      ClientCommandRegistrationCallback.EVENT
         .register(
            (dispatcher, registryAccess) -> dispatcher.register(
               (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)ClientCommandManager.literal(
                                    "emote"
                                 )
                                 .then(ClientCommandManager.literal("motorcycle").executes(ctx -> {
                                    this.manager.toggleLocalEmote(EmoteType.MOTORCYCLE);
                                    return 1;
                                 })))
                              .then(ClientCommandManager.literal("wheelchair").executes(ctx -> {
                                 this.manager.toggleLocalEmote(EmoteType.WHEELCHAIR);
                                 return 1;
                              })))
                           .then(ClientCommandManager.literal("scooter").executes(ctx -> {
                              this.manager.toggleLocalEmote(EmoteType.ELECTRIC_SCOOTER);
                              return 1;
                           })))
                        .then(ClientCommandManager.literal("throne").executes(ctx -> {
                           this.manager.toggleLocalEmote(EmoteType.CASH_THRONE);
                           return 1;
                        })))
                     .then(ClientCommandManager.literal("roulette").executes(ctx -> {
                        this.manager.setLocalEmote(EmoteType.RUSSIAN_ROULETTE);
                        return 1;
                     })))
                  .then(ClientCommandManager.literal("stop").executes(ctx -> {
                     this.manager.setLocalEmote(EmoteType.NONE);
                     return 1;
                  }))
            )
         );
   }

   @Override
   public void onClientTick(Minecraft client) {
      this.manager.tick(client);
   }

   @Override
   public void onWorldJoin(Minecraft client) {
      this.manager.onWorldJoin(client);
   }

   @Override
   public void onWorldDisconnect(Minecraft client) {
      this.manager.onWorldDisconnect();
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Runnable> motorcycleOpt = Options.ofButton("80s Chopper Bike", () -> {
         this.manager.toggleLocalEmote(EmoteType.MOTORCYCLE);
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && this.manager.getLocalEmote() == EmoteType.MOTORCYCLE) {
            mc.setScreen(null);
         }
      }).build();
      motorcycleOpt.stampSource(this.name(), false);
      Option<Runnable> wheelchairOpt = Options.ofButton("Wheelchair", () -> {
         this.manager.toggleLocalEmote(EmoteType.WHEELCHAIR);
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && this.manager.getLocalEmote() == EmoteType.WHEELCHAIR) {
            mc.setScreen(null);
         }
      }).build();
      wheelchairOpt.stampSource(this.name(), false);
      Option<Runnable> scooterOpt = Options.ofButton("Electric Scooter", () -> {
         this.manager.toggleLocalEmote(EmoteType.ELECTRIC_SCOOTER);
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && this.manager.getLocalEmote() == EmoteType.ELECTRIC_SCOOTER) {
            mc.setScreen(null);
         }
      }).build();
      scooterOpt.stampSource(this.name(), false);
      Option<Runnable> cashThroneOpt = Options.ofButton("The Cash Throne", () -> {
         this.manager.toggleLocalEmote(EmoteType.CASH_THRONE);
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && this.manager.getLocalEmote() == EmoteType.CASH_THRONE) {
            mc.setScreen(null);
         }
      }).build();
      cashThroneOpt.stampSource(this.name(), false);
      Option<Runnable> rouletteOpt = Options.ofButton("Russian Roulette (1/6)", () -> {
         this.manager.setLocalEmote(EmoteType.RUSSIAN_ROULETTE);
         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            mc.setScreen(null);
         }
      }).build();
      rouletteOpt.stampSource(this.name(), false);
      Option<Runnable> stopOpt = Options.ofButton("Stop Active Emote", () -> this.manager.setLocalEmote(EmoteType.NONE)).build();
      stopOpt.stampSource(this.name(), false);
      Option<String> activeOpt = new SimpleOptionBuilder<>("Current Emote", () -> this.manager.getLocalEmote().getDisplayName(), "", null, String.class)
         .build();
      activeOpt.stampSource(this.name(), false);
      Option<String> syncOpt = new SimpleOptionBuilder<>("Multiplayer Sync", this::syncLabel, "", null, String.class).build();
      syncOpt.stampSource(this.name(), false);
      Option<Boolean> sneakStopOpt = Options.ofBoolean("Sneak to Stop Emote", this.config::isEmoteSneakToStop, true, this.config::setEmoteSneakToStop).build();
      sneakStopOpt.stampSource(this.name(), false);
      trackedOptions.add(sneakStopOpt);
      Option<Boolean> wheelieOpt = Options.ofBoolean("Sprint Wheelie", this.config::isEmoteWheelieEnabled, true, this.config::setEmoteWheelieEnabled).build();
      wheelieOpt.stampSource(this.name(), false);
      trackedOptions.add(wheelieOpt);
      Option<String> cmdOpt = new SimpleOptionBuilder<>(
            "Chat Commands", () -> "/emote motorcycle | wheelchair | scooter | throne | roulette | stop", "", null, String.class
         )
         .build();
      cmdOpt.stampSource(this.name(), false);
      Option<Object> previewOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      previewOpt.stampSource(this.name(), false);
      OptionGroupHeaderWidget previewCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Emotes Gallery", x, y, w, groupHeaderH));
      previewCard.addRow(scrollPanel.addChild(0, previewOpt, (x, y, w) -> new EmotePreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget syncCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Controls", x, y, w, groupHeaderH));
      syncCard.addRow(scrollPanel.addChild(0, stopOpt, (x, y, w) -> new NocturneActionOptionWidget(stopOpt, ctx, x, y, w, rowHeight, () -> "Stop Emote")));
      syncCard.addRow(scrollPanel.addChild(0, wheelieOpt, (x, y, w) -> new BooleanOptionWidget(wheelieOpt, ctx, x, y, w, rowHeight)));
      syncCard.addRow(scrollPanel.addChild(0, sneakStopOpt, (x, y, w) -> new BooleanOptionWidget(sneakStopOpt, ctx, x, y, w, rowHeight)));
      syncCard.addRow(
         scrollPanel.addChild(
            0,
            cmdOpt,
            (x, y, w) -> new NocturneInfoRowWidget(
               cmdOpt, ctx, x, y, w, rowHeight, () -> "/emote motorcycle | wheelchair | scooter | throne | roulette | stop", () -> Theme.get().tertiaryLabel()
            )
         )
      );
   }

   private String syncLabel() {
      return this.manager.isSyncConnected() ? "Connected (Nocturne Live Sync)" : "Connecting...";
   }
}
