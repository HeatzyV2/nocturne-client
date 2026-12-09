package dev.nocturne.client.gui.widget;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ResetButton;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.MouseButtonEvent;

public class NocturneCycleOptionWidget<T> extends OptionRowWidget<T> {
   private static final float HOVER_SPEED = 14.0F;
   private static final float PILL_HEIGHT_RATIO = 0.72F;
   private static final float PILL_H_PADDING = 9.0F;
   private static final AtomicLong FADE_KEYS = new AtomicLong(661942L);
   private final GlassStyle pillStyle = ResetButton.knobStyle(12).fadeKey(FADE_KEYS.incrementAndGet());
   private final Function<T, String> labelFn;
   private final Function<T, T> nextFn;
   private final ToIntFunction<T> swatchColorFn;
   private float hoverAnim;
   private float pillX0;
   private float pillY0;
   private float pillW;
   private float pillH;

   public NocturneCycleOptionWidget(
      Option<T> option, RowContext ctx, int x, int y, int width, int height, Function<T, String> labelFn, Function<T, T> nextFn, ToIntFunction<T> swatchColorFn
   ) {
      super(option, ctx, x, y, width, height);
      this.labelFn = labelFn;
      this.nextFn = nextFn;
      this.swatchColorFn = swatchColorFn;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      T val = this.option.getValue();
      String text = val != null && this.labelFn != null ? this.labelFn.apply(val) : "";
      boolean hasDot = val != null && this.swatchColorFn != null;
      boolean hovered = available && this.isOverPill(mouseX, mouseY) && !OptionRowWidget.coveredByOverlay(mouseX, mouseY);
      WLRenderSystem.cursors().requestControl(hovered, available);
      this.hoverAnim = MathUtils.approach(this.hoverAnim, hovered ? 1.0F : 0.0F, 14.0F, dt);
      float rowH = this.rowLabelHeight();
      float textSize = LABEL_SIZE * this.uiScale * 0.9F;
      float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(text, textSize);
      this.pillH = rowH * 0.72F;
      this.pillY0 = this.getY() + (rowH - this.pillH) / 2.0F;
      float dotSize = hasDot ? 6.2F * this.uiScale : 0.0F;
      float dotGap = hasDot ? 5.5F * this.uiScale : 0.0F;
      float contentW = dotSize + dotGap + textW;
      this.pillW = contentW + 18.0F * this.uiScale;
      this.pillX0 = this.getX() + this.getWidth() - 8.0F * this.uiScale - this.pillW;
      GlassStyle base = (available ? this.pillStyle : GlassStyle.inactive(this.pillStyle)).scaled(this.uiScale);
      GlassStyle drawStyle = alpha < 1.0F ? base.copy().opacity(base.getOpacity() * alpha) : base;
      graphics.glass()
         .dimensions(this.pillX0, this.pillY0, this.pillW, this.pillH)
         .cornerRadius(this.pillH / 2.0F)
         .style(drawStyle)
         .hover(available ? this.hoverAnim : 0.0F)
         .extract();
      float contentX = this.pillX0 + (this.pillW - contentW) / 2.0F;
      float capHeight = textSize * 0.59043F;
      float baseline = this.pillY0 + this.pillH / 2.0F + capHeight * 0.5F;
      float textTop = Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(baseline, textSize);
      int textColor = available ? Theme.get().label() : OptionRowWidget.LABEL_COLOR_DISABLED();
      ResetButton.lift(false, () -> {
         if (hasDot) {
            int dotArgb = ColorUtils.withAlpha(this.swatchColorFn.applyAsInt(val), alpha);
            float dotY = this.pillY0 + (this.pillH - dotSize) / 2.0F;
            graphics.fillRoundedGradient(contentX, dotY, contentX + dotSize, dotY + dotSize, dotArgb, dotArgb, dotArgb, dotArgb, dotSize * 0.5F);
         }

         Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, text, contentX + dotSize + dotGap, textTop, textSize, ColorUtils.withAlpha(textColor, alpha));
      });
   }

   private boolean isOverPill(double mouseX, double mouseY) {
      return mouseX >= this.pillX0 && mouseX <= this.pillX0 + this.pillW && mouseY >= this.pillY0 && mouseY <= this.pillY0 + this.pillH;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive()) {
         if (!OptionRowWidget.coveredByOverlay(event.x(), event.y()) && this.isOverPill(event.x(), event.y())) {
            T current = this.option.getValue();
            if (current != null && this.nextFn != null) {
               this.option.setValue(this.nextFn.apply(current));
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
