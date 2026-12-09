package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.glint.CustomGlintController;
import dev.nocturne.client.glint.CustomGlintStyle;
import dev.nocturne.client.glint.GlintTargetMode;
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
import net.minecraft.client.input.MouseButtonEvent;

public final class GlintGalleryWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float TILE_HEIGHT = 60.0F;
   private static final float GAP = 7.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final CustomGlintStyle[] styles = CustomGlintStyle.values();
   private final float[] hoverAnims = new float[this.styles.length];

   public GlintGalleryWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.styles.length + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 60.0F * this.uiScale + (rows - 1) * 7.0F * this.uiScale;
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
      return this.getY() + 6.0F * this.uiScale + row * (60.0F * this.uiScale + 7.0F * this.uiScale);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileWidth();
      float th = 60.0F * s;
      float radius = 9.0F * s;
      int accent = this.config.getAccent().getArgb();
      boolean enabled = this.config.isCustomGlintEnabled();
      CustomGlintStyle itemStyle = this.config.getCustomGlintItemStyle();
      CustomGlintStyle armorStyle = this.config.getCustomGlintArmorStyle();
      float scrollU = (float)(System.currentTimeMillis() % 7000L / 7000.0 * 256.0);
      float scrollV = (float)(System.currentTimeMillis() % 9500L / 9500.0 * 256.0);
      int tintArgb = this.config.isCustomGlintTintEnabled() ? this.config.getCustomGlintColor().getArgb() : -1;

      for (int i = 0; i < this.styles.length; i++) {
         CustomGlintStyle style = this.styles[i];
         int col = i % 3;
         int row = i / 3;
         float tx = this.tileX(col);
         float ty = this.tileY(row);
         boolean isItem = enabled && style == itemStyle;
         boolean isArmor = enabled && style == armorStyle;
         boolean selected = isItem || isArmor;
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
         int borderCol = selected ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.11F + 0.22F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + th + 1.0F, borderCol, borderCol, borderCol, borderCol, radius + 1.0F);
         graphics.fillRoundedGradient(
            tx,
            ty,
            tx + tw,
            ty + th,
            ColorUtils.withAlpha(-16118766, alpha),
            ColorUtils.withAlpha(-16118766, alpha),
            ColorUtils.withAlpha(-16382197, alpha),
            ColorUtils.withAlpha(-16382197, alpha),
            radius
         );
         if (style.isNone()) {
            String sub = "VANILLA";
            float subSz = 6.8F * s;
            float subW = Fonts.SFPRO_DISPLAY_MEDIUM.width(sub, subSz);
            Fonts.SFPRO_DISPLAY_MEDIUM
               .extract(
                  graphics, sub, tx + (tw - subW) * 0.5F, ty + th * 0.36F, subSz, ColorUtils.withAlpha(-7629913, (0.68F + 0.25F * this.hoverAnims[i]) * alpha)
               );
         } else {
            graphics.blitRounded(
               style.getTextureId(),
               tx,
               ty,
               scrollU,
               scrollV,
               tw,
               th,
               160,
               96,
               256,
               256,
               ColorUtils.withAlpha(tintArgb, alpha * (0.85F + 0.15F * this.hoverAnims[i])),
               radius
            );
         }

         graphics.fillRoundedGradient(
            tx,
            ty + th * 0.42F,
            tx + tw,
            ty + th,
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(-570096118, alpha),
            ColorUtils.withAlpha(-570096118, alpha),
            radius
         );
         float labelSize = 7.6F * s;
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, style.getDisplayName(), tx + 6.5F * s, ty + th - 13.0F * s, labelSize, ColorUtils.withAlpha(-1, alpha));
         if (selected) {
            String badge = isItem && isArmor ? "BOTH" : (isItem ? "ITEM" : "ARMOR");
            float pSize = 5.6F * s;
            float bw = Fonts.SFPRO_DISPLAY_BOLD.width(badge, pSize) + 8.0F * s;
            float bh = 11.0F * s;
            float px = tx + tw - 5.0F * s - bw;
            float py = ty + 5.0F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.92F * alpha);
            graphics.fillRoundedGradient(px, py, px + bw, py + bh, pCol, pCol, pCol, pCol, bh * 0.5F);
            float pBase = py + bh * 0.5F + pSize * 0.59043F * 0.5F;
            Fonts.SFPRO_DISPLAY_BOLD
               .extract(graphics, badge, px + 4.0F * s, Fonts.SFPRO_DISPLAY_BOLD.topForBaseline(pBase, pSize), pSize, ColorUtils.withAlpha(-1, alpha));
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive() && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float tw = this.tileWidth();
         float th = 60.0F * this.uiScale;

         for (int i = 0; i < this.styles.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float tx = this.tileX(col);
            float ty = this.tileY(row);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               CustomGlintStyle chosen = this.styles[i];
               GlintTargetMode target = this.config.getCustomGlintTargetMode();
               if (target == GlintTargetMode.BOTH || target == GlintTargetMode.ITEMS) {
                  this.config.setCustomGlintItemStyle(chosen);
               }

               if (target == GlintTargetMode.BOTH || target == GlintTargetMode.ARMOR) {
                  this.config.setCustomGlintArmorStyle(chosen);
               }

               this.config.setCustomGlintEnabled(true);
               CustomGlintController.applyNow(Minecraft.getInstance());
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
