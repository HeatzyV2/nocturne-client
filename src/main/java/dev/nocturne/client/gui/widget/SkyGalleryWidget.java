package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.sky.CustomSkyTheme;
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

public final class SkyGalleryWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float TILE_HEIGHT = 68.0F;
   private static final float GAP = 7.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final CustomSkyTheme[] themes = CustomSkyTheme.values();
   private final float[] hoverAnims = new float[this.themes.length];
   private static int warmedCount = 0;

   public SkyGalleryWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.themes.length + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 68.0F * this.uiScale + (rows - 1) * 7.0F * this.uiScale;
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

   private float tileWidth() {
      float usable = Math.max(60.0F, this.getWidth() - 12.0F * this.uiScale - 14.0F * this.uiScale);
      return usable / 3.0F;
   }

   private float tileX(int col) {
      return this.getX() + 6.0F * this.uiScale + col * (this.tileWidth() + 7.0F * this.uiScale);
   }

   private float tileY(int row) {
      return this.getY() + 6.0F * this.uiScale + row * (68.0F * this.uiScale + 7.0F * this.uiScale);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileWidth();
      float th = 68.0F * s;
      float radius = 9.0F * s;
      int accent = this.config.getAccent().getArgb();
      boolean skyOn = this.config.isCustomSkyEnabled();
      CustomSkyTheme activeTheme = this.config.getCustomSkyTheme();
      if (warmedCount < this.themes.length) {
         warmedCount = Math.min(this.themes.length, warmedCount + 3);
      }

      for (int i = 0; i < this.themes.length; i++) {
         CustomSkyTheme theme = this.themes[i];
         int col = i % 3;
         int row = i / 3;
         float tx = this.tileX(col);
         float ty = this.tileY(row);
         boolean selected = skyOn && theme == activeTheme;
         boolean hovered = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= tx
            && mouseX <= tx + tw
            && mouseY >= ty
            && mouseY <= ty + th;
         if (hovered) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hovered ? 1.0F : 0.0F, 15.0F, dt);
         int borderCol = selected ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.12F + 0.22F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + th + 1.0F, borderCol, borderCol, borderCol, borderCol, radius + 1.0F);
         if (i < warmedCount) {
            graphics.blitRounded(
               theme.getThumbTextureId(),
               tx,
               ty,
               0.0F,
               0.0F,
               tw,
               th,
               256,
               128,
               256,
               128,
               ColorUtils.withAlpha(-1, alpha * (0.88F + 0.12F * this.hoverAnims[i])),
               radius
            );
         } else {
            int topC = ColorUtils.withAlpha(0xFF000000 | theme.getSkyRgb(), alpha);
            int botC = ColorUtils.withAlpha(0xFF000000 | theme.getFogRgb(), alpha);
            graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th, topC, topC, botC, botC, radius);
         }

         graphics.fillRoundedGradient(
            tx,
            ty + th * 0.45F,
            tx + tw,
            ty + th,
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(-670759414, alpha),
            ColorUtils.withAlpha(-670759414, alpha),
            radius
         );
         float labelSize = 8.0F * s;
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, theme.getDisplayName(), tx + 7.0F * s, ty + th - 14.0F * s, labelSize, ColorUtils.withAlpha(-1, alpha));
         if (selected) {
            float pillW = 28.0F * s;
            float pillH = 11.5F * s;
            float px = tx + tw - 5.5F * s - pillW;
            float py = ty + 5.5F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.92F * alpha);
            graphics.fillRoundedGradient(px, py, px + pillW, py + pillH, pCol, pCol, pCol, pCol, pillH * 0.5F);
            float pSize = 5.8F * s;
            float pW = Fonts.SFPRO_DISPLAY_BOLD.width("ACTIVE", pSize);
            float pBase = py + pillH * 0.5F + pSize * 0.59043F * 0.5F;
            Fonts.SFPRO_DISPLAY_BOLD
               .extract(
                  graphics, "ACTIVE", px + (pillW - pW) * 0.5F, Fonts.SFPRO_DISPLAY_BOLD.topForBaseline(pBase, pSize), pSize, ColorUtils.withAlpha(-1, alpha)
               );
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive() && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float tw = this.tileWidth();
         float th = 68.0F * this.uiScale;

         for (int i = 0; i < this.themes.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float tx = this.tileX(col);
            float ty = this.tileY(row);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               this.config.setCustomSkyTheme(this.themes[i]);
               this.config.setCustomSkyEnabled(true);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
