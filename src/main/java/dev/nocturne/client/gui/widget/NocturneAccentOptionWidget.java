package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneAccent;
import java.util.concurrent.atomic.AtomicLong;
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

public class NocturneAccentOptionWidget extends OptionRowWidget<NocturneAccent> {
   private static final float HOVER_SPEED = 14.0F;
   private static final float PILL_HEIGHT_RATIO = 0.72F;
   private static final float PILL_H_PADDING = 9.0F;
   private static final AtomicLong FADE_KEYS = new AtomicLong(554819L);
   private final GlassStyle pillStyle = ResetButton.knobStyle(12).fadeKey(FADE_KEYS.incrementAndGet());
   private float hoverAnim;
   private float pillX0;
   private float pillY0;
   private float pillW;
   private float pillH;

   public NocturneAccentOptionWidget(Option<NocturneAccent> option, RowContext ctx, int x, int y, int width, int height) {
      super(option, ctx, x, y, width, height);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      NocturneAccent accent = this.option.getValue() != null ? this.option.getValue() : NocturneAccent.CRIMSON;
      boolean hovered = available && this.isOverPill(mouseX, mouseY) && !OptionRowWidget.coveredByOverlay(mouseX, mouseY);
      WLRenderSystem.cursors().requestControl(hovered, available);
      this.hoverAnim = MathUtils.approach(this.hoverAnim, hovered ? 1.0F : 0.0F, 14.0F, dt);
      float rowH = this.rowLabelHeight();
      float textSize = LABEL_SIZE * this.uiScale * 0.9F;
      String text = accent.getDisplayName();
      float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(text, textSize);
      this.pillH = rowH * 0.72F;
      this.pillY0 = this.getY() + (rowH - this.pillH) / 2.0F;
      float dotSize = 6.5F * this.uiScale;
      float dotGap = 5.5F * this.uiScale;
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
      float dotY = this.pillY0 + (this.pillH - dotSize) / 2.0F;
      int dotColor = ColorUtils.withAlpha(accent.getArgb(), alpha);
      float capHeight = textSize * 0.59043F;
      float baseline = this.pillY0 + this.pillH / 2.0F + capHeight * 0.5F;
      float textTop = Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(baseline, textSize);
      ResetButton.lift(false, () -> {
         graphics.fillRoundedGradient(contentX, dotY, contentX + dotSize, dotY + dotSize, dotColor, dotColor, dotColor, dotColor, dotSize * 0.5F);
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, text, contentX + dotSize + dotGap, textTop, textSize, ColorUtils.withAlpha(Theme.get().label(), alpha));
      });
   }

   private boolean isOverPill(double mouseX, double mouseY) {
      return mouseX >= this.pillX0 && mouseX <= this.pillX0 + this.pillW && mouseY >= this.pillY0 && mouseY <= this.pillY0 + this.pillH;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive()) {
         if (!OptionRowWidget.coveredByOverlay(event.x(), event.y()) && this.isOverPill(event.x(), event.y())) {
            NocturneAccent current = this.option.getValue() != null ? this.option.getValue() : NocturneAccent.CRIMSON;
            NocturneAccent next = current.next();
            this.option.setValue(next);
            Theme.setAccentOverride(next.getArgb());
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }
}
