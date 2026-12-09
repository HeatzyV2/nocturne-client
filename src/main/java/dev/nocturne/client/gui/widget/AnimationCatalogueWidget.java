package dev.nocturne.client.gui.widget;

import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.Arrays;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ScrollPanel.ExtendedPaint;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.MouseButtonEvent;

public final class AnimationCatalogueWidget extends OptionRowWidget<DeathAnimationType> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float CARD_H = 44.0F;
   private static final float GAP = 6.0F;
   private static final float PAD = 6.0F;
   private final DeathAnimationType[] animations = Arrays.stream(DeathAnimationType.values())
      .filter(t -> t != DeathAnimationType.REAPER)
      .toArray(DeathAnimationType[]::new);
   private final float[] hoverAnims = new float[this.animations.length];
   private final Runnable onSelected;

   public AnimationCatalogueWidget(Option<DeathAnimationType> option, RowContext ctx, int x, int y, int width, int rowHeight, Runnable onSelected) {
      super(option, ctx, x, y, width, rowHeight);
      this.onSelected = onSelected;
      int rows = Math.max(1, (this.animations.length + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 44.0F * this.uiScale + (rows - 1) * 6.0F * this.uiScale;
      this.setHeight(Math.round(totalH));
   }

   @Override
   public float paintBottom() {
      return this.getY() + this.getHeight();
   }

   @Override
   public void setHeaderAlpha(float alpha) {
   }

   @Override
   public void setDissolveBand(float top, float height) {
   }

   @Override
   protected float labelAlpha(float alpha) {
      return 0.0F;
   }

   private float cardW() {
      float usable = Math.max(60.0F, this.getWidth() - 12.0F * this.uiScale - 12.0F * this.uiScale);
      return usable / 3.0F;
   }

   private float cardX(int col) {
      return this.getX() + 6.0F * this.uiScale + col * (this.cardW() + 6.0F * this.uiScale);
   }

   private float cardY(int row) {
      return this.getY() + 6.0F * this.uiScale + row * (44.0F * this.uiScale + 6.0F * this.uiScale);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float cw = this.cardW();
      float ch = 44.0F * s;
      float radius = 8.5F * s;
      DeathAnimationType selected = DeathAnimationsConfig.getInstance().getSelectedAnimation();
      int clientAccent = NocturneClientConfig.getInstance().getAccent().getArgb();

      for (int i = 0; i < this.animations.length; i++) {
         DeathAnimationType type = this.animations[i];
         int col = i % 3;
         int row = i / 3;
         float cx = this.cardX(col);
         float cy = this.cardY(row);
         boolean isSel = type == selected;
         boolean hovered = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= cx
            && mouseX <= cx + cw
            && mouseY >= cy
            && mouseY <= cy + ch;
         if (hovered) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hovered ? 1.0F : 0.0F, 16.0F, dt);
         float h = this.hoverAnims[i];
         int themeCol = themeColorFor(type);
         int borderCol = isSel ? ColorUtils.withAlpha(clientAccent, alpha) : ColorUtils.withAlpha(-1, (0.09F + 0.16F * h) * alpha);
         graphics.fillRoundedGradient(cx - 0.8F, cy - 0.8F, cx + cw + 0.8F, cy + ch + 0.8F, borderCol, borderCol, borderCol, borderCol, radius + 0.8F);
         int bgTop = isSel ? -15395294 : -15855593;
         int bgBot = -16119024;
         graphics.fillRoundedGradient(
            cx,
            cy,
            cx + cw,
            cy + ch,
            ColorUtils.withAlpha(bgTop, alpha),
            ColorUtils.withAlpha(bgTop, alpha),
            ColorUtils.withAlpha(bgBot, alpha),
            ColorUtils.withAlpha(bgBot, alpha),
            radius
         );
         int glowA = ColorUtils.withAlpha(themeCol, (isSel ? 0.28F : 0.12F + 0.1F * h) * alpha);
         int glowB = ColorUtils.withAlpha(themeCol, 0.0F);
         graphics.fillRoundedGradient(cx, cy, cx + cw * 0.65F, cy + ch, glowA, glowB, glowA, glowB, radius);
         float dot = 5.5F * s;
         float dx = cx + 8.0F * s;
         float dy = cy + 10.0F * s;
         graphics.fillRoundedGradient(
            dx,
            dy,
            dx + dot,
            dy + dot,
            ColorUtils.withAlpha(themeCol, alpha),
            ColorUtils.withAlpha(themeCol, alpha),
            ColorUtils.withAlpha(themeCol, alpha),
            ColorUtils.withAlpha(themeCol, alpha),
            dot * 0.5F
         );
         float titleSize = 7.7F * s;
         Fonts.SFPRO_DISPLAY_MEDIUM
            .extract(
               graphics,
               type.getDisplayName(),
               dx + dot + 5.0F * s,
               cy + 8.5F * s,
               titleSize,
               ColorUtils.withAlpha(isSel ? Theme.get().label() : Theme.get().secondaryLabel(), alpha * (isSel ? 1.0F : 0.88F + 0.12F * h))
            );
         float tagSize = 6.2F * s;
         Fonts.SFPRO_DISPLAY
            .extract(graphics, tagFor(type), cx + 8.0F * s, cy + ch - 12.5F * s, tagSize, ColorUtils.withAlpha(Theme.get().tertiaryLabel(), alpha));
         if (isSel) {
            float pSize = 5.6F * s;
            String lbl = "ACTIVE";
            float lw = Fonts.SFPRO_DISPLAY_BOLD.width(lbl, pSize);
            Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, lbl, cx + cw - 7.0F * s - lw, cy + ch - 12.0F * s, pSize, ColorUtils.withAlpha(clientAccent, alpha));
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive() && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float cw = this.cardW();
         float ch = 44.0F * this.uiScale;

         for (int i = 0; i < this.animations.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float cx = this.cardX(col);
            float cy = this.cardY(row);
            if (event.x() >= cx && event.x() <= cx + cw && event.y() >= cy && event.y() <= cy + ch) {
               this.option.setValue(this.animations[i]);
               if (this.onSelected != null) {
                  this.onSelected.run();
               }

               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static int themeColorFor(DeathAnimationType type) {
      return switch (type) {
         case GUNSHOT -> -41926;
         case CRUCIFIXION -> -2513855;
         case COLLAPSE -> -7564120;
         case NETHERITE_SWORD -> -6522113;
         case RUBY_TREE -> -58809;
         case BLACK_HOLE -> -7713793;
         case THUNDERSTORM -> -11085569;
         case REAPER -> -4052917;
         case EVOKER -> -4698625;
         case LAST_CIGAR -> -1664699;
         case NOIR_EXECUTION -> -1698258;
         case GRAVEYARD -> -12941569;
         default -> -4669232;
      };
   }

   private static String tagFor(DeathAnimationType type) {
      return switch (type) {
         case GUNSHOT, LAST_CIGAR, NOIR_EXECUTION -> "Noir";
         case CRUCIFIXION, NETHERITE_SWORD -> "Cinematic";
         default -> "Classic";
         case RUBY_TREE, BLACK_HOLE, THUNDERSTORM -> "Environment";
         case REAPER, EVOKER, GRAVEYARD -> "Supernatural";
      };
   }
}
