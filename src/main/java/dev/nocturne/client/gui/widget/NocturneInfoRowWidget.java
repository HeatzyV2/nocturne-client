package dev.nocturne.client.gui.widget;

import java.util.function.IntSupplier;
import java.util.function.Supplier;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;

public class NocturneInfoRowWidget extends OptionRowWidget<String> {
   private final Supplier<String> valueSupplier;
   private final IntSupplier colorSupplier;

   public NocturneInfoRowWidget(
      Option<String> option, RowContext ctx, int x, int y, int width, int height, Supplier<String> valueSupplier, IntSupplier colorSupplier
   ) {
      super(option, ctx, x, y, width, height);
      this.valueSupplier = valueSupplier;
      this.colorSupplier = colorSupplier;
   }

   @Override
   protected boolean dimsDescription() {
      return false;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      String text = this.valueSupplier != null ? this.valueSupplier.get() : "";
      if (text != null && !text.isEmpty()) {
         float rowH = this.rowLabelHeight();
         float textSize = LABEL_SIZE * this.uiScale * 0.92F;
         float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(text, textSize);
         float textX = this.getX() + this.getWidth() - 10.0F * this.uiScale - textW;
         float capHeight = textSize * 0.59043F;
         float baseline = this.getY() + rowH / 2.0F + capHeight * 0.5F;
         float textTop = Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(baseline, textSize);
         int baseColor = this.colorSupplier != null ? this.colorSupplier.getAsInt() : Theme.get().secondaryLabel();
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, text, textX, textTop, textSize, ColorUtils.withAlpha(baseColor, alpha));
      }
   }
}
