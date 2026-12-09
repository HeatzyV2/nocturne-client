package dev.nocturne.deathfx.gui;

import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.deathfx.keybind.KeybindManager;
import java.util.List;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.api.config.option.Options;
import main.walksy.lib.api.config.option.builder.SimpleOptionBuilder;
import main.walksy.lib.core.gui.WLScreen;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.animation.ScreenAnimation.Easing;
import main.walksy.lib.core.gui.liquid.LiquidProfile;
import main.walksy.lib.core.gui.liquid.LiquidRect;
import main.walksy.lib.core.gui.liquid.LiquidTransition;
import main.walksy.lib.core.gui.modal.ConfirmPopover;
import main.walksy.lib.core.gui.modal.PopoverHost;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.style.Type;
import main.walksy.lib.core.gui.style.UiStyle;
import main.walksy.lib.core.gui.widget.ResetButton;
import main.walksy.lib.core.gui.widget.ScrollPanel;
import main.walksy.lib.core.gui.widget.options.OptionGroupHeaderWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.types.BooleanOptionWidget;
import main.walksy.lib.core.gui.widget.options.types.NumberOptionWidget;
import main.walksy.lib.core.render.DevicePixels;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import main.walksy.lib.core.utils.ColorUtils;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2fStack;

public final class DeathAnimationsScreen extends WLScreen {
   private static final Identifier NOCTURNE_LOGO = Identifier.fromNamespaceAndPath("nocturne_fx", "textures/gui/nocturne_logo.png");
   private static final int NOCTURNE_ACCENT = -4050876;
   private static final int PANEL_SURFACE_COLOR = 789776;
   private static final float PANEL_SURFACE_OPACITY = 0.94F;
   private static final float PANEL_CORNER_RADIUS = 12.0F;
   private static final float TITLE_SIZE = Type.TITLE3.size();
   private static final float REST_TOLERANCE_PX = 0.25F;
   private final DeathAnimationsConfig config = DeathAnimationsConfig.getInstance();
   private final PreviewController preview = PreviewController.getInstance();
   private final Theme previousTheme;
   private final Integer previousAccent;
   private final LiquidTransition transition;
   private final PopoverHost activePopover;
   private float uiScale = 1.0F;
   private float panelCornerRadius = 12.0F;
   private int targetX;
   private int targetY;
   private int targetW;
   private int targetH;
   private int contentX;
   private int contentY;
   private int contentW;
   private int contentH;
   private boolean initialized = false;
   private boolean warming = false;
   private long animatedFrame = -1L;
   private int lastInitWidth = -1;
   private int lastInitHeight = -1;
   private DeathAnimationsScreen.PressTarget pressTarget = DeathAnimationsScreen.PressTarget.NONE;
   private ResetButton resetButton;
   private ScrollPanel scrollPanel;
   private Option<Boolean> enableOption;
   private Option<DeathAnimationType> animationOption;
   private Option<Boolean> randomOption;
   private Option<Number> speedOption;
   private Option<Integer> keybindOption;
   private List<Option<?>> trackedOptions = List.of();

   public DeathAnimationsScreen() {
      this(null);
   }

   public DeathAnimationsScreen(@Nullable Screen parent) {
      super(parent, "Death Animations");
      this.previousTheme = WalksyLibPanelScreen.THEME;
      this.previousAccent = Theme.accentOverride();
      enforceDarkTheme();
      this.transition = new LiquidTransition(LiquidProfile.smooth(), 0.5F);
      this.activePopover = new PopoverHost();
   }

   private static void enforceDarkTheme() {
      WalksyLibPanelScreen.THEME = Theme.DARK;
      Theme.setAccentOverride(-4050876);
   }

   @Override
   public void resize(int width, int height) {
      if (width != this.width || height != this.height) {
         super.resize(width, height);
      }
   }

   @Override
   protected void init() {
      super.init();
      enforceDarkTheme();
      if (Fonts.SFPRO_DISPLAY == null) {
         Fonts.load();
         Fonts.warm(WLScreen.uiScaleFactor());
      }

      PreviewBlitBridge.clear();
      boolean sizeChanged = this.width != this.lastInitWidth || this.height != this.lastInitHeight;
      this.lastInitWidth = this.width;
      this.lastInitHeight = this.height;
      if (this.initialized && sizeChanged) {
         this.activePopover.closeInstant();
      }

      float scale = WLScreen.uiScaleFactor();
      this.uiScale = scale;
      this.panelCornerRadius = 12.0F * scale;
      int outerMargin = Math.round(16.0F * scale);
      int maxW = Math.max(220, this.width - outerMargin * 2);
      int maxH = Math.max(180, this.height - outerMargin * 2);
      int desiredW = Math.round(456.0F * scale);
      int desiredH = Math.round(376.0F * scale);
      this.targetW = Math.min(maxW, Math.max(desiredW, Math.round(this.width * 0.48F)));
      this.targetH = Math.min(maxH, Math.max(desiredH, Math.round(this.height * 0.66F)));
      this.targetX = (this.width - this.targetW) / 2;
      this.targetY = (this.height - this.targetH) / 2;
      if (!this.initialized) {
         this.transition.reset();
         this.preview.onScreenOpened();
         this.initialized = true;
      }

      this.transition.open(this.getBounds());
      int padding = Math.round(14.0F * scale);
      this.contentX = this.targetX + padding;
      this.contentY = this.targetY + padding;
      this.contentW = Math.max(1, this.targetW - padding * 2);
      this.contentH = Math.max(1, this.targetH - padding * 2);
      int headerBtnH = Math.round(16.0F * scale);
      int resetW = ResetButton.preferredWidth("Reset", headerBtnH);
      int resetX = this.targetX + this.targetW - padding - resetW;
      int resetY = this.contentY;
      this.resetButton = new ResetButton(resetX, resetY, resetW, headerBtnH, "Reset", this::askToReset);
      this.updateResetButtonVisibility();
      this.addRenderableWidget(this.resetButton);
      int headerBottomGap = Math.round(24.0F * scale);
      int footerReserve = Math.round(28.0F * scale);
      int scrollY = this.contentY + headerBottomGap;
      int scrollH = Math.max(40, this.targetY + this.targetH - footerReserve - scrollY);
      this.scrollPanel = new ScrollPanel(this.contentX, scrollY, this.contentW, scrollH);
      this.scrollPanel.setTopEdge(scrollY - Math.round(4.0F * scale));
      this.scrollPanel.setScrollbarInsets(8.0F, 0.0F);
      this.buildOptionsAndCards(scale);
      this.scrollPanel.relayout();
      this.addRenderableWidget(this.scrollPanel);
   }

   private void buildOptionsAndCards(float scale) {
      RowContext ctx = this.rowContext();
      int rowHeight = Math.round(22.0F * scale);
      int cardGap = Math.round(10.0F * scale);
      Option<PreviewController> previewOpt = new SimpleOptionBuilder<>("3D Preview", () -> this.preview, this.preview, null, PreviewController.class).build();
      previewOpt.stampSource("Death Animations", false);
      this.enableOption = Options.ofBoolean("Enable / Disable", this.config::isEnabled, true, this.config::setEnabled).build();
      this.enableOption.stampSource("Death Animations", false);
      this.animationOption = new SimpleOptionBuilder<>(
            "Animation", this.config::getSelectedAnimation, DeathAnimationType.GUNSHOT, this.config::setSelectedAnimation, DeathAnimationType.class
         )
         .build();
      this.animationOption.stampSource("Death Animations", false);
      this.randomOption = Options.ofBoolean("Random Animation", this.config::isRandomAnimation, false, this.config::setRandomAnimation).build();
      this.randomOption.stampSource("Death Animations", false);
      this.speedOption = Options.<Number>ofNumber(
            "Animation Speed", () -> (double)this.config.getAnimationSpeed(), 1.0, v -> this.config.setAnimationSpeed(v.floatValue())
         )
         .range(0.25, 2.5, 0.05)
         .build();
      this.speedOption.stampSource("Death Animations", false);
      Runnable triggerPreview = this.preview::playSelectedAnimation;
      Option<Runnable> playPreviewOption = Options.ofButton("Preview", triggerPreview).build();
      playPreviewOption.stampSource("Death Animations", false);
      this.keybindOption = new SimpleOptionBuilder<>("Keybind", this.config::getMenuKeyCode, 75, KeybindManager::setMenuKeyCode, Integer.class).build();
      this.keybindOption.stampSource("Death Animations", false);
      this.trackedOptions = List.of(this.enableOption, this.animationOption, this.randomOption, this.speedOption, this.keybindOption);
      OptionGroupHeaderWidget previewCard = this.scrollPanel.addChild(0, (x, y, w) -> new OptionGroupHeaderWidget("", x, y, w, 0));
      previewCard.addRow(this.scrollPanel.addChild(0, previewOpt, (x, y, w) -> new DeathFxPreviewWidget(previewOpt, ctx, x, y, w, rowHeight)));
      OptionGroupHeaderWidget settingsCard = this.scrollPanel.addChild(cardGap, (x, y, w) -> new OptionGroupHeaderWidget("", x, y, w, 0));
      settingsCard.addRow(this.scrollPanel.addChild(0, this.enableOption, (x, y, w) -> new BooleanOptionWidget(this.enableOption, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(
         this.scrollPanel
            .addChild(
               0,
               this.animationOption,
               (x, y, w) -> new AnimationSelectorOptionWidget(this.animationOption, ctx, x, y, w, rowHeight, this.preview::playSelectedAnimation)
            )
      );
      settingsCard.addRow(this.scrollPanel.addChild(0, this.randomOption, (x, y, w) -> new BooleanOptionWidget(this.randomOption, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(this.scrollPanel.addChild(0, this.speedOption, (x, y, w) -> new NumberOptionWidget(this.speedOption, ctx, x, y, w, rowHeight)));
      settingsCard.addRow(
         this.scrollPanel
            .addChild(0, playPreviewOption, (x, y, w) -> new PreviewActionOptionWidget(playPreviewOption, ctx, x, y, w, rowHeight, this.preview::isPlaying))
      );
      settingsCard.addRow(
         this.scrollPanel.addChild(0, this.keybindOption, (x, y, w) -> new MenuKeybindOptionWidget(this.keybindOption, ctx, x, y, w, rowHeight))
      );
   }

   private RowContext rowContext() {
      return new RowContext(
         option -> {},
         (anchor, content) -> this.activePopover.open(anchor, this.width, this.height, content),
         (anchor, content) -> this.activePopover.openCentered(anchor, this.targetX, this.targetY, this.targetW, this.targetH, this.width, this.height, content),
         (anchor, x, y, content) -> this.activePopover.openAt(anchor, x, y, this.width, this.height, content),
         this.activePopover::close
      );
   }

   private void updateResetButtonVisibility() {
      if (this.resetButton != null) {
         this.resetButton.visible = true;
         this.resetButton.active = this.hasChangesToReset();
      }
   }

   private boolean hasChangesToReset() {
      for (Option<?> opt : this.trackedOptions) {
         if (opt.canReset() && opt.hasChanged()) {
            return true;
         }
      }

      return false;
   }

   private void askToReset() {
      if (this.resetButton != null && this.resetButton.active) {
         ConfirmPopover confirm = new ConfirmPopover(
            "Reset all Death Animations settings back to default?", "Reset", this::resetAllSettings, null, this.activePopover::close, null, 30
         );
         this.activePopover.openFaded(this.targetX, this.targetY, this.targetW, this.targetH, this.width, this.height, confirm);
      }
   }

   private void resetAllSettings() {
      for (Option<?> opt : this.trackedOptions) {
         if (opt.canReset()) {
            opt.reset();
            opt.runChange();
         }
      }

      this.preview.resetToIdle();
   }

   private GlassStyle panelShellStyle() {
      return new GlassStyle()
         .layer(0)
         .blurRadius(10)
         .tint(789776, 0.94F)
         .refractionStrength(0.0F)
         .refractionThickness(0.0F)
         .refractionFactor(1.0F)
         .refractionDispersion(0.0F)
         .refractionReach(0.0F)
         .fresnelRange(0.0F)
         .fresnelHardness(0.0F)
         .fresnelFactor(0.0F)
         .glareRange(0.0F)
         .glareHardness(0.0F)
         .glareFactor(0.0F)
         .brightEdge(0.0F)
         .edgeDarken(0, 0.0F)
         .innerShadow(0.0F)
         .rimLight(16777215, 0.04F)
         .outline(0.8F, 16777215, 0.14F)
         .shadow(14.0F, 1.0F, 0.0F, 4.0F)
         .shadowColor(0, 0.45F)
         .scaled(this.uiScale);
   }

   private LiquidRect getBounds() {
      return new LiquidRect(this.targetX, this.targetY, this.targetW, this.targetH, this.panelCornerRadius);
   }

   private boolean contentAtRest(@Nullable LiquidRect cur) {
      if (!this.transition.isSettled() && cur != null) {
         float tolerance = 0.25F / DevicePixels.perLogicalX();
         return Math.abs(cur.x() - this.targetX) <= tolerance
            && Math.abs(cur.y() - this.targetY) <= tolerance
            && Math.abs(cur.w() - this.targetW) <= tolerance
            && Math.abs(cur.h() - this.targetH) <= tolerance;
      } else {
         return true;
      }
   }

   private void advanceTransition() {
      long frame = WLRenderSystem.frameId();
      if (!this.warming && this.animatedFrame != frame) {
         this.animatedFrame = frame;
         this.transition.update(WLRenderSystem.frameDeltaTicks());
      }
   }

   @Override
   protected void prepareWarmFrame() {
      this.warming = true;
   }

   @Override
   protected boolean isAnimating() {
      return !this.contentAtRest(this.transition.currentPrimary());
   }

   @Override
   protected float contentOpacity() {
      return Mth.clamp(this.transition.value(), 0.0F, 1.0F);
   }

   @Override
   protected void applyContentTransform(Matrix3x2fStack pose) {
      LiquidRect cur = this.transition.currentPrimary();
      if (cur != null && this.targetW > 0 && this.targetH > 0 && !this.contentAtRest(cur)) {
         float restCx = this.targetX + this.targetW / 2.0F;
         float restCy = this.targetY + this.targetH / 2.0F;
         float sx = cur.w() / this.targetW;
         float sy = cur.h() / this.targetH;
         pose.translate(cur.centerX(), cur.centerY());
         pose.scale(sx, sy);
         pose.translate(-restCx, -restCy);
      }
   }

   @Override
   protected void extractBlurredBackground(WLGraphics2D graphics) {
      this.advanceTransition();
      WLRenderSystem.glassUniforms().requestGlassPass(graphics);
   }

   @Override
   public void extract(WLGraphics2D graphics, int mouseX, int mouseY, float delta) {
      enforceDarkTheme();
      this.advanceTransition();
      GlassStyle style = this.panelShellStyle().copy().opacity(this.transition.value());
      this.transition.emit(graphics, style, 0, -1.0F);
      ResetButton.lift(false, () -> {
         this.extractHeader(graphics);
         this.extractWatermark(graphics);
      });
      this.activePopover.setHostAlpha(1.0F);
      this.activePopover.extract(graphics, mouseX, mouseY, delta);
   }

   private void extractHeader(WLGraphics2D graphics) {
      float op = this.contentOpacity();
      if (!(op <= 0.001F)) {
         float size = TITLE_SIZE * this.uiScale;
         Matrix3x2fStack pose = graphics.pose();
         pose.pushMatrix();
         this.applyContentTransform(pose);
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, "Death Animations", this.contentX, this.contentY, size, ColorUtils.withAlpha(Theme.get().label(), op));
         float dividerY = this.contentY + size + 4.0F * this.uiScale;
         graphics.fill(this.contentX, dividerY, this.contentX + this.contentW, dividerY + WLScreen.hairlinePx(), ColorUtils.withAlpha(419430399, op), null);
         pose.popMatrix();
      }
   }

   private void extractWatermark(WLGraphics2D graphics) {
      float op = this.contentOpacity();
      if (!(op <= 0.001F)) {
         float logoSize = 20.0F * this.uiScale;
         int padding = Math.round(14.0F * this.uiScale);
         float logoX = this.targetX + this.targetW - padding - logoSize;
         float logoY = this.targetY + this.targetH - 6.0F * this.uiScale - logoSize;
         int tint = ColorUtils.withAlpha(654311423, op);
         Matrix3x2fStack pose = graphics.pose();
         pose.pushMatrix();
         this.applyContentTransform(pose);
         graphics.blitRounded(NOCTURNE_LOGO, logoX, logoY, 0.0F, 0.0F, logoSize, logoSize, 512, 512, 512, 512, tint, 3.0F * this.uiScale);
         pose.popMatrix();
      }
   }

   @Override
   protected void extractOverlay(WLGraphics2D graphics, int mouseX, int mouseY, float delta) {
   }

   @Override
   protected void extractBackground(WLGraphics2D graphics, int mouseX, int mouseY, float delta) {
      if (this.minecraft == null || this.minecraft.level == null) {
         this.extractPanorama(graphics, delta);
      }

      this.extractScreenBlur(graphics, delta);
   }

   @Override
   protected void extractTransparentBackground(WLGraphics2D graphics) {
   }

   @Override
   protected void extractMenuBackground(WLGraphics2D graphics, int x, int y, int width, int height) {
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
      if (this.activePopover.isOpen() && this.activePopover.mouseClicked(click, doubled)) {
         this.pressTarget = DeathAnimationsScreen.PressTarget.POPOVER;
         return true;
      }

      this.pressTarget = DeathAnimationsScreen.PressTarget.WIDGETS;
      boolean handled = super.mouseClicked(click, doubled);
      MenuKeybindOptionWidget capturing = MenuKeybindOptionWidget.capturing();
      if (capturing != null && this.scrollPanel != null && !capturing.isMouseOver(click.x(), click.y())) {
         MenuKeybindOptionWidget.cancelCapture();
      }

      return handled;
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
      return this.pressTarget == DeathAnimationsScreen.PressTarget.POPOVER
         ? this.activePopover.mouseDragged(event, dragX, dragY)
         : super.mouseDragged(event, dragX, dragY);
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      DeathAnimationsScreen.PressTarget target = this.pressTarget;
      this.pressTarget = DeathAnimationsScreen.PressTarget.NONE;
      return target == DeathAnimationsScreen.PressTarget.POPOVER ? this.activePopover.mouseReleased(event) : super.mouseReleased(event);
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      MenuKeybindOptionWidget capturing = MenuKeybindOptionWidget.capturing();
      if (capturing != null) {
         return capturing.keyPressed(event);
      }

      if (this.activePopover.isOpen()) {
         return this.activePopover.keyPressed(event);
      }

      int keyCode = event.key();
      if (keyCode != 256 && !KeybindManager.matchesKey(event)) {
         return super.keyPressed(event);
      }

      this.onClose();
      return true;
   }

   @Override
   public boolean charTyped(CharacterEvent event) {
      return this.activePopover.isOpen() ? this.activePopover.charTyped(event) : super.charTyped(event);
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
      if (this.activePopover.isOpen()) {
         this.activePopover.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
         return true;
      } else {
         return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
      }
   }

   @Override
   public void tick() {
      super.tick();
      this.updateResetButtonVisibility();
      if (this.transition.isDoneClosing()) {
         super.onClose();
      }
   }

   @Override
   public void onClose() {
      MenuKeybindOptionWidget.cancelCapture();
      this.config.save();
      if (this.transition.isClosing()) {
         super.onClose();
      } else if (UiStyle.minecraft()) {
         super.onClose();
      } else {
         float sw = this.targetW * 0.9F;
         float sh = this.targetH * 0.9F;
         LiquidRect shrunken = new LiquidRect(
            this.targetX + (this.targetW - sw) / 2.0F, this.targetY + (this.targetH - sh) / 2.0F, sw, sh, this.panelCornerRadius
         );
         this.transition.setEndpoints(shrunken, this.getBounds());
         this.transition.profile().wobble = 0.0F;
         this.transition.profile().easing = Easing.EASE_OUT_CUBIC;
         this.transition.closeSymmetric();
      }
   }

   @Override
   public void removed() {
      this.activePopover.closeInstant();
      MenuKeybindOptionWidget.cancelCapture();
      PreviewBlitBridge.clear();
      Theme.setAccentOverride(this.previousAccent);
      WalksyLibPanelScreen.THEME = this.previousTheme != null ? this.previousTheme : Theme.DARK;
      super.removed();
   }

   static {
      WalksyLibPanelScreen.THEME = Theme.DARK;
   }

   private enum PressTarget {
      NONE,
      POPOVER,
      WIDGETS;
   }
}
