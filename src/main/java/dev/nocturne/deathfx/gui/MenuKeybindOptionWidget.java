package dev.nocturne.deathfx.gui;

import dev.nocturne.deathfx.keybind.KeybindManager;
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
import main.walksy.lib.core.render.texture.Icons;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

public class MenuKeybindOptionWidget extends OptionRowWidget<Integer> {
   private static final float HOVER_SPEED = 14.0F;
   private static final float PILL_HEIGHT_RATIO = 0.7F;
   private static final float PILL_H_PADDING = 8.0F;
   private static final float GLYPH_RATIO = 0.62F;
   private static final float GLYPH_GAP = 4.0F;
   private static final AtomicLong FADE_KEYS = new AtomicLong(6109425L);
   private static MenuKeybindOptionWidget capturing;
   private final GlassStyle pillStyle = ResetButton.knobStyle(12).fadeKey(FADE_KEYS.incrementAndGet());
   private float hoverAnim;
   private boolean listening;
   private float pillX0;
   private float pillY0;
   private float pillW;
   private float pillH;

   public MenuKeybindOptionWidget(Option<Integer> option, RowContext ctx, int x, int y, int width, int height) {
      super(option, ctx, x, y, width, height);
   }

   public static MenuKeybindOptionWidget capturing() {
      return capturing;
   }

   public static void cancelCapture() {
      if (capturing != null) {
         capturing.listening = false;
         capturing = null;
      }
   }

   private String label() {
      return this.listening ? "Press a key..." : KeybindManager.getBoundKeyLabel();
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      boolean hovered = available && this.isOverPill(mouseX, mouseY) && !OptionRowWidget.coveredByOverlay(mouseX, mouseY);
      WLRenderSystem.cursors().requestControl(hovered, available);
      this.hoverAnim = MathUtils.approach(this.hoverAnim, !hovered && !this.listening ? 0.0F : 1.0F, 14.0F, dt);
      float textSize = LABEL_SIZE * this.uiScale * 0.9F;
      String text = this.label();
      float textWidth = Fonts.SFPRO_DISPLAY.width(text, textSize);
      this.pillH = this.rowLabelHeight() * 0.7F;
      this.pillY0 = this.getY() + (this.rowLabelHeight() - this.pillH) / 2.0F;
      float glyphSize = this.pillH * 0.62F;
      float glyphGap = 4.0F * this.uiScale;
      float contentWidth = glyphSize + glyphGap + textWidth;
      this.pillW = Math.min(this.controlAreaWidth(), contentWidth + 16.0F * this.uiScale);
      this.pillX0 = this.getX() + this.getWidth() - 8.0F * this.uiScale - this.pillW;
      GlassStyle base = (available ? this.pillStyle : GlassStyle.inactive(this.pillStyle)).scaled(this.uiScale);
      GlassStyle drawStyle = alpha < 1.0F ? base.copy().opacity(base.getOpacity() * alpha) : base;
      graphics.glass()
         .dimensions(this.pillX0, this.pillY0, this.pillW, this.pillH)
         .cornerRadius(this.pillH / 2.0F)
         .style(drawStyle)
         .hover(available ? this.hoverAnim : 0.0F)
         .extract();
      int textColor = available ? (this.listening ? Theme.get().accent() : OptionRowWidget.LABEL_COLOR()) : OptionRowWidget.LABEL_COLOR_DISABLED();
      int glyphColor = available ? Theme.get().secondaryLabel() : OptionRowWidget.LABEL_COLOR_DISABLED();
      float contentX = this.pillX0 + (this.pillW - contentWidth) / 2.0F;
      float capHeight = textSize * 0.59043F;
      float baseline = this.pillY0 + this.pillH / 2.0F + capHeight * 0.5F;
      ResetButton.lift(
         false,
         () -> {
            Icons.KEYBOARD.extract(graphics, contentX, this.pillY0 + (this.pillH - glyphSize) / 2.0F, glyphSize, ColorUtils.withAlpha(glyphColor, alpha));
            Fonts.SFPRO_DISPLAY
               .extract(
                  graphics,
                  text,
                  contentX + glyphSize + glyphGap,
                  Fonts.SFPRO_DISPLAY.topForBaseline(baseline, textSize),
                  textSize,
                  ColorUtils.withAlpha(textColor, alpha)
               );
         }
      );
   }

   private boolean isOverPill(double mouseX, double mouseY) {
      return mouseX >= this.pillX0 && mouseX <= this.pillX0 + this.pillW && mouseY >= this.pillY0 && mouseY <= this.pillY0 + this.pillH;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive()) {
         if (!OptionRowWidget.coveredByOverlay(event.x(), event.y()) && this.isOverPill(event.x(), event.y())) {
            this.listening = true;
            capturing = this;
            this.setFocused(true);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @Override
   public void setFocused(boolean focused) {
      super.setFocused(focused);
      if (!focused) {
         this.stopListening();
      }
   }

   private void stopListening() {
      this.listening = false;
      if (capturing == this) {
         capturing = null;
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (!this.listening) {
         return super.keyPressed(event);
      }

      int keyCode = event.key();
      if (keyCode != 256 && keyCode > 0) {
         this.option.setValue(keyCode);
      }

      this.stopListening();
      return true;
   }
}
