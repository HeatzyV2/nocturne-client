package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.widget.SkyGalleryWidget;
import dev.nocturne.client.gui.widget.NocturneCycleOptionWidget;
import dev.nocturne.client.module.NocturneModule;
import dev.nocturne.client.sky.CustomWeatherMode;
import dev.nocturne.client.sky.CustomWeatherParticleManager;
import dev.nocturne.client.sky.LyricsFlowWeatherRenderer;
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

public final class CustomSkyModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "custom_sky";
   }

   @Override
   public String name() {
      return "Custom Sky";
   }

   @Override
   public String subtitle() {
      return "Animated 360° panoramic skies, fluid atmosphere & custom weather";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isCustomSkyEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setCustomSkyEnabled(enabled);
   }

   @Override
   public void init() {
      LyricsFlowWeatherRenderer.register();
   }

   @Override
   public void onClientTick(Minecraft client) {
      CustomWeatherParticleManager.tick(client);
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
      Option<Boolean> enableSkyOpt = Options.ofBoolean("Enable Custom Sky", this.config::isCustomSkyEnabled, false, this.config::setCustomSkyEnabled).build();
      enableSkyOpt.stampSource(this.name(), false);
      Option<Boolean> fluidOpt = Options.ofBoolean("Fluid Sky Effects", this.config::isSkyFluidEffects, true, this.config::setSkyFluidEffects).build();
      fluidOpt.stampSource(this.name(), false);
      Option<Number> speedOpt = Options.<Number>ofNumber(
            "Sky Animation Speed", () -> (double)this.config.getSkyAnimationSpeed(), 1.0, v -> this.config.setSkyAnimationSpeed(v.floatValue())
         )
         .range(0.0, 3.0, 0.1)
         .build();
      speedOpt.stampSource(this.name(), false);
      Option<CustomWeatherMode> weatherOpt = new SimpleOptionBuilder<>(
            "Custom Weather", this.config::getCustomWeatherMode, CustomWeatherMode.SERVER, this.config::setCustomWeatherMode, CustomWeatherMode.class
         )
         .build();
      weatherOpt.stampSource(this.name(), false);
      trackedOptions.add(enableSkyOpt);
      trackedOptions.add(fluidOpt);
      trackedOptions.add(speedOpt);
      trackedOptions.add(weatherOpt);
      OptionGroupHeaderWidget galleryCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("Sky Gallery", x, y, w, groupHeaderH));
      galleryCard.addRow(scrollPanel.addChild(0, galleryOpt, (x, y, w) -> new SkyGalleryWidget(galleryOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget animCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Atmosphere", x, y, w, groupHeaderH));
      animCard.addRow(scrollPanel.addChild(0, enableSkyOpt, (x, y, w) -> new BooleanOptionWidget(enableSkyOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, fluidOpt, (x, y, w) -> new BooleanOptionWidget(fluidOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, speedOpt, (x, y, w) -> new NumberOptionWidget(speedOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget weatherCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Custom Weather", x, y, w, groupHeaderH));
      weatherCard.addRow(
         scrollPanel.addChild(
            0,
            weatherOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               weatherOpt, ctx, x, y, w, rowHeight, CustomWeatherMode::getDisplayName, CustomWeatherMode::next, mode -> {
                  return switch (mode) {
                     case CLEAR -> -11930;
                     case RAIN -> -11094785;
                     case THUNDER -> -6591489;
                     case SNOW, BLIZZARD -> -2099969;
                     case EMBERS -> -34243;
                     case PETALS -> -18210;
                     case FIREFLIES -> -1507472;
                     default -> -7564120;
                  };
               }
            )
         )
      );
   }
}
