package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.liquid.LiquidRect;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ScrollPanel.ExtendedPaint;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.DevicePixels;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

public final class AssetBubbleGridWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float BUBBLE_HEIGHT = 82.0F;
   private static final float GAP = 8.0F;
   private static final float PAD_X = 6.0F;
   private static final float PAD_Y = 6.0F;
   private final List<AssetBubbleGridWidget.BubbleEntry> entries;
   private final float[] hoverAnims;
   private final float[] activeAnims;
   private float lastPoseX = 0.0F;
   private float lastPoseY = 0.0F;
   private float lastPoseScaleX = 1.0F;
   private float lastPoseScaleY = 1.0F;

   public AssetBubbleGridWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight, List<AssetBubbleGridWidget.BubbleEntry> entries) {
      super(option, ctx, x, y, width, rowHeight);
      this.entries = entries;
      this.hoverAnims = new float[entries.size()];
      this.activeAnims = new float[entries.size()];

      for (int i = 0; i < entries.size(); i++) {
         this.activeAnims[i] = entries.get(i).isEnabled().getAsBoolean() ? 1.0F : 0.0F;
      }

      int rows = Math.max(1, (entries.size() + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 82.0F * this.uiScale + (rows - 1) * 8.0F * this.uiScale;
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

   private float bubbleWidth() {
      float usable = Math.max(60.0F, this.getWidth() - 12.0F * this.uiScale - 16.0F * this.uiScale);
      return usable / 3.0F;
   }

   private float bubbleX(int col) {
      return this.getX() + 6.0F * this.uiScale + col * (this.bubbleWidth() + 8.0F * this.uiScale);
   }

   private float bubbleY(int row) {
      return this.getY() + 6.0F * this.uiScale + row * (82.0F * this.uiScale + 8.0F * this.uiScale);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      Matrix3x2fStack pose = graphics.pose();
      if (DevicePixels.isAxisAligned(pose)) {
         this.lastPoseScaleX = pose.m00();
         this.lastPoseScaleY = pose.m11();
         this.lastPoseX = pose.m20();
         this.lastPoseY = pose.m21();
      }

      float s = this.uiScale;
      float bw = this.bubbleWidth();
      float bh = 82.0F * s;
      float radius = 11.0F * s;
      int accent = NocturneClientConfig.getInstance().getAccent().getArgb();

      for (int i = 0; i < this.entries.size(); i++) {
         AssetBubbleGridWidget.BubbleEntry entry = this.entries.get(i);
         int col = i % 3;
         int row = i / 3;
         float bx = this.bubbleX(col);
         float by = this.bubbleY(row);
         boolean enabled = entry.isEnabled().getAsBoolean();
         boolean hovered = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= bx
            && mouseX <= bx + bw
            && mouseY >= by
            && mouseY <= by + bh;
         if (hovered) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         this.hoverAnims[i] = MathUtils.approach(this.hoverAnims[i], hovered ? 1.0F : 0.0F, 15.0F, dt);
         this.activeAnims[i] = MathUtils.approach(this.activeAnims[i], enabled ? 1.0F : 0.0F, 14.0F, dt);
         float hover = this.hoverAnims[i];
         float act = this.activeAnims[i];
         int borderCol = act > 0.02F
            ? ColorUtils.withAlpha(accent, (0.35F + 0.35F * act + 0.18F * hover) * alpha)
            : ColorUtils.withAlpha(16777215, (0.09F + 0.12F * hover) * alpha);
         graphics.fillRoundedGradient(bx - 0.8F, by - 0.8F, bx + bw + 0.8F, by + bh + 0.8F, borderCol, borderCol, borderCol, borderCol, radius + 0.8F);
         int baseTop = enabled ? -15461090 : -15855594;
         int baseBot = enabled ? -15855592 : -16053231;
         int fillTop = ColorUtils.withAlpha(baseTop, alpha * (0.94F + 0.06F * hover));
         int fillBot = ColorUtils.withAlpha(baseBot, alpha * (0.94F + 0.06F * hover));
         graphics.fillRoundedGradient(bx, by, bx + bw, by + bh, fillTop, fillTop, fillBot, fillBot, radius);
         if (hover > 0.01F) {
            int hTint = ColorUtils.withAlpha(285212671, hover * alpha);
            graphics.fillRoundedGradient(bx, by, bx + bw, by + bh, hTint, hTint, hTint, hTint, radius);
         }

         if (act > 0.02F) {
            int glowTop = ColorUtils.withAlpha(accent, 0.22F * act * alpha);
            int glowBot = ColorUtils.withAlpha(accent, 0.0F);
            graphics.fillRoundedGradient(bx, by, bx + bw, by + bh * 0.58F, glowTop, glowTop, glowBot, glowBot, radius);
         }

         float dotSize = 5.0F * s;
         float dotX = bx + bw - 8.0F * s - dotSize;
         float dotY = by + 8.0F * s;
         int dotCol = enabled ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(822083583, alpha);
         graphics.fillRoundedGradient(dotX, dotY, dotX + dotSize, dotY + dotSize, dotCol, dotCol, dotCol, dotCol, dotSize * 0.5F);
         float circleSize = 32.0F * s;
         float cx = bx + (bw - circleSize) * 0.5F;
         float cy = by + 13.0F * s;
         int circleBg = enabled
            ? ColorUtils.withAlpha(accent, (0.2F + 0.08F * hover) * alpha)
            : ColorUtils.withAlpha(352321535, (0.85F + 0.15F * hover) * alpha);
         graphics.fillRoundedGradient(cx, cy, cx + circleSize, cy + circleSize, circleBg, circleBg, circleBg, circleBg, circleSize * 0.5F);
         float iconSize = 18.0F * s;
         int iconTint = enabled ? ColorUtils.withAlpha(-1, alpha) : ColorUtils.withAlpha(-7564120, (0.72F + 0.2F * hover) * alpha);
         graphics.blitRounded(
            entry.icon(),
            cx + (circleSize - iconSize) * 0.5F,
            cy + (circleSize - iconSize) * 0.5F,
            0.0F,
            0.0F,
            iconSize,
            iconSize,
            128,
            128,
            128,
            128,
            iconTint,
            0.0F
         );
         float nameSize = 8.4F * s;
         float nameW = Fonts.SFPRO_DISPLAY_MEDIUM.width(entry.name(), nameSize);
         float nameY = cy + circleSize + 6.5F * s;
         int nameCol = enabled
            ? ColorUtils.withAlpha(Theme.get().label(), alpha)
            : ColorUtils.withAlpha(Theme.get().secondaryLabel(), alpha * (0.82F + 0.18F * hover));
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(graphics, entry.name(), bx + (bw - nameW) * 0.5F, nameY, nameSize, nameCol);
         String sub = hover > 0.35F ? "Right-click: Options" : entry.statusText().get();
         float subSize = 6.4F * s;
         float subW = Fonts.SFPRO_DISPLAY.width(sub, subSize);
         int subCol = hover > 0.35F ? ColorUtils.withAlpha(accent, alpha * 0.9F) : ColorUtils.withAlpha(Theme.get().tertiaryLabel(), alpha * 0.9F);
         Fonts.SFPRO_DISPLAY.extract(graphics, sub, bx + (bw - subW) * 0.5F, nameY + 11.0F * s, subSize, subCol);
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (this.isInteractive() && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float bw = this.bubbleWidth();
         float bh = 82.0F * this.uiScale;

         for (int i = 0; i < this.entries.size(); i++) {
            int col = i % 3;
            int row = i / 3;
            float bx = this.bubbleX(col);
            float by = this.bubbleY(row);
            if (event.x() >= bx && event.x() <= bx + bw && event.y() >= by && event.y() <= by + bh) {
               AssetBubbleGridWidget.BubbleEntry entry = this.entries.get(i);
               if (event.button() == 0) {
                  entry.onLeftClickToggle().run();
                  return true;
               }

               if (event.button() == 1 && this.ctx != null && this.ctx.onOpenCenteredPopover() != null) {
                  AssetOptionsPopover.Builder builder = new AssetOptionsPopover.Builder();
                  entry.optionsBuilder().accept(builder);
                  float sx = this.lastPoseScaleX * bx + this.lastPoseX;
                  float sy = this.lastPoseScaleY * by + this.lastPoseY;
                  float sw = this.lastPoseScaleX * bw;
                  float sh = this.lastPoseScaleY * bh;
                  LiquidRect anchor = new LiquidRect(sx, sy, sw, sh, 11.0F * this.uiScale);
                  AssetOptionsPopover popover = new AssetOptionsPopover(entry.name(), entry.icon(), this.uiScale, builder.build(), entry.onPopoverClosed());
                  this.ctx.onOpenCenteredPopover().accept(anchor, popover);
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public record BubbleEntry(
      String id,
      String name,
      Identifier icon,
      BooleanSupplier isEnabled,
      Supplier<String> statusText,
      Runnable onLeftClickToggle,
      Consumer<AssetOptionsPopover.Builder> optionsBuilder,
      Runnable onPopoverClosed
   ) {
   }
}
