package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.glint.CustomGlintColor;
import dev.nocturne.client.glint.CustomGlintController;
import dev.nocturne.client.glint.GlintTargetMode;
import dev.nocturne.client.gui.widget.GlintGalleryWidget;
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
import net.minecraft.client.Minecraft;

public final class CustomGlintModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "custom_glint";
   }

   @Override
   public String name() {
      return "Custom Glint";
   }

   @Override
   public String subtitle() {
      return "Visual enchantment glint gallery & fine-tuning for items and armor";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isCustomGlintEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setCustomGlintEnabled(enabled);
      CustomGlintController.applyNow(Minecraft.getInstance());
   }

   @Override
   public void onClientTick(Minecraft client) {
      CustomGlintController.ensureApplied(client);
   }

   @Override
   public void onWorldJoin(Minecraft client) {
      CustomGlintController.markDirty();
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
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Custom Glint", this.config::isCustomGlintEnabled, false, this::setEnabled).build();
      enableOpt.stampSource(this.name(), false);
      Option<GlintTargetMode> targetOpt = new SimpleOptionBuilder<>(
            "Gallery Applies To", this.config::getCustomGlintTargetMode, GlintTargetMode.BOTH, this.config::setCustomGlintTargetMode, GlintTargetMode.class
         )
         .build();
      targetOpt.stampSource(this.name(), false);
      Option<Boolean> tintOpt = Options.ofBoolean("Custom Color Tint", this.config::isCustomGlintTintEnabled, false, v -> {
         this.config.setCustomGlintTintEnabled(v);
         CustomGlintController.applyNow(Minecraft.getInstance());
      }).build();
      tintOpt.stampSource(this.name(), false);
      Option<CustomGlintColor> colorOpt = new SimpleOptionBuilder<>("Tint Color", this.config::getCustomGlintColor, CustomGlintColor.CYAN, v -> {
         this.config.setCustomGlintColor(v);
         CustomGlintController.applyNow(Minecraft.getInstance());
      }, CustomGlintColor.class).build();
      colorOpt.stampSource(this.name(), false);
      Option<Number> intensityOpt = Options.<Number>ofNumber("Glint Intensity", () -> (double)this.config.getCustomGlintIntensity(), 1.35, v -> {
         this.config.setCustomGlintIntensity(v.floatValue());
         CustomGlintController.applyNow(Minecraft.getInstance());
      }).range(0.25, 2.5, 0.05).build();
      intensityOpt.stampSource(this.name(), false);
      Option<Number> contrastOpt = Options.<Number>ofNumber("Glint Contrast", () -> (double)this.config.getCustomGlintContrast(), 1.0, v -> {
         this.config.setCustomGlintContrast(v.floatValue());
         CustomGlintController.applyNow(Minecraft.getInstance());
      }).range(0.5, 2.0, 0.05).build();
      contrastOpt.stampSource(this.name(), false);
      Option<Number> saturationOpt = Options.<Number>ofNumber("Glint Saturation", () -> (double)this.config.getCustomGlintSaturation(), 1.0, v -> {
         this.config.setCustomGlintSaturation(v.floatValue());
         CustomGlintController.applyNow(Minecraft.getInstance());
      }).range(0.0, 1.8, 0.05).build();
      saturationOpt.stampSource(this.name(), false);
      Option<Boolean> bloomOpt = Options.ofBoolean("Enable Bloom", this.config::isCustomGlintBloomEnabled, true, this.config::setCustomGlintBloomEnabled)
         .build();
      bloomOpt.stampSource(this.name(), false);
      Option<Number> bloomIntensityOpt = Options.<Number>ofNumber(
            "Bloom Intensity", () -> (double)this.config.getCustomGlintBloomIntensity(), 1.25, v -> this.config.setCustomGlintBloomIntensity(v.floatValue())
         )
         .range(0.1, 3.0, 0.05)
         .build();
      bloomIntensityOpt.stampSource(this.name(), false);
      Option<Number> bloomSpreadOpt = Options.<Number>ofNumber(
            "Bloom Spread", () -> (double)this.config.getCustomGlintBloomSpread(), 45.0, v -> this.config.setCustomGlintBloomSpread(v.intValue())
         )
         .range(10.0, 100.0, 5.0)
         .build();
      bloomSpreadOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(targetOpt);
      trackedOptions.add(tintOpt);
      trackedOptions.add(colorOpt);
      trackedOptions.add(intensityOpt);
      trackedOptions.add(contrastOpt);
      trackedOptions.add(saturationOpt);
      trackedOptions.add(bloomOpt);
      trackedOptions.add(bloomIntensityOpt);
      trackedOptions.add(bloomSpreadOpt);
      OptionGroupHeaderWidget tuneCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Glint Tuning", x, y, w, groupHeaderH));
      tuneCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      tuneCard.addRow(
         scrollPanel.addChild(
            0,
            targetOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(targetOpt, ctx, x, y, w, rowHeight, GlintTargetMode::getDisplayName, GlintTargetMode::next, null)
         )
      );
      tuneCard.addRow(scrollPanel.addChild(0, tintOpt, (x, y, w) -> new BooleanOptionWidget(tintOpt, ctx, x, y, w, rowHeight)));
      tuneCard.addRow(
         scrollPanel.addChild(
            0,
            colorOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               colorOpt, ctx, x, y, w, rowHeight, CustomGlintColor::getDisplayName, CustomGlintColor::next, CustomGlintColor::getArgb
            )
         )
      );
      tuneCard.addRow(scrollPanel.addChild(0, intensityOpt, (x, y, w) -> new NumberOptionWidget(intensityOpt, ctx, x, y, w, rowHeight)));
      tuneCard.addRow(scrollPanel.addChild(0, contrastOpt, (x, y, w) -> new NumberOptionWidget(contrastOpt, ctx, x, y, w, rowHeight)));
      tuneCard.addRow(scrollPanel.addChild(0, saturationOpt, (x, y, w) -> new NumberOptionWidget(saturationOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget bloomCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Glint Bloom", x, y, w, groupHeaderH));
      bloomCard.addRow(scrollPanel.addChild(0, bloomOpt, (x, y, w) -> new BooleanOptionWidget(bloomOpt, ctx, x, y, w, rowHeight)));
      bloomCard.addRow(scrollPanel.addChild(0, bloomIntensityOpt, (x, y, w) -> new NumberOptionWidget(bloomIntensityOpt, ctx, x, y, w, rowHeight)));
      bloomCard.addRow(scrollPanel.addChild(0, bloomSpreadOpt, (x, y, w) -> new NumberOptionWidget(bloomSpreadOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget galleryCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Glint Gallery", x, y, w, groupHeaderH));
      galleryCard.addRow(scrollPanel.addChild(0, galleryOpt, (x, y, w) -> new GlintGalleryWidget(galleryOpt, ctx, x, y, w, rowHeight)));
   }
}
