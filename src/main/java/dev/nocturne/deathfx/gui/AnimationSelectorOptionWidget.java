package dev.nocturne.deathfx.gui;

import dev.nocturne.deathfx.config.DeathAnimationType;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.liquid.LiquidRect;
import main.walksy.lib.core.gui.liquid.MorphProfile;
import main.walksy.lib.core.gui.modal.PopoverHost.PopoverContent;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ModWidget;
import main.walksy.lib.core.gui.widget.ResetButton;
import main.walksy.lib.core.gui.widget.ScrollGlide;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.gui.widget.options.control.LiquidKnob;
import main.walksy.lib.core.render.DevicePixels;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.font.msdf.MsdfFont;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import main.walksy.lib.core.render.texture.Icons;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public class AnimationSelectorOptionWidget extends OptionRowWidget<DeathAnimationType> {
   private static final int MAX_VISIBLE_ROWS = 5;
   private static final int PANEL_LAYER = 30;
   private static final AtomicLong FADE_KEYS = new AtomicLong(13674240L);
   private final List<DeathAnimationType> values = Arrays.asList(DeathAnimationType.values());
   private final GlassStyle pillStyle;
   private final Runnable onSelected;
   private float pillX0;
   private float pillY0;
   private float pillW;
   private float pillH;
   private float screenX0;
   private float screenY0;
   private float screenW;
   private float screenH;
   private boolean popoverActive = false;
   private float landing = 0.0F;
   private float hoverAnim = 0.0F;

   public AnimationSelectorOptionWidget(Option<DeathAnimationType> option, RowContext ctx, int x, int y, int width, int height, Runnable onSelected) {
      super(option, ctx, x, y, width, height);
      this.onSelected = onSelected;
      this.pillStyle = ResetButton.knobStyle(12).fadeKey(FADE_KEYS.incrementAndGet());
   }

   private float preferredPillWidth() {
      float textSize = OptionRowWidget.LABEL_SIZE * this.uiScale;
      float widest = 0.0F;

      for (DeathAnimationType type : this.values) {
         widest = Math.max(widest, Fonts.SFPRO_DISPLAY_MEDIUM.width(type.getDisplayName(), textSize));
      }

      return widest + textSize * 0.7F + 12.0F * this.uiScale + 18.0F * this.uiScale;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float x1 = this.getX() + this.getWidth() - 8.0F * this.uiScale;
      float rowY = this.getY();
      float rowHeight = this.rowLabelHeight();
      this.pillH = 16.0F * this.uiScale;
      float pillY = rowY + (rowHeight - this.pillH) / 2.0F;
      this.pillW = this.preferredPillWidth();
      this.pillX0 = x1 - this.pillW;
      this.pillY0 = pillY;
      Matrix3x2fStack pose = graphics.pose();
      boolean posed = DevicePixels.isAxisAligned(pose);
      this.screenX0 = posed ? pose.m00() * this.pillX0 + pose.m20() : this.pillX0;
      this.screenY0 = posed ? pose.m11() * this.pillY0 + pose.m21() : this.pillY0;
      this.screenW = posed ? pose.m00() * this.pillW : this.pillW;
      this.screenH = posed ? pose.m11() * this.pillH : this.pillH;
      boolean hovered = !this.popoverActive && !OptionRowWidget.coveredByOverlay(mouseX, mouseY) && this.isOverPill(mouseX, mouseY);
      WLRenderSystem.cursors().requestIf(hovered, Cursor.POINTER);
      this.hoverAnim = MathUtils.approach(this.hoverAnim, hovered ? 1.0F : 0.0F, 14.0F, dt);
      if (this.popoverActive) {
         if (this.landing > 0.001F) {
            graphics.glass()
               .dimensions(this.pillX0, this.pillY0, this.pillW, this.pillH)
               .cornerRadius(this.pillH / 2.0F)
               .style(this.pillStyle.scaled(this.uiScale).opacity(alpha * this.landing))
               .hover(this.hoverAnim)
               .extract();
         }
      } else {
         graphics.glass()
            .dimensions(this.pillX0, this.pillY0, this.pillW, this.pillH)
            .cornerRadius(this.pillH / 2.0F)
            .style(this.pillStyle.scaled(this.uiScale).opacity(alpha))
            .hover(this.hoverAnim)
            .extract();
         String currentLabel = this.option.getValue().getDisplayName();
         float textSize = OptionRowWidget.LABEL_SIZE * this.uiScale;
         float chevronSize = textSize * 0.7F;
         ResetButton.lift(
            this.pillStyle.getLayer() > 30, this.pillStyle.getLayer(), () -> this.extractPillLabel(graphics, currentLabel, textSize, chevronSize, alpha)
         );
      }
   }

   private void extractPillLabel(WLGraphics2D graphics, String name, float size, float chevronSize, float alpha) {
      float capHeight = size * 0.59043F;
      float baseline = this.pillY0 + this.pillH / 2.0F + capHeight * 0.5F;
      float textTop = Fonts.SFPRO_DISPLAY.topForBaseline(baseline, size);
      float textX = this.pillX0 + 8.0F * this.uiScale;
      Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, name, textX, textTop, size, ColorUtils.withAlpha(Theme.get().label(), alpha));
      float chevronX = this.pillX0 + this.pillW - 8.0F * this.uiScale - chevronSize;
      float chevronY = this.pillY0 + (this.pillH - chevronSize) / 2.0F;
      Icons.CHEVRON.extractRotated(graphics, chevronX, chevronY, chevronSize, ColorUtils.withAlpha(Theme.get().secondaryLabel(), alpha), 90.0F);
   }

   private boolean isOverPill(double mouseX, double mouseY) {
      return mouseX >= this.pillX0 && mouseX < this.pillX0 + this.pillW && mouseY >= this.pillY0 && mouseY < this.pillY0 + this.pillH;
   }

   private LiquidRect screenRect() {
      return new LiquidRect(this.screenX0, this.screenY0, this.screenW, this.screenH, this.screenH / 2.0F);
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.isInteractive() && !this.popoverActive) {
         if (!OptionRowWidget.coveredByOverlay(event.x(), event.y())
            && this.isOverPill(event.x(), event.y())
            && this.ctx != null
            && this.ctx.onOpenPopoverAt() != null) {
            this.openPopover();
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void openPopover() {
      LiquidRect anchor = this.screenRect();
      float rowHeight = this.pillH * 1.4F;
      float textSize = OptionRowWidget.LABEL_SIZE * this.uiScale;
      float targetX = this.screenX0;
      float targetY = this.screenY0 + this.screenH / 2.0F - rowHeight / 2.0F;
      this.popoverActive = true;
      this.ctx.onOpenPopoverAt().accept(anchor, targetX, targetY, new AnimationSelectorOptionWidget.ScrollableAnimationPopover(rowHeight, textSize));
   }

   private final class ScrollableAnimationPopover implements PopoverContent {
      private static final MorphProfile DROPDOWN_MORPH = MorphProfile.dropdown();
      private final float rowHeight;
      private final float textSize;
      private final float[] rowHoverAnim;
      private final GlassStyle flatBase;
      private final GlassStyle glassBase;
      private final GlassStyle hoverShade;
      private final ScrollGlide glide = new ScrollGlide();
      private float scrollY = 0.0F;
      private float scrollTarget = 0.0F;
      private float materialize = 0.0F;
      private boolean closing = false;

      ScrollableAnimationPopover(float rowHeight, float textSize) {
         this.rowHeight = rowHeight;
         this.textSize = textSize;
         this.rowHoverAnim = new float[AnimationSelectorOptionWidget.this.values.size()];
         this.flatBase = AnimationSelectorOptionWidget.this.pillStyle
            .copy()
            .layer(30)
            .outlineDirectional(Theme.get().outlineWidth(), Theme.get().shadowColor(), 0.0F, 0.0F, 0.0F, 0.0F);
         this.glassBase = LiquidKnob.bevelKnobStyle(30).blurRadius(10).fadeKey(AnimationSelectorOptionWidget.this.pillStyle.getFadeKey());
         this.hoverShade = ModWidget.rowStyle().layer(31).fadeKey(AnimationSelectorOptionWidget.this.pillStyle.getFadeKey() ^ 346846L);
         int currentIdx = Math.max(0, AnimationSelectorOptionWidget.this.values.indexOf(AnimationSelectorOptionWidget.this.option.getValue()));
         int visibleCount = Math.min(AnimationSelectorOptionWidget.this.values.size(), 5);
         float maxScroll = Math.max(0.0F, (AnimationSelectorOptionWidget.this.values.size() - visibleCount) * rowHeight);
         float ideal = Math.max(0.0F, (currentIdx - visibleCount / 2.0F + 0.5F) * rowHeight);
         this.scrollTarget = Math.min(maxScroll, ideal);
         this.scrollY = this.scrollTarget;
      }

      @Override
      public GlassStyle originStyle() {
         float m = Mth.clamp(this.materialize, 0.0F, 1.0F);
         GlassStyle style = GlassStyle.lerp(this.flatBase, this.glassBase, m);
         style.blurRadius(m < 0.5F ? this.flatBase.getBlurRadius() : 10);
         return style.scaled(AnimationSelectorOptionWidget.this.uiScale);
      }

      @Override
      public boolean keepsOriginStyle() {
         return true;
      }

      @Override
      public boolean bouncyOpen() {
         return false;
      }

      @Override
      public boolean ridesContent() {
         return false;
      }

      @Override
      public MorphProfile morphProfile() {
         return DROPDOWN_MORPH;
      }

      @Override
      public boolean bridged() {
         return false;
      }

      @Override
      public void onCloseBegan() {
         this.closing = true;
      }

      @Override
      public void onClosed() {
         AnimationSelectorOptionWidget.this.popoverActive = false;
         AnimationSelectorOptionWidget.this.landing = 0.0F;
      }

      @Override
      public LiquidRect liveAnchor() {
         return AnimationSelectorOptionWidget.this.screenRect();
      }

      @Override
      public boolean landsOnAnchor() {
         return true;
      }

      @Override
      public void landing(float amount) {
         AnimationSelectorOptionWidget.this.landing = amount;
      }

      @Override
      public int preferredWidth() {
         return Math.round(AnimationSelectorOptionWidget.this.pillW);
      }

      @Override
      public int preferredHeight() {
         return Math.round(this.rowHeight * Math.min(AnimationSelectorOptionWidget.this.values.size(), 5));
      }

      private float maxScroll(float panelH) {
         return Math.max(0.0F, this.rowHeight * AnimationSelectorOptionWidget.this.values.size() - panelH);
      }

      @Override
      public void extract(WLGraphics2D graphics, int panelX, int panelY, int panelW, int panelH, int mouseX, int mouseY, float delta, float reveal) {
         float dtSeconds = delta / 20.0F;
         this.materialize = MathUtils.approach(this.materialize, this.closing ? 0.0F : 1.0F, this.closing ? 12.0F : 20.0F, dtSeconds);
         float max = this.maxScroll(panelH);
         this.scrollTarget = Mth.clamp(this.scrollTarget, 0.0F, max);
         this.scrollY = Mth.clamp(this.glide.step(this.scrollY, this.scrollTarget, 18.0F, dtSeconds), 0.0F, max);
         float scroll = ScrollGlide.shown(this.scrollY);
         graphics.enableScissor(panelX, panelY, panelX + panelW, panelY + panelH);

         try {
            this.extractRows(graphics, panelX, panelY, panelW, panelH, mouseX, mouseY, dtSeconds, reveal, scroll);
            if (max > 0.0F) {
               this.extractScrollIndicator(graphics, panelX, panelY, panelW, panelH, max, reveal);
            }
         } finally {
            graphics.disableScissor();
         }
      }

      private void extractRows(
         WLGraphics2D graphics, int panelX, int panelY, int panelW, int panelH, int mouseX, int mouseY, float dtSeconds, float reveal, float scroll
      ) {
         DeathAnimationType selectedValue = AnimationSelectorOptionWidget.this.option.getValue();
         float capHeight = this.textSize * 0.59043F;
         float rowInsetX = 4.0F * AnimationSelectorOptionWidget.this.uiScale;
         float rowInsetY = 3.0F * AnimationSelectorOptionWidget.this.uiScale;
         float rowRadius = (this.rowHeight - rowInsetY * 2.0F) / 2.0F;

         for (int i = 0; i < AnimationSelectorOptionWidget.this.values.size(); i++) {
            float ry0 = panelY + i * this.rowHeight - scroll;
            if (!(ry0 + this.rowHeight <= panelY) && !(ry0 >= panelY + panelH)) {
               DeathAnimationType entry = AnimationSelectorOptionWidget.this.values.get(i);
               boolean selected = entry == selectedValue;
               boolean hovered = !this.closing
                  && mouseX >= panelX
                  && mouseX < panelX + panelW
                  && mouseY >= panelY
                  && mouseY < panelY + panelH
                  && mouseY >= ry0
                  && mouseY < ry0 + this.rowHeight;
               WLRenderSystem.cursors().requestIf(hovered, Cursor.POINTER);
               this.rowHoverAnim[i] = MathUtils.approach(this.rowHoverAnim[i], hovered ? 1.0F : 0.0F, 14.0F, dtSeconds);
               if (selected || this.rowHoverAnim[i] > 0.001F) {
                  float shadeAlpha = selected
                     ? Math.max(0.28F, this.hoverShade.getOpacity() * this.rowHoverAnim[i] * 0.55F) * reveal
                     : this.hoverShade.getOpacity() * reveal * this.rowHoverAnim[i] * 0.55F;
                  graphics.glass()
                     .dimensions(panelX + rowInsetX, ry0 + rowInsetY, panelW - rowInsetX * 2.0F, this.rowHeight - rowInsetY * 2.0F)
                     .cornerRadius(rowRadius)
                     .style(this.hoverShade.scaled(AnimationSelectorOptionWidget.this.uiScale).opacity(shadeAlpha))
                     .extract();
               }

               float baseline = ry0 + this.rowHeight / 2.0F + capHeight * 0.5F;
               float top = Fonts.SFPRO_DISPLAY.topForBaseline(baseline, this.textSize);
               float textX = panelX + 8.0F * AnimationSelectorOptionWidget.this.uiScale;
               float brightness = Math.max(this.rowHoverAnim[i], selected ? 1.0F : 0.0F);
               float colorAlpha = 0.72F + 0.28F * brightness;
               MsdfFont font = selected ? Fonts.SFPRO_DISPLAY_MEDIUM : Fonts.SFPRO_DISPLAY;
               font.extract(graphics, entry.getDisplayName(), textX, top, this.textSize, ColorUtils.withAlpha(Theme.get().label(), reveal * colorAlpha));
               if (selected) {
                  float checkSize = this.textSize * 0.75F;
                  float checkX = panelX + panelW - 10.0F * AnimationSelectorOptionWidget.this.uiScale - checkSize;
                  float checkY = ry0 + (this.rowHeight - checkSize) / 2.0F;
                  Icons.CHECK.extract(graphics, checkX, checkY, checkSize, ColorUtils.withAlpha(Theme.get().accent(), reveal));
               }
            }
         }
      }

      private void extractScrollIndicator(WLGraphics2D graphics, float x, float y, float w, float h, float max, float alpha) {
         float trackTop = y + 6.0F * AnimationSelectorOptionWidget.this.uiScale;
         float trackH = h - 12.0F * AnimationSelectorOptionWidget.this.uiScale;
         if (!(trackH <= 0.0F) && !(alpha <= 0.01F)) {
            float thumbH = Math.max(this.rowHeight * 0.55F, trackH * (trackH / (trackH + max)));
            float thumbY = trackTop + (trackH - thumbH) * Mth.clamp(this.scrollY / max, 0.0F, 1.0F);
            float barW = 2.0F * AnimationSelectorOptionWidget.this.uiScale;
            float x0 = x + w - 3.0F * AnimationSelectorOptionWidget.this.uiScale - barW;
            int color = ColorUtils.withAlpha(Theme.get().label(), 0.34F * alpha);
            graphics.fillRoundedGradient(x0, thumbY, x0 + barW, thumbY + thumbH, color, color, color, color, barW * 0.5F);
         }
      }

      @Override
      public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY, int panelX, int panelY, int panelW, int panelH) {
         float max = this.maxScroll(panelH);
         if (!this.closing && !(max <= 0.0F)) {
            this.scrollTarget = Mth.clamp(this.scrollTarget - (float)scrollY * this.rowHeight, 0.0F, max);
            return true;
         } else {
            return false;
         }
      }

      @Override
      public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick, int panelX, int panelY, int panelW, int panelH) {
         if (this.closing) {
            return false;
         }

         if (!(event.y() < panelY) && !(event.y() >= panelY + panelH)) {
            int row = (int)((event.y() - panelY + this.scrollY) / this.rowHeight);
            if (row >= 0 && row < AnimationSelectorOptionWidget.this.values.size()) {
               AnimationSelectorOptionWidget.this.option.setValue(AnimationSelectorOptionWidget.this.values.get(row));
               if (AnimationSelectorOptionWidget.this.onSelected != null) {
                  AnimationSelectorOptionWidget.this.onSelected.run();
               }

               if (AnimationSelectorOptionWidget.this.ctx != null && AnimationSelectorOptionWidget.this.ctx.onClosePopover() != null) {
                  AnimationSelectorOptionWidget.this.ctx.onClosePopover().run();
               }

               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }
}
