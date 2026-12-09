package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.crosshair.CrosshairStyle;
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

public final class CrosshairPreviewWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final CrosshairStyle[] styles = CrosshairStyle.values();
   private final float[] hoverAnims = new float[this.styles.length];

   public CrosshairPreviewWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      this.setHeight(Math.round(118.0F * this.uiScale));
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

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float pad = 6.0F * s;
      float x0 = this.getX() + pad;
      float y0 = this.getY() + pad;
      float w = this.getWidth() - pad * 2.0F;
      float stageH = 68.0F * s;
      float radius = 9.0F * s;
      int accent = this.config.getAccent().getArgb();
      float midX = x0 + w * 0.5F;
      graphics.fillRoundedGradient(
         x0,
         y0,
         x0 + w,
         y0 + stageH,
         ColorUtils.withAlpha(-16118506, alpha),
         ColorUtils.withAlpha(-12686424, alpha),
         ColorUtils.withAlpha(-15525594, alpha),
         ColorUtils.withAlpha(-8604952, alpha),
         radius
      );
      int guideCol = ColorUtils.withAlpha(-1, 0.1F * alpha);
      graphics.fill(midX - 0.5F, y0 + 6.0F * s, midX + 0.5F, y0 + stageH - 6.0F * s, guideCol, null);
      graphics.fill(x0 + 12.0F * s, y0 + stageH * 0.5F - 0.5F, x0 + w - 12.0F * s, y0 + stageH * 0.5F + 0.5F, guideCol, null);
      CrosshairStyle active = this.config.getCrosshairStyle();
      float opacity = this.config.getCrosshairOpacity();
      int mainCol = ColorUtils.withAlpha(this.config.getCrosshairColor().getArgb(), opacity * alpha);
      int shadowCol = ColorUtils.withAlpha(-16777216, opacity * 0.6F * alpha);
      float drawSize = Math.max(14.0F * s, Math.min(stageH - 12.0F * s, 22.0F * s * this.config.getCrosshairScale()));
      float cx = midX - drawSize * 0.5F;
      float cy = y0 + (stageH - drawSize) * 0.5F;
      graphics.blitRounded(active.getTextureId(), cx + 1.0F, cy + 1.0F, 0.0F, 0.0F, drawSize, drawSize, 64, 64, 64, 64, shadowCol, 0.0F);
      graphics.blitRounded(active.getTextureId(), cx, cy, 0.0F, 0.0F, drawSize, drawSize, 64, 64, 64, 64, mainCol, 0.0F);
      Fonts.SFPRO_DISPLAY_BOLD
         .extract(
            graphics, "LIVE PREVIEW · " + active.getDisplayName().toUpperCase(), x0 + 8.0F * s, y0 + 7.0F * s, 6.4F * s, ColorUtils.withAlpha(-1, 0.8F * alpha)
         );
      float barY = y0 + stageH + 7.0F * s;
      float barH = 30.0F * s;
      float gap = 5.0F * s;
      float cellW = (w - gap * (this.styles.length - 1)) / this.styles.length;

      for (int i = 0; i < this.styles.length; i++) {
         CrosshairStyle st = this.styles[i];
         float bx = x0 + i * (cellW + gap);
         boolean sel = st == active;
         boolean hov = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= bx
            && mouseX <= bx + cellW
            && mouseY >= barY
            && mouseY <= barY + barH;
         if (hov) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hov ? 1.0F : 0.0F, 16.0F, dt);
         int bg = sel ? ColorUtils.withAlpha(-15328469, alpha) : ColorUtils.withAlpha(-1, (0.06F + 0.08F * this.hoverAnims[i]) * alpha);
         int border = sel ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.12F + 0.2F * this.hoverAnims[i]) * alpha);
         float borderW = sel ? 1.5F : 0.8F;
         graphics.fillRoundedGradient(bx - borderW, barY - borderW, bx + cellW + borderW, barY + barH + borderW, border, border, border, border, 7.2F * s);
         graphics.fillRoundedGradient(bx, barY, bx + cellW, barY + barH, bg, bg, bg, bg, 6.5F * s);
         float icoSize = Math.min(cellW - 8.0F * s, barH - 9.0F * s);
         float ix = bx + (cellW - icoSize) * 0.5F;
         float iy = barY + (barH - icoSize) * 0.5F - (sel ? 1.0F * s : 0.0F);
         graphics.blitRounded(
            st.getTextureId(), ix + 0.9F, iy + 0.9F, 0.0F, 0.0F, icoSize, icoSize, 64, 64, 64, 64, ColorUtils.withAlpha(-16777216, 0.72F * alpha), 0.0F
         );
         int icoCol = ColorUtils.withAlpha(-1, (sel ? 1.0F : 0.76F + 0.24F * this.hoverAnims[i]) * alpha);
         graphics.blitRounded(st.getTextureId(), ix, iy, 0.0F, 0.0F, icoSize, icoSize, 64, 64, 64, 64, icoCol, 0.0F);
         if (sel) {
            float uW = cellW * 0.48F;
            float uH = 2.0F * s;
            float ux = bx + (cellW - uW) * 0.5F;
            float uy = barY + barH - 3.2F * s;
            int uCol = ColorUtils.withAlpha(accent, alpha);
            graphics.fillRoundedGradient(ux, uy, ux + uW, uy + uH, uCol, uCol, uCol, uCol, uH * 0.5F);
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float s = this.uiScale;
         float pad = 6.0F * s;
         float x0 = this.getX() + pad;
         float w = this.getWidth() - pad * 2.0F;
         float barY = this.getY() + pad + 68.0F * s + 7.0F * s;
         float barH = 30.0F * s;
         float gap = 5.0F * s;
         float cellW = (w - gap * (this.styles.length - 1)) / this.styles.length;

         for (int i = 0; i < this.styles.length; i++) {
            float bx = x0 + i * (cellW + gap);
            if (event.x() >= bx && event.x() <= bx + cellW && event.y() >= barY && event.y() <= barY + barH) {
               this.config.setCrosshairStyle(this.styles[i]);
               if (!this.config.isCrosshairEnabled()) {
                  this.config.setCrosshairEnabled(true);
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
