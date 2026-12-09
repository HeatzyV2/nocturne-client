package dev.nocturne.client.module.impl;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.widget.LyricsFontCatalogueWidget;
import dev.nocturne.client.gui.widget.LyricsPreviewWidget;
import dev.nocturne.client.gui.widget.NocturneCycleOptionWidget;
import dev.nocturne.client.gui.widget.NocturneInfoRowWidget;
import dev.nocturne.client.module.NocturneModule;
import dev.nocturne.client.spotify.LyricLayoutMode;
import dev.nocturne.client.spotify.LyricMotion;
import dev.nocturne.client.spotify.LyricsColorPreset;
import dev.nocturne.client.spotify.LyricsFontStyle;
import dev.nocturne.client.spotify.SpotifyHudPosition;
import dev.nocturne.client.spotify.SpotifySyncManager;
import dev.nocturne.client.spotify.WindowsSpotifyReader;
import dev.nocturne.client.spotify.WorldLyricsRenderer;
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

public final class SpotifyHudModule implements NocturneModule {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();

   @Override
   public String id() {
      return "spotify_hud";
   }

   @Override
   public String name() {
      return "Spotify HUD";
   }

   @Override
   public String subtitle() {
      return "Now-playing card with album art, controls & synced karaoke lyrics, plus 3D world lyrics";
   }

   @Override
   public NocturneModule.Category category() {
      return NocturneModule.Category.MODULES;
   }

   @Override
   public boolean isEnabled() {
      return this.config.isSpotifyHudEnabled();
   }

   @Override
   public void setEnabled(boolean enabled) {
      this.config.setSpotifyHudEnabled(enabled);
      if (!enabled) {
         WorldLyricsRenderer.getInstance().clear();
      }
   }

   @Override
   public void init() {
      SpotifySyncManager.getInstance().start();
   }

   @Override
   public void onClientTick(Minecraft client) {
      SpotifySyncManager.getInstance().tickClient();
   }

   @Override
   public void onWorldDisconnect(Minecraft client) {
      WorldLyricsRenderer.getInstance().clear();
   }

   @Override
   public void saveConfig() {
      this.config.save();
   }

   @Override
   public void buildSettings(ScrollPanel scrollPanel, RowContext ctx, float uiScale, int rowHeight, int cardGap, List<Option<?>> trackedOptions) {
      int groupHeaderH = Math.round(14.0F * uiScale);
      Option<Object> previewOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      previewOpt.stampSource(this.name(), false);
      Option<Boolean> worldLyricsOpt = Options.ofBoolean("3D World Lyrics", this.config::isSpotifyWorldLyricsEnabled, true, v -> {
         this.config.setSpotifyWorldLyricsEnabled(v);
         if (!v) {
            WorldLyricsRenderer.getInstance().clear();
         }
      }).build();
      worldLyricsOpt.stampSource(this.name(), false);
      Option<LyricLayoutMode> layoutOpt = new SimpleOptionBuilder<>(
            "Lyrics Layout", this.config::getSpotifyLayoutMode, LyricLayoutMode.LINE, this.config::setSpotifyLayoutMode, LyricLayoutMode.class
         )
         .build();
      layoutOpt.stampSource(this.name(), false);
      Option<LyricMotion.Appear> appearOpt = new SimpleOptionBuilder<>(
            "Appear Animation", this.config::getSpotifyAppearAnim, LyricMotion.Appear.WAVE, this.config::setSpotifyAppearAnim, LyricMotion.Appear.class
         )
         .build();
      appearOpt.stampSource(this.name(), false);
      Option<LyricMotion.Idle> idleOpt = new SimpleOptionBuilder<>(
            "Idle Animation", this.config::getSpotifyIdleAnim, LyricMotion.Idle.WAVE, this.config::setSpotifyIdleAnim, LyricMotion.Idle.class
         )
         .build();
      idleOpt.stampSource(this.name(), false);
      Option<LyricMotion.Disappear> disappearOpt = new SimpleOptionBuilder<>(
            "Disappear Animation",
            this.config::getSpotifyDisappearAnim,
            LyricMotion.Disappear.FADE,
            this.config::setSpotifyDisappearAnim,
            LyricMotion.Disappear.class
         )
         .build();
      disappearOpt.stampSource(this.name(), false);
      Option<LyricsFontStyle> fontOpt = new SimpleOptionBuilder<>(
            "Font", this.config::getSpotifyLyricsFont, LyricsFontStyle.MONTSERRAT, this.config::setSpotifyLyricsFont, LyricsFontStyle.class
         )
         .build();
      fontOpt.stampSource(this.name(), false);
      Option<LyricsColorPreset> colorOpt = new SimpleOptionBuilder<>(
            "Color", this.config::getSpotifyLyricsColor, LyricsColorPreset.PURE_WHITE, this.config::setSpotifyLyricsColor, LyricsColorPreset.class
         )
         .build();
      colorOpt.stampSource(this.name(), false);
      Option<Boolean> glowOpt = Options.ofBoolean("Glow", this.config::isSpotifyLyricsGlow, true, this.config::setSpotifyLyricsGlow).build();
      glowOpt.stampSource(this.name(), false);
      Option<Boolean> dynamicWordsOpt = Options.ofBoolean(
            "Dynamic Word Sizes & Colors", this.config::isSpotifyLyricsDynamicWords, false, this.config::setSpotifyLyricsDynamicWords
         )
         .build();
      dynamicWordsOpt.stampSource(this.name(), false);
      Option<Boolean> musicNotesOpt = Options.ofBoolean(
            "Instrumental Music Notes", this.config::isSpotifyLyricsMusicNotes, true, this.config::setSpotifyLyricsMusicNotes
         )
         .build();
      musicNotesOpt.stampSource(this.name(), false);
      Option<Number> lyricsScaleOpt = Options.<Number>ofNumber(
            "Lyrics Size", () -> (double)this.config.getSpotifyLyricsScale(), 1.0, v -> this.config.setSpotifyLyricsScale(v.floatValue())
         )
         .range(0.6, 1.8, 0.05)
         .build();
      lyricsScaleOpt.stampSource(this.name(), false);
      Option<Boolean> uppercaseOpt = Options.ofBoolean("Uppercase", this.config::isSpotifyLyricsUppercase, false, this.config::setSpotifyLyricsUppercase)
         .build();
      uppercaseOpt.stampSource(this.name(), false);
      Option<Boolean> followOpt = Options.ofBoolean("Follow Player", this.config::isSpotifyLyricsFollowPlayer, true, this.config::setSpotifyLyricsFollowPlayer)
         .build();
      followOpt.stampSource(this.name(), false);
      Option<String> statusOpt = new SimpleOptionBuilder<>("Spotify Session", this::resolveStatusLabel, "", null, String.class).build();
      statusOpt.stampSource(this.name(), false);
      Option<Boolean> enableOpt = Options.ofBoolean("Enable Spotify HUD", this.config::isSpotifyHudEnabled, true, this::setEnabled).build();
      enableOpt.stampSource(this.name(), false);
      Option<Boolean> showCardOpt = Options.ofBoolean("Show HUD Card", this.config::isSpotifyShowHudCard, true, this.config::setSpotifyShowHudCard).build();
      showCardOpt.stampSource(this.name(), false);
      Option<Boolean> showBarOpt = Options.ofBoolean("Show Progress Bar", this.config::isSpotifyShowProgressBar, true, this.config::setSpotifyShowProgressBar)
         .build();
      showBarOpt.stampSource(this.name(), false);
      Option<SpotifyHudPosition> posOpt = new SimpleOptionBuilder<>(
            "HUD Corner Preset", this.config::getSpotifyHudPosition, SpotifyHudPosition.TOP_LEFT, this.config::setSpotifyHudPosition, SpotifyHudPosition.class
         )
         .build();
      posOpt.stampSource(this.name(), false);
      Option<Number> hudScaleOpt = Options.<Number>ofNumber(
            "HUD Scale", () -> (double)this.config.getSpotifyHudScale(), 1.0, v -> this.config.setSpotifyHudScale(v.floatValue())
         )
         .range(0.4, 1.5, 0.05)
         .build();
      hudScaleOpt.stampSource(this.name(), false);
      Option<Boolean> cardLyricsOpt = Options.ofBoolean("Lyrics In Card", this.config::isSpotifyHudLyrics, true, this.config::setSpotifyHudLyrics).build();
      cardLyricsOpt.stampSource(this.name(), false);
      Option<Number> cardLinesOpt = Options.<Number>ofNumber(
            "Lyric Lines", () -> (double)this.config.getSpotifyHudLyricLines(), 2.0, v -> this.config.setSpotifyHudLyricLines(Math.round(v.floatValue()))
         )
         .range(1.0, 3.0, 1.0)
         .build();
      cardLinesOpt.stampSource(this.name(), false);
      Option<String> editHintOpt = new SimpleOptionBuilder<>("Move / Resize", () -> "Open the chat and drag the card", "", null, String.class).build();
      editHintOpt.stampSource(this.name(), false);
      trackedOptions.add(cardLyricsOpt);
      trackedOptions.add(cardLinesOpt);
      trackedOptions.add(worldLyricsOpt);
      trackedOptions.add(layoutOpt);
      trackedOptions.add(appearOpt);
      trackedOptions.add(idleOpt);
      trackedOptions.add(disappearOpt);
      trackedOptions.add(fontOpt);
      trackedOptions.add(colorOpt);
      trackedOptions.add(glowOpt);
      trackedOptions.add(dynamicWordsOpt);
      trackedOptions.add(musicNotesOpt);
      trackedOptions.add(lyricsScaleOpt);
      trackedOptions.add(uppercaseOpt);
      trackedOptions.add(followOpt);
      trackedOptions.add(enableOpt);
      trackedOptions.add(showCardOpt);
      trackedOptions.add(showBarOpt);
      trackedOptions.add(posOpt);
      trackedOptions.add(hudScaleOpt);
      Option<Object> fontCatOpt = new SimpleOptionBuilder<>("", () -> null, null, null, Object.class).build();
      fontCatOpt.stampSource(this.name(), false);
      OptionGroupHeaderWidget previewCard = scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("", x, y, w, 0));
      previewCard.addRow(scrollPanel.addChild(0, previewOpt, (x, y, w) -> new LyricsPreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget quickCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Quick Setup", x, y, w, groupHeaderH));
      quickCard.addRow(
         scrollPanel.addChild(
            0, statusOpt, (x, y, w) -> new NocturneInfoRowWidget(statusOpt, ctx, x, y, w, rowHeight, this::resolveStatusLabel, this::resolveStatusColor)
         )
      );
      quickCard.addRow(scrollPanel.addChild(0, enableOpt, (x, y, w) -> new BooleanOptionWidget(enableOpt, ctx, x, y, w, rowHeight)));
      quickCard.addRow(scrollPanel.addChild(0, worldLyricsOpt, (x, y, w) -> new BooleanOptionWidget(worldLyricsOpt, ctx, x, y, w, rowHeight)));
      quickCard.addRow(
         scrollPanel.addChild(
            0,
            layoutOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(layoutOpt, ctx, x, y, w, rowHeight, LyricLayoutMode::getDisplayName, LyricLayoutMode::next, null)
         )
      );
      quickCard.addRow(
         scrollPanel.addChild(
            0,
            colorOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               colorOpt, ctx, x, y, w, rowHeight, LyricsColorPreset::getDisplayName, LyricsColorPreset::next, LyricsColorPreset::getActiveArgb
            )
         )
      );
      OptionGroupHeaderWidget fontCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Font Catalogue", x, y, w, groupHeaderH));
      fontCard.addRow(scrollPanel.addChild(0, fontCatOpt, (x, y, w) -> new LyricsFontCatalogueWidget(fontCatOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget animCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Motion & Styling", x, y, w, groupHeaderH));
      animCard.addRow(
         scrollPanel.addChild(
            0,
            appearOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(appearOpt, ctx, x, y, w, rowHeight, LyricMotion.Appear::getDisplayName, LyricMotion.Appear::next, null)
         )
      );
      animCard.addRow(
         scrollPanel.addChild(
            0,
            idleOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(idleOpt, ctx, x, y, w, rowHeight, LyricMotion.Idle::getDisplayName, LyricMotion.Idle::next, null)
         )
      );
      animCard.addRow(
         scrollPanel.addChild(
            0,
            disappearOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(
               disappearOpt, ctx, x, y, w, rowHeight, LyricMotion.Disappear::getDisplayName, LyricMotion.Disappear::next, null
            )
         )
      );
      animCard.addRow(scrollPanel.addChild(0, glowOpt, (x, y, w) -> new BooleanOptionWidget(glowOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, lyricsScaleOpt, (x, y, w) -> new NumberOptionWidget(lyricsScaleOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, dynamicWordsOpt, (x, y, w) -> new BooleanOptionWidget(dynamicWordsOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, uppercaseOpt, (x, y, w) -> new BooleanOptionWidget(uppercaseOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, musicNotesOpt, (x, y, w) -> new BooleanOptionWidget(musicNotesOpt, ctx, x, y, w, rowHeight)));
      animCard.addRow(scrollPanel.addChild(0, followOpt, (x, y, w) -> new BooleanOptionWidget(followOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget hudCard = scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("Player HUD Card", x, y, w, groupHeaderH));
      hudCard.addRow(scrollPanel.addChild(0, showCardOpt, (x, y, w) -> new BooleanOptionWidget(showCardOpt, ctx, x, y, w, rowHeight)));
      hudCard.addRow(scrollPanel.addChild(0, showBarOpt, (x, y, w) -> new BooleanOptionWidget(showBarOpt, ctx, x, y, w, rowHeight)));
      hudCard.addRow(scrollPanel.addChild(0, cardLyricsOpt, (x, y, w) -> new BooleanOptionWidget(cardLyricsOpt, ctx, x, y, w, rowHeight)));
      hudCard.addRow(scrollPanel.addChild(0, cardLinesOpt, (x, y, w) -> new NumberOptionWidget(cardLinesOpt, ctx, x, y, w, rowHeight)));
      hudCard.addRow(
         scrollPanel.addChild(
            0, editHintOpt, (x, y, w) -> new NocturneInfoRowWidget(editHintOpt, ctx, x, y, w, rowHeight, () -> "Open the chat (T) and drag the card", () -> Theme.get().secondaryLabel())
         )
      );
      hudCard.addRow(
         scrollPanel.addChild(
            0,
            posOpt,
            (x, y, w) -> new NocturneCycleOptionWidget<>(posOpt, ctx, x, y, w, rowHeight, SpotifyHudPosition::getDisplayName, SpotifyHudPosition::next, null)
         )
      );
      hudCard.addRow(scrollPanel.addChild(0, hudScaleOpt, (x, y, w) -> new NumberOptionWidget(hudScaleOpt, ctx, x, y, w, rowHeight)));
   }

   private String resolveStatusLabel() {
      WindowsSpotifyReader.Snapshot snap = SpotifySyncManager.getInstance().getSnapshot();
      if (snap == null) {
         return "Spotify not playing";
      }

      String t = snap.title().length() > 24 ? snap.title().substring(0, 21) + "..." : snap.title();
      return (snap.playing() ? "Playing: " : "Paused: ") + t;
   }

   private int resolveStatusColor() {
      WindowsSpotifyReader.Snapshot snap = SpotifySyncManager.getInstance().getSnapshot();
      if (snap == null) {
         return Theme.get().tertiaryLabel();
      } else {
         return snap.playing() ? this.config.getAccent().getArgb() : Theme.get().secondaryLabel();
      }
   }
}
