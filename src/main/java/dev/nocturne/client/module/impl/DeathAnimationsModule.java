package dev.nocturne.client.module.impl;

import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.gui.AnimationSelectorOptionWidget;
import dev.nocturne.deathfx.gui.DeathFxPreviewWidget;
import dev.nocturne.deathfx.gui.PreviewBlitBridge;
import dev.nocturne.deathfx.gui.PreviewController;
import dev.nocturne.deathfx.render.corpse.DeadPlayerManager;
import dev.nocturne.client.gui.widget.NocturneActionOptionWidget;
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

public final class DeathAnimationsModule implements NocturneModule {
   private final DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
   private final PreviewController preview = PreviewController.getInstance();

   @Override
   public String id() {
      return "death_animations";
   }

   @Override
   public String name() {
      return "Death Animations";
   }

   @Override
   public String subtitle() {
      return "Cinematic 3D death sequences, props & live preview";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setEnabled(enabled);
   }

   @Override
   public void init() {
      DeathAnimationsConfig.getInstance();
   }

   @Override
   public void onClientTick(Minecraft client) {
      DeadPlayerManager.getInstance().tickClient(client);
   }

   @Override
   public void onWorldJoin(Minecraft client) {
      DeadPlayerManager.getInstance().clearAll();
   }

   @Override
   public void onWorldDisconnect(Minecraft client) {
      DeadPlayerManager.getInstance().clearAll();
   }

   @Override
   public void onScreenOpened() {
      this.preview.onScreenOpened();
   }

   @Override
   public void onTabDeselected() {
      PreviewBlitBridge.clear();
   }

   @Override
   public void onReset() {
      this.preview.resetToIdle();
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      Option<PreviewController> previewOpt = new SimpleOptionBuilder<>("3D Preview", () -> this.preview, this.preview, null, PreviewController.class).build();
      previewOpt.stampSource(this.name(), false);
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Death Animations", this.config::isEnabled, true, this.config::setEnabled).build();
      enableOpt.stampSource(this.name(), false);
      Option<DeathAnimationType> animationOpt = new SimpleOptionBuilder<>(
            "Animation", this.config::getSelectedAnimation, DeathAnimationType.GUNSHOT, this.config::setSelectedAnimation, DeathAnimationType.class
         )
         .build();
      animationOpt.stampSource(this.name(), false);
      Option<Boolean> randomOpt = Options.ofBoolean("Random Animation", this.config::isRandomAnimation, false, this.config::setRandomAnimation).build();
      randomOpt.stampSource(this.name(), false);
      Option<Number> speedOpt = Options.<Number>ofNumber(
            "Animation Speed", () -> (double)this.config.getAnimationSpeed(), 1.0, v -> this.config.setAnimationSpeed(v.floatValue())
         )
         .range(0.25, 2.5, 0.05)
         .build();
      speedOpt.stampSource(this.name(), false);
      Option<Runnable> playPreviewOpt = Options.ofButton("Preview Animation", this.preview::playSelectedAnimation).build();
      playPreviewOpt.stampSource(this.name(), false);
      trackedOptions.add(enableOpt);
      trackedOptions.add(animationOpt);
      trackedOptions.add(randomOpt);
      trackedOptions.add(speedOpt);
      int groupHeaderH = Math.round(14.0F * uiScale);
      OptionGroupHeaderWidget previewCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("", x, y, w, 0));
      previewCard.addRow(scrollPanel.addChild(0, previewOpt, (x, y, w) -> new DeathFxPreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget settingsCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Settings", x, y, w, groupHeaderH));
      settingsCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(
         scrollPanel.addChild(
            0, animationOpt, (x, y, w) -> new AnimationSelectorOptionWidget(animationOpt, ctx, x, y, w, rowHeight, this.preview::playSelectedAnimation)
         )
      );
      settingsCard.addRow(scrollPanel.addChild(0, randomOpt, (x, y, w) -> new BooleanOptionWidget(randomOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(scrollPanel.addChild(0, speedOpt, (x, y, w) -> new NumberOptionWidget(speedOpt, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(
         scrollPanel.addChild(
            0,
            playPreviewOpt,
            (x, y, w) -> new NocturneActionOptionWidget(playPreviewOpt, ctx, x, y, w, rowHeight, () -> this.preview.isPlaying() ? "Replay" : "Play")
         )
      );
   }
}
