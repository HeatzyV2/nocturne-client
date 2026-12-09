package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.knife.KnifeType;
import main.walksy.lib.api.config.option.Option;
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

public final class KnifeGalleryWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float TILE_H = 62.0F;
   private static final float GAP = 6.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final KnifeType[] knives = KnifeType.values();
   private final float[] hoverAnims = new float[this.knives.length];
   private static int warmedCount = 0;

   public KnifeGalleryWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.knives.length + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 62.0F * this.uiScale + (rows - 1) * 6.0F * this.uiScale;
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

   private float tileW() {
      float usable = Math.max(60.0F, this.getWidth() - 12.0F * this.uiScale - 12.0F * this.uiScale);
      return usable / 3.0F;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileW();
      float th = 62.0F * s;
      float gap = 6.0F * s;
      float pad = 6.0F * s;
      float radius = 8.0F * s;
      int accent = this.config.getAccent().getArgb();
      boolean knifeOn = this.config.isCustomKnifeEnabled();
      KnifeType active = this.config.getCustomKnifeType();
      if (warmedCount < this.knives.length) {
         warmedCount = Math.min(this.knives.length, warmedCount + 4);
      }

      for (int i = 0; i < this.knives.length; i++) {
         KnifeType k = this.knives[i];
         int col = i % 3;
         int row = i / 3;
         float tx = this.getX() + pad + col * (tw + gap);
         float ty = this.getY() + pad + row * (th + gap);
         boolean selected = knifeOn && k == active;
         boolean hovered = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= tx
            && mouseX <= tx + tw
            && mouseY >= ty
            && mouseY <= ty + th;
         if (hovered) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hovered ? 1.0F : 0.0F, 16.0F, dt);
         int border = selected ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.12F + 0.22F * this.hoverAnims[i]) * alpha);
         int bgTop = selected ? ColorUtils.withAlpha(accent, 0.22F * alpha) : ColorUtils.withAlpha(-15723747, (0.86F + 0.12F * this.hoverAnims[i]) * alpha);
         int bgBot = ColorUtils.withAlpha(-16250352, 0.94F * alpha);
         graphics.fillRoundedGradient(tx - 0.9F, ty - 0.9F, tx + tw + 0.9F, ty + th + 0.9F, border, border, border, border, radius + 0.9F);
         graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th, bgTop, bgTop, bgBot, bgBot, radius);
         if (i < warmedCount) {
            float icoW = tw * 0.78F;
            float icoH = icoW * 0.5F;
            if (icoH > th - 20.0F * s) {
               icoH = th - 20.0F * s;
               icoW = icoH * 2.0F;
            }

            float ix = tx + (tw - icoW) * 0.5F;
            float iy = ty + 6.0F * s;
            graphics.blitRounded(
               k.getSlotTextureId(),
               ix,
               iy,
               0.0F,
               0.0F,
               icoW,
               icoH,
               256,
               128,
               256,
               128,
               ColorUtils.withAlpha(-1, (0.88F + 0.12F * this.hoverAnims[i]) * alpha),
               0.0F
            );
         }

         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, k.getDisplayName(), tx + 6.5F * s, ty + th - 12.5F * s, 7.2F * s, ColorUtils.withAlpha(-1, alpha));
         if (k == KnifeType.BUTTERFLY_MARBLE_FADE) {
            String tag = "Wizkhali";
            float ps = 5.0F * s;
            float ptw = Fonts.SFPRO_DISPLAY_BOLD.width(tag, ps);
            float pw = ptw + 7.5F * s;
            float ph = 9.5F * s;
            float px = tx + 4.5F * s;
            float py = ty + 4.5F * s;
            int tagLeft = ColorUtils.withAlpha(-2081123, 0.94F * alpha);
            int tagRight = ColorUtils.withAlpha(-8696321, 0.94F * alpha);
            graphics.fillRoundedGradient(px, py, px + pw, py + ph, tagLeft, tagRight, tagLeft, tagRight, ph * 0.5F);
            Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, tag, px + (pw - ptw) * 0.5F, py + (ph - ps) * 0.5F - 0.5F * s, ps, ColorUtils.withAlpha(-1, alpha));
         }

         if (selected) {
            String txt = "ACTIVE";
            float ps = 5.0F * s;
            float ptw = Fonts.SFPRO_DISPLAY_BOLD.width(txt, ps);
            float pw = ptw + 7.0F * s;
            float ph = 9.5F * s;
            float px = tx + tw - 4.5F * s - pw;
            float py = ty + 4.5F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.92F * alpha);
            graphics.fillRoundedGradient(px, py, px + pw, py + ph, pCol, pCol, pCol, pCol, ph * 0.5F);
            Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, txt, px + (pw - ptw) * 0.5F, py + (ph - ps) * 0.5F - 0.5F * s, ps, ColorUtils.withAlpha(-1, alpha));
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float s = this.uiScale;
         float tw = this.tileW();
         float th = 62.0F * s;
         float gap = 6.0F * s;
         float pad = 6.0F * s;

         for (int i = 0; i < this.knives.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float tx = this.getX() + pad + col * (tw + gap);
            float ty = this.getY() + pad + row * (th + gap);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               this.config.setCustomKnifeType(this.knives[i]);
               if (!this.config.isCustomKnifeEnabled()) {
                  this.config.setCustomKnifeEnabled(true);
               }

               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
