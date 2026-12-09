package dev.nocturne.client.module.impl;

import dev.nocturne.client.gui.widget.NocturneActionOptionWidget;
import dev.nocturne.client.gui.widget.NocturneInfoRowWidget;
import dev.nocturne.client.hud.OverlayElement;
import dev.nocturne.client.hud.OverlayManager;
import dev.nocturne.client.hud.compat.HudConfig;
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
import main.walksy.lib.core.gui.widget.options.types.NumberOptionWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;

/** Toggles for every HUD readout (FPS, coordinates, keystrokes, armour...), placed from the chat. */
public final class HudElementsModule implements NocturneModule {
   private static final String[][] GROUPS = {
      {"Essentiels", "fps", "coords", "clock", "direction", "biome", "speed", "memory", "perf"},
      {"PvP", "keystrokes", "cps", "armor", "effects", "combo", "reach", "pvpinfo", "cooldowns", "itemcounter", "itemtracker"},
      {"Serveur & monde", "ping", "server", "playtime", "scoreboard", "bossbar", "minimap", "packs", "togglestatus"}
   };

   @Override
   public String id() {
      return "hud_elements";
   }

   @Override
   public String name() {
      return "HUD";
   }

   @Override
   public String subtitle() {
      return "FPS, coordinates, keystrokes, armour, effects & more, moved and resized from the chat";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return HudConfig.get().masterEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      HudConfig.get().setMasterEnabled(enabled);
      HudConfig.get().save();
   }

   @Override
   public void saveConfig() {
      OverlayManager.save();
      HudConfig.get().save();
   }

   @Override
   public void onReset() {
      OverlayManager.resetAll();
      this.saveConfig();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Boolean> masterOpt = Options.ofBoolean("Enable HUD", this::isEnabled, true, this::setEnabled).build();
      masterOpt.stampSource(this.name(), false);
      Option<Number> sizeOpt = Options.<Number>ofNumber("HUD Size", () -> (double)OverlayManager.hudScale(), 2.0, v -> {
         OverlayManager.setHudScale(v.floatValue());
         this.saveConfig();
      }).range(1.0, 4.0, 0.25).build();
      sizeOpt.stampSource(this.name(), false);
      Option<Runnable> editOpt = Options.ofButton("Move / Resize", () -> {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null) {
            mc.setScreen(mc.level != null ? new ChatScreen("", false) : null);
         }
      }).build();
      editOpt.stampSource(this.name(), false);
      Option<Runnable> resetOpt = Options.ofButton("Reset Layout", this::onReset).build();
      resetOpt.stampSource(this.name(), false);
      Option<String> hintOpt = new SimpleOptionBuilder<>("Editor", () -> "Open the chat (T) and drag an element", "", null, String.class).build();
      hintOpt.stampSource(this.name(), false);
      trackedOptions.add(masterOpt);
      trackedOptions.add(sizeOpt);
      OptionGroupHeaderWidget general = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Général", x, y, w, groupHeaderH));
      general.addRow(scrollPanel.addChild(0, masterOpt, (x, y, w) -> new BooleanOptionWidget(masterOpt, ctx, x, y, w, rowHeight)));
      general.addRow(scrollPanel.addChild(0, sizeOpt, (x, y, w) -> new NumberOptionWidget(sizeOpt, ctx, x, y, w, rowHeight)));
      general.addRow(
         scrollPanel.addChild(
            0, hintOpt, (x, y, w) -> new NocturneInfoRowWidget(hintOpt, ctx, x, y, w, rowHeight, () -> "Open the chat (T) and drag an element", () -> Theme.get().secondaryLabel())
         )
      );
      general.addRow(scrollPanel.addChild(0, editOpt, (x, y, w) -> new NocturneActionOptionWidget(editOpt, ctx, x, y, w, rowHeight, () -> "Edit in Chat")));
      general.addRow(scrollPanel.addChild(0, resetOpt, (x, y, w) -> new NocturneActionOptionWidget(resetOpt, ctx, x, y, w, rowHeight, () -> "Reset")));

      for (String[] group : GROUPS) {
         OptionGroupHeaderWidget card = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget(group[0], x, y, w, groupHeaderH));
         for (int i = 1; i < group.length; i++) {
            OverlayElement el = OverlayManager.byId(group[i]);
            if (el == null) {
               continue;
            }

            String moduleId = el.moduleId();
            Option<Boolean> opt = Options.ofBoolean(el.label, () -> HudConfig.get().enabled(moduleId), false, v -> {
               HudConfig.get().setEnabled(moduleId, v);
               HudConfig.get().save();
            }).build();
            opt.stampSource(this.name(), false);
            trackedOptions.add(opt);
            card.addRow(scrollPanel.addChild(0, opt, (x, y, w) -> new BooleanOptionWidget(opt, ctx, x, y, w, rowHeight)));
         }
      }
   }
}
