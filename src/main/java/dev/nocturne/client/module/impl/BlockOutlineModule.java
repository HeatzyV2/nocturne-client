package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.widget.BlockOutlineGalleryWidget;
import dev.nocturne.client.gui.widget.NocturneCycleOptionWidget;
import dev.nocturne.client.module.NocturneModule;
import dev.nocturne.client.outline.BlockOutlineColor;
import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.types.BooleanOptionWidget;
import main.walksy.lib.core.gui.widget.options.types.NumberOptionWidget;

public final class BlockOutlineModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "block_outline";
   }

   @Override
   public String name() {
      return "Block Outline";
   }

   @Override
   public String subtitle() {
      return "Animated 3D block outline styles with live visual preview gallery";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isBlockOutlineEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setBlockOutlineEnabled(enabled);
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
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Block Outline", this.config::isBlockOutlineEnabled, false, this.config::setBlockOutlineEnabled)
         .build();
      enableOpt.stampSource(this.name(), false);
      Option<BlockOutlineColor> colorOpt = new SimpleOptionBuilder<>(
            "Outline Color", this.config::getBlockOutlineColor, BlockOutlineColor.NEON_CYAN, this.config::setBlockOutlineColor, BlockOutlineColor.class
         )
         .build();
      colorOpt.stampSource(this.name(), false);
      Option<Number> widthOpt = Options.<Number>ofNumber(
            "Line Width", () -> (double)this.config.getBlockOutlineWidth(), 2.5, v -> this.config.setBlockOutlineWidth(v.floatValue())
         )
         .range(1.0, 6.0, 0.25)
         .build();
      widthOpt.stampSource(this.name(), false);
      Option<Number> glowOpt = Options.<Number>ofNumber(
            "Glow Intensity", () -> (double)this.config.getBlockOutlineGlowIntensity(), 1.0, v -> this.config.setBlockOutlineGlowIntensity(v.floatValue())
         )
         .range(0.0, 2.0, 0.1)
         .build();
      glowOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(colorOpt);
      trackedOptions.add(widthOpt);
      trackedOptions.add(glowOpt);
      OptionGroupHeaderWidget settingsCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Outline Settings", x, y, w, groupHeaderH));
      settingsCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(
         scrollPanel.addChild(
            0,
            colorOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               colorOpt, ctx, x, y, w, rowHeight, BlockOutlineColor::getDisplayName, BlockOutlineColor::next, BlockOutlineColor::getArgb
            )
         )
      );
      settingsCard.addRow(scrollPanel.addChild(0, widthOpt, (x, y, w) -> new NumberOptionWidget(widthOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(scrollPanel.addChild(0, glowOpt, (x, y, w) -> new NumberOptionWidget(glowOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget galleryCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Outline Styles", x, y, w, groupHeaderH));
      galleryCard.addRow(scrollPanel.addChild(0, galleryOpt, (x, y, w) -> new BlockOutlineGalleryWidget(galleryOpt, ctx, x, y, w, rowHeight)));
   }
}
