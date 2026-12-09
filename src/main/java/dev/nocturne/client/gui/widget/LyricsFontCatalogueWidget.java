package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.spotify.LyricsFontStyle;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

public final class LyricsFontCatalogueWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 2;
   private static final float TILE_H = 44.0F;
   private static final float GAP = 6.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final LyricsFontStyle[] fonts = LyricsFontStyle.values();
   private final float[] hoverAnims = new float[this.fonts.length];

   public LyricsFontCatalogueWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.fonts.length + 2 - 1) / 2);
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

   private float tileW() {
      float usable = Math.max(80.0F, this.getWidth() - 12.0F * this.uiScale - 6.0F * this.uiScale);
      return usable / 2.0F;
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileW();
      float th = 44.0F * s;
      float gap = 6.0F * s;
      float pad = 6.0F * s;
      float radius = 8.0F * s;
      int accent = this.config.getAccent().getArgb();
      int lyricCol = this.config.getSpotifyLyricsColor().getActiveArgb();
      LyricsFontStyle active = this.config.getSpotifyLyricsFont();
      Minecraft mc = Minecraft.getInstance();
      Font tr = mc != null ? mc.font : null;
      GuiGraphics dc = graphics.context() != null ? graphics.context().extractor() : null;

      for (int i = 0; i < this.fonts.length; i++) {
         LyricsFontStyle style = this.fonts[i];
         int col = i % 2;
         int row = i / 2;
         float tx = this.getX() + pad + col * (tw + gap);
         float ty = this.getY() + pad + row * (th + gap);
         boolean selected = style == active;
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
         int border = selected ? ColorUtils.withAlpha(accent, 0.95F * alpha) : ColorUtils.withAlpha(-1, (0.1F + 0.18F * this.hoverAnims[i]) * alpha);
         int bgTop = selected ? ColorUtils.withAlpha(accent, 0.22F * alpha) : ColorUtils.withAlpha(-15723748, (0.85F + 0.12F * this.hoverAnims[i]) * alpha);
         int bgBot = ColorUtils.withAlpha(-16118766, 0.92F * alpha);
         graphics.fillRoundedGradient(tx - 0.8F, ty - 0.8F, tx + tw + 0.8F, ty + th + 0.8F, border, border, border, border, radius + 0.8F);
         graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th, bgTop, bgTop, bgBot, bgBot, radius);
         Fonts.SFPRO_DISPLAY_BOLD
            .extract(graphics, style.getDisplayName(), tx + 8.0F * s, ty + 6.0F * s, 6.8F * s, ColorUtils.withAlpha(selected ? -1 : -4669232, alpha));
         if (selected) {
            float pw = 28.0F * s;
            float ph = 10.0F * s;
            float px = tx + tw - 6.0F * s - pw;
            float py = ty + 5.0F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.9F * alpha);
            graphics.fillRoundedGradient(px, py, px + pw, py + ph, pCol, pCol, pCol, pCol, ph * 0.5F);
            float ps = 5.4F * s;
            float ptw = Fonts.SFPRO_DISPLAY_BOLD.width("ACTIVE", ps);
            Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, "ACTIVE", px + (pw - ptw) * 0.5F, py + (ph - ps) * 0.5F - 0.5F * s, ps, ColorUtils.withAlpha(-1, alpha));
         }

         if (tr != null && dc != null && alpha > 0.15F) {
            Component sample = Component.literal("Nocturne").setStyle(style.applyTo(Style.EMPTY));
            int textA = Math.max(8, Math.min(255, Math.round(alpha * 255.0F)));
            int sampleCol = textA << 24 | (selected ? lyricCol : -1380360) & 16777215;
            dc.drawString(tr, sample, Math.round(tx + 8.0F * s), Math.round(ty + th - 16.0F * s), sampleCol, true);
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float s = this.uiScale;
         float tw = this.tileW();
         float th = 44.0F * s;
         float gap = 6.0F * s;
         float pad = 6.0F * s;

         for (int i = 0; i < this.fonts.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float tx = this.getX() + pad + col * (tw + gap);
            float ty = this.getY() + pad + row * (th + gap);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               this.config.setSpotifyLyricsFont(this.fonts[i]);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
