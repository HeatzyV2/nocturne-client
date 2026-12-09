package dev.nocturne.client.module.impl;

import dev.nocturne.client.aura.AuraColor;
import dev.nocturne.client.aura.AuraRenderer;
import dev.nocturne.client.aura.AuraStyle;
import dev.nocturne.client.aura.AuraTargetMode;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.widget.AuraPreviewWidget;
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

public final class AuraModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "aura";
   }

   @Override
   public String name() {
      return "Aura";
   }

   @Override
   public String subtitle() {
      return "Luminous 3D particle auras around you and other players";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public void init() {
      AuraRenderer.register();
   }

   @Override
   public boolean isEnabled() {
      return this.config.isAuraEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setAuraEnabled(enabled);
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Aura", this.config::isAuraEnabled, false, this.config::setAuraEnabled).build();
      enableOpt.stampSource(this.name(), false);
      Option<AuraStyle> styleOpt = new SimpleOptionBuilder<>(
            "Aura Style", this.config::getAuraStyle, AuraStyle.GLOWING_ORBS, this.config::setAuraStyle, AuraStyle.class
         )
         .build();
      styleOpt.stampSource(this.name(), false);
      Option<AuraTargetMode> targetOpt = new SimpleOptionBuilder<>(
            "Target Players", this.config::getAuraTargetMode, AuraTargetMode.SELF, this.config::setAuraTargetMode, AuraTargetMode.class
         )
         .build();
      targetOpt.stampSource(this.name(), false);
      Option<Boolean> firstPersonOpt = Options.ofBoolean(
            "Show in First Person", this.config::isAuraShowInFirstPerson, true, this.config::setAuraShowInFirstPerson
         )
         .build();
      firstPersonOpt.stampSource(this.name(), false);
      Option<AuraColor> colorOpt = new SimpleOptionBuilder<>(
            "Aura Color", this.config::getAuraColor, AuraColor.NEON_CYAN, this.config::setAuraColor, AuraColor.class
         )
         .build();
      colorOpt.stampSource(this.name(), false);
      Option<Number> customROpt = Options.<Number>ofNumber("RGB — Red", () -> (double)this.config.getAuraCustomR(), 255.0, v -> {
         this.config.setAuraCustomR(v.intValue());
         if (this.config.getAuraColor() != AuraColor.CUSTOM) {
            this.config.setAuraColor(AuraColor.CUSTOM);
         }
      }).range(0.0, 255.0, 1.0).build();
      customROpt.stampSource(this.name(), false);
      Option<Number> customGOpt = Options.<Number>ofNumber("RGB — Green", () -> (double)this.config.getAuraCustomG(), 46.0, v -> {
         this.config.setAuraCustomG(v.intValue());
         if (this.config.getAuraColor() != AuraColor.CUSTOM) {
            this.config.setAuraColor(AuraColor.CUSTOM);
         }
      }).range(0.0, 255.0, 1.0).build();
      customGOpt.stampSource(this.name(), false);
      Option<Number> customBOpt = Options.<Number>ofNumber("RGB — Blue", () -> (double)this.config.getAuraCustomB(), 77.0, v -> {
         this.config.setAuraCustomB(v.intValue());
         if (this.config.getAuraColor() != AuraColor.CUSTOM) {
            this.config.setAuraColor(AuraColor.CUSTOM);
         }
      }).range(0.0, 255.0, 1.0).build();
      customBOpt.stampSource(this.name(), false);
      Option<Number> countOpt = Options.<Number>ofNumber(
            "Orb Count", () -> (double)this.config.getAuraOrbCount(), 6.0, v -> this.config.setAuraOrbCount(v.intValue())
         )
         .range(3.0, 12.0, 1.0)
         .build();
      countOpt.stampSource(this.name(), false);
      Option<Number> radiusOpt = Options.<Number>ofNumber(
            "Orbit Radius", () -> (double)this.config.getAuraOrbitRadius(), 0.95, v -> this.config.setAuraOrbitRadius(v.floatValue())
         )
         .range(0.55, 1.8, 0.05)
         .build();
      radiusOpt.stampSource(this.name(), false);
      Option<Number> speedOpt = Options.<Number>ofNumber(
            "Rotation Speed", () -> (double)this.config.getAuraOrbitSpeed(), 1.1, v -> this.config.setAuraOrbitSpeed(v.floatValue())
         )
         .range(0.3, 3.0, 0.1)
         .build();
      speedOpt.stampSource(this.name(), false);
      Option<Number> sizeOpt = Options.<Number>ofNumber(
            "Orb Size", () -> (double)this.config.getAuraOrbSize(), 1.0, v -> this.config.setAuraOrbSize(v.floatValue())
         )
         .range(0.5, 2.0, 0.05)
         .build();
      sizeOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(styleOpt);
      trackedOptions.add(targetOpt);
      trackedOptions.add(firstPersonOpt);
      trackedOptions.add(colorOpt);
      trackedOptions.add(customROpt);
      trackedOptions.add(customGOpt);
      trackedOptions.add(customBOpt);
      trackedOptions.add(countOpt);
      trackedOptions.add(radiusOpt);
      trackedOptions.add(speedOpt);
      trackedOptions.add(sizeOpt);
      Option<Object> previewOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      previewOpt.stampSource(this.name(), false);
      OptionGroupHeaderWidget previewCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("3D Preview & Aura Styles", x, y, w, groupHeaderH));
      previewCard.addRow(scrollPanel.addChild(0, previewOpt, (x, y, w) -> new AuraPreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget mainCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("General Settings", x, y, w, groupHeaderH));
      mainCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      mainCard.addRow(
         scrollPanel.addChild(
            0, styleOpt, (x, y, w) -> new NocturneCycleOptionWidget<>(styleOpt, ctx, x, y, w, rowHeight, AuraStyle::getDisplayName, AuraStyle::next, null)
         )
      );
      mainCard.addRow(
         scrollPanel.addChild(
            0,
            targetOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(targetOpt, ctx, x, y, w, rowHeight, AuraTargetMode::getDisplayName, AuraTargetMode::next, null)
         )
      );
      mainCard.addRow(scrollPanel.addChild(0, firstPersonOpt, (x, y, w) -> new BooleanOptionWidget(firstPersonOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget colorCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Color", x, y, w, groupHeaderH));
      colorCard.addRow(
         scrollPanel.addChild(
            0,
            colorOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               colorOpt, ctx, x, y, w, rowHeight, AuraColor::getDisplayName, AuraColor::next, AuraColor::getPreviewArgb
            )
         )
      );
      colorCard.addRow(scrollPanel.addChild(0, customROpt, (x, y, w) -> new NumberOptionWidget(customROpt, ctx, x, y, w, rowHeight)));
      colorCard.addRow(scrollPanel.addChild(0, customGOpt, (x, y, w) -> new NumberOptionWidget(customGOpt, ctx, x, y, w, rowHeight)));
      colorCard.addRow(scrollPanel.addChild(0, customBOpt, (x, y, w) -> new NumberOptionWidget(customBOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget orbsCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Glowing Orbs", x, y, w, groupHeaderH));
      orbsCard.addRow(scrollPanel.addChild(0, countOpt, (x, y, w) -> new NumberOptionWidget(countOpt, ctx, x, y, w, rowHeight)));
      orbsCard.addRow(scrollPanel.addChild(0, radiusOpt, (x, y, w) -> new NumberOptionWidget(radiusOpt, ctx, x, y, w, rowHeight)));
      orbsCard.addRow(scrollPanel.addChild(0, speedOpt, (x, y, w) -> new NumberOptionWidget(speedOpt, ctx, x, y, w, rowHeight)));
      orbsCard.addRow(scrollPanel.addChild(0, sizeOpt, (x, y, w) -> new NumberOptionWidget(sizeOpt, ctx, x, y, w, rowHeight)));
   }
}
