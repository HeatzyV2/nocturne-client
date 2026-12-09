package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.crosshair.CrosshairColor;
import dev.nocturne.client.crosshair.CrosshairStyle;
import dev.nocturne.client.gui.widget.CrosshairPreviewWidget;
import dev.nocturne.client.gui.widget.NocturneCycleOptionWidget;
import dev.nocturne.client.module.NocturneModule;
import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.types.BooleanOptionWidget;
import main.walksy.lib.core.gui.widget.options.types.NumberOptionWidget;

public final class CrosshairModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "crosshair";
   }

   @Override
   public String name() {
      return "Crosshair";
   }

   @Override
   public String subtitle() {
      return "Custom crosshairs (Nocturne logo, Sword, Pistol, $, €) & colors";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isCrosshairEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setCrosshairEnabled(enabled);
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Custom Crosshair", this.config::isCrosshairEnabled, false, this.config::setCrosshairEnabled)
         .build();
      enableOpt.stampSource(this.name(), false);
      Option<CrosshairStyle> styleOpt = new SimpleOptionBuilder<>(
            "Crosshair Style", this.config::getCrosshairStyle, CrosshairStyle.NOCTURNE, this.config::setCrosshairStyle, CrosshairStyle.class
         )
         .build();
      styleOpt.stampSource(this.name(), false);
      Option<CrosshairColor> colorOpt = new SimpleOptionBuilder<>(
            "Crosshair Color", this.config::getCrosshairColor, CrosshairColor.PURE_WHITE, this.config::setCrosshairColor, CrosshairColor.class
         )
         .build();
      colorOpt.stampSource(this.name(), false);
      Option<Number> scaleOpt = Options.<Number>ofNumber(
            "Crosshair Size", () -> (double)this.config.getCrosshairScale(), 1.0, v -> this.config.setCrosshairScale(v.floatValue())
         )
         .range(0.5, 2.5, 0.05)
         .build();
      scaleOpt.stampSource(this.name(), false);
      Option<Number> opacityOpt = Options.<Number>ofNumber(
            "Crosshair Opacity", () -> (double)this.config.getCrosshairOpacity(), 0.95, v -> this.config.setCrosshairOpacity(v.floatValue())
         )
         .range(0.25, 1.0, 0.05)
         .build();
      opacityOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(styleOpt);
      trackedOptions.add(colorOpt);
      trackedOptions.add(scaleOpt);
      trackedOptions.add(opacityOpt);
      Option<Object> previewOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      previewOpt.stampSource(this.name(), false);
      OptionGroupHeaderWidget previewCard = scrollPanel.addChild(
         0, (x, y, w) -> new OptionGroupHeaderWidget("Live Preview & Quick Pick", x, y, w, groupHeaderH)
      );
      previewCard.addRow(scrollPanel.addChild(0, previewOpt, (x, y, w) -> new CrosshairPreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget card = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Crosshair Settings", x, y, w, groupHeaderH));
      card.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      card.addRow(
         scrollPanel.addChild(
            0,
            styleOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(styleOpt, ctx, x, y, w, rowHeight, CrosshairStyle::getDisplayName, CrosshairStyle::next, null)
         )
      );
      card.addRow(
         scrollPanel.addChild(
            0,
            colorOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               colorOpt, ctx, x, y, w, rowHeight, CrosshairColor::getDisplayName, CrosshairColor::next, CrosshairColor::getArgb
            )
         )
      );
      card.addRow(scrollPanel.addChild(0, scaleOpt, (x, y, w) -> new NumberOptionWidget(scaleOpt, ctx, x, y, w, rowHeight)));
      card.addRow(scrollPanel.addChild(0, opacityOpt, (x, y, w) -> new NumberOptionWidget(opacityOpt, ctx, x, y, w, rowHeight)));
   }
}
