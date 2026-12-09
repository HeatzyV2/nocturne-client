package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.widget.KnifeGalleryWidget;
import dev.nocturne.client.knife.CustomKnifeController;
import dev.nocturne.client.module.NocturneModule;
import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.types.BooleanOptionWidget;
import net.minecraft.client.Minecraft;

public final class CustomKnifeModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "custom_knife";
   }

   @Override
   public String name() {
      return "Custom Knife";
   }

   @Override
   public String subtitle() {
      return "22 CS2 3D knives + 3 Nocturne originals with draw, slash & inspect animations";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isCustomKnifeEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setCustomKnifeEnabled(enabled);
   }

   @Override
   public void onClientTick(Minecraft client) {
      CustomKnifeController.getInstance().tick(client);
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Object> galleryOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      galleryOpt.stampSource(this.name(), false);
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Custom Knife", this.config::isCustomKnifeEnabled, false, this.config::setCustomKnifeEnabled)
         .build();
      enableOpt.stampSource(this.name(), false);
      Option<Boolean> sfxOpt = Options.ofBoolean("CS2 Knife SFX", this.config::isCustomKnifeSfxEnabled, true, this.config::setCustomKnifeSfxEnabled).build();
      sfxOpt.stampSource(this.name(), false);
      Option<Integer> inspectKeyOpt = new SimpleOptionBuilder<>(
            "Inspect Animation Key", this.config::getCustomKnifeInspectKey, 71, this.config::setCustomKnifeInspectKey, Integer.class
         )
         .build();
      inspectKeyOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(sfxOpt);
      trackedOptions.add(inspectKeyOpt);
      OptionGroupHeaderWidget settingsCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Knife Settings", x, y, w, groupHeaderH));
      settingsCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(scrollPanel.addChild(0, sfxOpt, (x, y, w) -> new BooleanOptionWidget(sfxOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget galleryCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Knife Catalogue", x, y, w, groupHeaderH));
      galleryCard.addRow(scrollPanel.addChild(0, galleryOpt, (x, y, w) -> new KnifeGalleryWidget(galleryOpt, ctx, x, y, w, rowHeight)));
   }
}
