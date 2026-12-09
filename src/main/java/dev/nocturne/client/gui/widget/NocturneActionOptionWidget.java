package dev.nocturne.client.gui.widget;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;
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

public class NocturneActionOptionWidget extends OptionRowWidget<Runnable> {
   private static final float HOVER_SPEED = 14.0F;
   private static final float CORNER_RATIO = 0.28F;
   private static final float CARD_RADIUS = 6.0F;
   private static final float PILL_HEIGHT_RATIO = 0.7F;
   private static final float PILL_H_PADDING = 10.0F;
   private static final AtomicLong FADE_KEYS = new AtomicLong(921403L);
   private final GlassStyle pillStyle = ResetButton.knobStyle(12).fadeKey(FADE_KEYS.incrementAndGet());
   private final Supplier<String> chipLabelSupplier;
   private float hoverAnim;

   public NocturneActionOptionWidget(Option<Runnable> option, RowContext ctx, int x, int y, int width, int height, Supplier<String> chipLabelSupplier) {
      super(option, ctx, x, y, width, height);
      this.chipLabelSupplier = chipLabelSupplier;
   }

   @Override
   protected boolean dimsDescription() {
      return false;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      boolean overRow = this.isOverRow(mouseX, mouseY) && !OptionRowWidget.coveredByOverlay(mouseX, mouseY);
      boolean hovered = available && overRow;
      WLRenderSystem.cursors().requestControl(overRow, available);
      this.hoverAnim = MathUtils.approach(this.hoverAnim, hovered ? 1.0F : 0.0F, 14.0F, dt);
      float rowH = this.rowLabelHeight();
      if (this.hoverAnim > 0.001F) {
         int fill = ColorUtils.withAlpha(Theme.get().hoverFillArgb(), alpha * this.hoverAnim);
         float radius = Math.min(rowH * 0.28F, 6.0F * this.uiScale);
         graphics.fillRoundedGradient(this.getX(), this.getY(), this.getX() + this.getWidth(), this.getY() + rowH, fill, fill, fill, fill, radius);
      }

      String chipLabel = this.chipLabelSupplier != null ? this.chipLabelSupplier.get() : "Run";
      float textSize = LABEL_SIZE * this.uiScale * 0.9F;
      float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(chipLabel, textSize);
      float pillH = rowH * 0.7F;
      float pillW = textW + 20.0F * this.uiScale;
      float pillX = this.getX() + this.getWidth() - 8.0F * this.uiScale - pillW;
      float pillY = this.getY() + (rowH - pillH) / 2.0F;
      GlassStyle base = (available ? this.pillStyle : GlassStyle.inactive(this.pillStyle)).scaled(this.uiScale);
      GlassStyle drawStyle = alpha < 1.0F ? base.copy().opacity(base.getOpacity() * alpha) : base;
      graphics.glass().dimensions(pillX, pillY, pillW, pillH).cornerRadius(pillH / 2.0F).style(drawStyle).hover(available ? this.hoverAnim : 0.0F).extract();
      float capHeight = textSize * 0.59043F;
      float baseline = pillY + pillH / 2.0F + capHeight * 0.5F;
      float textTop = Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(baseline, textSize);
      int textColor = available ? Theme.get().label() : OptionRowWidget.LABEL_COLOR_DISABLED();
      ResetButton.lift(
         false,
         () -> Fonts.SFPRO_DISPLAY_MEDIUM
            .extract(graphics, chipLabel, pillX + (pillW - textW) / 2.0F, textTop, textSize, ColorUtils.withAlpha(textColor, alpha))
      );
   }

   @Override
   public void onClick(MouseButtonEvent event, boolean doubleClick) {
      if (this.isInteractive() && this.isOverRow(event.x(), event.y()) && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         Runnable action = this.option.getValue();
         if (action != null) {
            action.run();
         }
      }
   }
}
