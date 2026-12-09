package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.TitleScreenBackground;
import dev.nocturne.client.gui.UiRippleManager;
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

public final class TitleBgGalleryWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 2;
   private static final float TILE_H = 74.0F;
   private static final float GAP = 7.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final TitleScreenBackground[] items = TitleScreenBackground.values();
   private final float[] hoverAnims = new float[this.items.length];

   public TitleBgGalleryWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.items.length + 2 - 1) / 2);
      float totalH = 12.0F * this.uiScale + rows * 74.0F * this.uiScale + (rows - 1) * 7.0F * this.uiScale;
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
      float usable = Math.max(80.0F, this.getWidth() - 12.0F * this.uiScale - 7.0F * this.uiScale);
      return usable / 2.0F;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileW();
      float th = 74.0F * s;
      float gap = 7.0F * s;
      float pad = 6.0F * s;
      float radius = 8.0F * s;
      int accent = this.config.getAccent().getArgb();
      TitleScreenBackground active = this.config.getTitleScreenBackground();

      for (int i = 0; i < this.items.length; i++) {
         TitleScreenBackground bg = this.items[i];
         int col = i % 2;
         int row = i / 2;
         float tx = this.getX() + pad + col * (tw + gap);
         float ty = this.getY() + pad + row * (th + gap);
         boolean selected = bg == active;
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
         int border = selected ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.14F + 0.28F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + th + 1.0F, border, border, border, border, radius + 1.0F);
         float scrollU = (float)(System.currentTimeMillis() % 22000L / 22000.0 * bg.getTexW());
         graphics.blitRounded(
            bg.getTextureId(),
            tx,
            ty,
            scrollU,
            bg.getTexH() * 0.14F,
            tw,
            th,
            960,
            540,
            bg.getTexW(),
            bg.getTexH(),
            ColorUtils.withAlpha(-1, (0.88F + 0.12F * this.hoverAnims[i]) * alpha),
            radius
         );
         int scrimTop = ColorUtils.withAlpha(-16316403, 0.0F);
         int scrimBot = ColorUtils.withAlpha(-16316403, 0.84F * alpha);
         graphics.fillRoundedGradient(tx, ty + th * 0.45F, tx + tw, ty + th, scrimTop, scrimTop, scrimBot, scrimBot, radius);
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, bg.getDisplayName(), tx + 7.5F * s, ty + th - 13.0F * s, 7.8F * s, ColorUtils.withAlpha(-1, alpha));
         if (selected) {
            String txt = "ACTIVE";
            float ps = 5.2F * s;
            float ptw = Fonts.SFPRO_DISPLAY_BOLD.width(txt, ps);
            float pw = ptw + 8.0F * s;
            float ph = 10.0F * s;
            float px = tx + tw - 5.0F * s - pw;
            float py = ty + 5.0F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.94F * alpha);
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
         float th = 74.0F * s;
         float gap = 7.0F * s;
         float pad = 6.0F * s;

         for (int i = 0; i < this.items.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float tx = this.getX() + pad + col * (tw + gap);
            float ty = this.getY() + pad + row * (th + gap);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               this.config.setTitleScreenBackground(this.items[i]);
               UiRippleManager.spawn((float)event.x(), (float)event.y(), this.config.getAccent().getArgb());
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
