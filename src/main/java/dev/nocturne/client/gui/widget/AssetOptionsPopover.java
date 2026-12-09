package dev.nocturne.client.gui.widget;

import com.mojang.blaze3d.platform.InputConstants.Type;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import main.walksy.lib.core.gui.liquid.LiquidRect;
import main.walksy.lib.core.gui.liquid.MorphProfile;
import main.walksy.lib.core.gui.modal.PopoverHost.PopoverContent;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ScrollGlide;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.Cursors.Cursor;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import main.walksy.lib.core.utils.ColorUtils;
import main.walksy.lib.core.utils.MathUtils;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

public final class AssetOptionsPopover implements PopoverContent {
   private static final int LAYER = 35;
   private static final float BASE_WIDTH = 236.0F;
   private static final float HEADER_H = 30.0F;
   private static final float ROW_H = 24.0F;
   private static final float PAD = 10.0F;
   private static final int MAX_VISIBLE_ROWS = 7;
   private final String title;
   private final Identifier icon;
   private final float uiScale;
   private final List<AssetOptionsPopover.Row> rows;
   private final Runnable onClose;
   private final GlassStyle glassStyle;
   private final ScrollGlide glide = new ScrollGlide();
   private float scrollY = 0.0F;
   private float scrollTarget = 0.0F;
   private int draggingSliderIndex = -1;
   private AssetOptionsPopover.KeybindRow listeningKeybind = null;
   private boolean closing = false;

   public AssetOptionsPopover(String title, Identifier icon, float uiScale, List<AssetOptionsPopover.Row> rows, Runnable onClose) {
      this.title = title;
      this.icon = icon;
      this.uiScale = uiScale;
      this.rows = rows;
      this.onClose = onClose;
      this.glassStyle = new GlassStyle()
         .layer(35)
         .blurRadius(14)
         .tint(723986, 0.96F)
         .refractionStrength(0.0F)
         .refractionThickness(0.0F)
         .refractionFactor(1.0F)
         .fresnelFactor(0.0F)
         .glareFactor(0.0F)
         .brightEdge(0.0F)
         .edgeDarken(0, 0.0F)
         .innerShadow(0.0F)
         .rimLight(16777215, 0.05F)
         .outline(0.85F, 16777215, 0.16F)
         .shadow(16.0F, 1.0F, 0.0F, 5.0F)
         .shadowColor(0, 0.58F);
   }

   @Override
   public GlassStyle originStyle() {
      return this.glassStyle.scaled(this.uiScale);
   }

   @Override
   public boolean keepsOriginStyle() {
      return true;
   }

   @Override
   public boolean bouncyOpen() {
      return false;
   }

   @Override
   public boolean ridesContent() {
      return false;
   }

   @Override
   public MorphProfile morphProfile() {
      return MorphProfile.dropdown();
   }

   @Override
   public boolean bridged() {
      return false;
   }

   @Override
   public void onCloseBegan() {
      this.closing = true;
      this.draggingSliderIndex = -1;
   }

   @Override
   public void onClosed() {
      this.draggingSliderIndex = -1;
      if (this.onClose != null) {
         this.onClose.run();
      }
   }

   @Override
   public LiquidRect liveAnchor() {
      return null;
   }

   @Override
   public boolean landsOnAnchor() {
      return false;
   }

   @Override
   public int preferredWidth() {
      return Math.round(236.0F * this.uiScale);
   }

   @Override
   public int preferredHeight() {
      int visibleRows = Math.min(Math.max(1, this.rows.size()), 7);
      float h = (30.0F + visibleRows * 24.0F + 10.0F) * this.uiScale;
      return Math.round(h);
   }

   private float viewportTop(int panelY) {
      return panelY + 30.0F * this.uiScale;
   }

   private float viewportHeight(int panelH) {
      return Math.max(20.0F, panelH - 36.0F * this.uiScale);
   }

   private float maxScroll(int panelH) {
      float total = this.rows.size() * 24.0F * this.uiScale;
      return Math.max(0.0F, total - this.viewportHeight(panelH));
   }

   @Override
   public void extract(WLGraphics2D graphics, int panelX, int panelY, int panelW, int panelH, int mouseX, int mouseY, float delta, float reveal) {
      float dt = Math.max(0.001F, delta / 20.0F);
      float s = this.uiScale;
      int accent = NocturneClientConfig.getInstance().getAccent().getArgb();
      float stripH = Math.max(1.2F, 1.4F * s);
      graphics.fillRoundedGradient(
         panelX + 10.0F * s,
         panelY + 0.5F,
         panelX + panelW - 10.0F * s,
         panelY + 0.5F + stripH,
         ColorUtils.withAlpha(accent, 0.85F * reveal),
         ColorUtils.withAlpha(accent, 0.15F * reveal),
         ColorUtils.withAlpha(accent, 0.85F * reveal),
         ColorUtils.withAlpha(accent, 0.15F * reveal),
         stripH * 0.5F
      );
      float pad = 10.0F * s;
      float iconSize = 13.0F * s;
      float headerMidY = panelY + 30.0F * s * 0.5F;
      float textX = panelX + pad;
      if (this.icon != null) {
         graphics.blitRounded(
            this.icon, textX, headerMidY - iconSize * 0.5F, 0.0F, 0.0F, iconSize, iconSize, 128, 128, 128, 128, ColorUtils.withAlpha(accent, reveal), 0.0F
         );
         textX += iconSize + 6.0F * s;
      }

      float titleSize = 9.5F * s;
      float titleBase = headerMidY + titleSize * 0.59043F * 0.5F;
      Fonts.SFPRO_DISPLAY_BOLD
         .extract(
            graphics,
            this.title,
            textX,
            Fonts.SFPRO_DISPLAY_BOLD.topForBaseline(titleBase, titleSize),
            titleSize,
            ColorUtils.withAlpha(Theme.get().label(), reveal)
         );
      float divY = panelY + 30.0F * s - 1.0F;
      graphics.fill(panelX + pad, divY, panelX + panelW - pad, divY + 0.8F, ColorUtils.withAlpha(486539263, reveal), null);
      float max = this.maxScroll(panelH);
      this.scrollTarget = Mth.clamp(this.scrollTarget, 0.0F, max);
      this.scrollY = Mth.clamp(this.glide.step(this.scrollY, this.scrollTarget, 18.0F, dt), 0.0F, max);
      float shownScroll = ScrollGlide.shown(this.scrollY);
      float vpTop = this.viewportTop(panelY);
      float vpH = this.viewportHeight(panelH);
      float rowH = 24.0F * s;
      float labelSize = 8.2F * s;
      graphics.enableScissor(panelX, Math.round(vpTop), panelX + panelW, Math.round(vpTop + vpH));

      try {
         for (int i = 0; i < this.rows.size(); i++) {
            float ry = vpTop + i * rowH - shownScroll;
            if (!(ry + rowH <= vpTop) && !(ry >= vpTop + vpH)) {
               AssetOptionsPopover.Row row = this.rows.get(i);
               boolean hovered = !this.closing
                  && mouseX >= panelX + pad
                  && mouseX <= panelX + panelW - pad
                  && mouseY >= Math.max(vpTop, ry)
                  && mouseY < Math.min(vpTop + vpH, ry + rowH);
               if (hovered) {
                  WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
               }

               row.hoverAnim = MathUtils.approach(row.hoverAnim, hovered ? 1.0F : 0.0F, 16.0F, dt);
               if (row.hoverAnim > 0.005F) {
                  int hCol = ColorUtils.withAlpha(352321535, reveal * row.hoverAnim);
                  graphics.fillRoundedGradient(
                     panelX + 6.0F * s, ry + 1.5F * s, panelX + panelW - 6.0F * s, ry + rowH - 1.5F * s, hCol, hCol, hCol, hCol, 5.0F * s
                  );
               }

               float base = ry + rowH * 0.5F + labelSize * 0.59043F * 0.5F;
               Fonts.SFPRO_DISPLAY
                  .extract(
                     graphics,
                     row.label,
                     panelX + pad,
                     Fonts.SFPRO_DISPLAY.topForBaseline(base, labelSize),
                     labelSize,
                     ColorUtils.withAlpha(Theme.get().label(), reveal * 0.92F)
                  );
               float rightX = panelX + panelW - pad;
               row.renderControl(graphics, rightX, ry, rowH, s, dt, reveal, accent);
               if (i < this.rows.size() - 1) {
                  graphics.fill(panelX + pad, ry + rowH - 0.5F, panelX + panelW - pad, ry + rowH, ColorUtils.withAlpha(285212671, reveal), null);
               }
            }
         }

         if (max > 0.5F) {
            float thumbH = Math.max(16.0F * s, vpH * (vpH / (vpH + max)));
            float thumbY = vpTop + (vpH - thumbH) * (this.scrollY / max);
            float barW = 2.0F * s;
            float barX = panelX + panelW - 3.5F * s - barW;
            int barCol = ColorUtils.withAlpha(1174405119, reveal);
            graphics.fillRoundedGradient(barX, thumbY, barX + barW, thumbY + thumbH, barCol, barCol, barCol, barCol, barW * 0.5F);
         }
      } finally {
         graphics.disableScissor();
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick, int panelX, int panelY, int panelW, int panelH) {
      if (!this.closing && event.button() == 0) {
         float vpTop = this.viewportTop(panelY);
         float vpH = this.viewportHeight(panelH);
         if (!(event.y() < vpTop) && !(event.y() > vpTop + vpH)) {
            float rowH = 24.0F * this.uiScale;
            int idx = (int)((event.y() - vpTop + this.scrollY) / rowH);
            if (idx >= 0 && idx < this.rows.size()) {
               AssetOptionsPopover.Row row = this.rows.get(idx);
               if (this.listeningKeybind != null && this.listeningKeybind != row) {
                  this.listeningKeybind.listening = false;
                  this.listeningKeybind = null;
               }

               float rightX = panelX + panelW - 10.0F * this.uiScale;
               if (row instanceof AssetOptionsPopover.SliderRow slider) {
                  this.draggingSliderIndex = idx;
                  slider.applyMouseX(event.x(), rightX, this.uiScale);
               } else if (row instanceof AssetOptionsPopover.KeybindRow kb) {
                  kb.listening = !kb.listening;
                  this.listeningKeybind = kb.listening ? kb : null;
               } else {
                  row.onClick();
               }

               return true;
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return false;
      }
   }

   @Override
   public boolean keyPressed(KeyEvent event) {
      if (this.listeningKeybind != null) {
         int code = event.key();
         if (code != 256 && code > 0) {
            this.listeningKeybind.setter.accept(code);
         }

         this.listeningKeybind.listening = false;
         this.listeningKeybind = null;
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY, int panelX, int panelY, int panelW, int panelH) {
      if (this.draggingSliderIndex >= 0 && this.draggingSliderIndex < this.rows.size()) {
         AssetOptionsPopover.Row row = this.rows.get(this.draggingSliderIndex);
         if (row instanceof AssetOptionsPopover.SliderRow slider) {
            float rightX = panelX + panelW - 10.0F * this.uiScale;
            slider.applyMouseX(event.x(), rightX, this.uiScale);
            return true;
         }
      }

      return false;
   }

   @Override
   public boolean mouseReleased(MouseButtonEvent event) {
      this.draggingSliderIndex = -1;
      return false;
   }

   @Override
   public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY, int panelX, int panelY, int panelW, int panelH) {
      float max = this.maxScroll(panelH);
      if (!this.closing && !(max <= 0.0F)) {
         this.scrollTarget = Mth.clamp(this.scrollTarget - (float)scrollY * (24.0F * this.uiScale), 0.0F, max);
         return true;
      } else {
         return false;
      }
   }

   private static int lerpArgb(int a, int b, float t) {
      int aa = a >>> 24 & 0xFF;
      int ar = a >>> 16 & 0xFF;
      int ag = a >>> 8 & 0xFF;
      int ab = a & 0xFF;
      int ba = b >>> 24 & 0xFF;
      int br = b >>> 16 & 0xFF;
      int bg = b >>> 8 & 0xFF;
      int bb = b & 0xFF;
      int oa = Math.round(aa + (ba - aa) * t);
      int or = Math.round(ar + (br - ar) * t);
      int og = Math.round(ag + (bg - ag) * t);
      int ob = Math.round(ab + (bb - ab) * t);
      return oa << 24 | or << 16 | og << 8 | ob;
   }

   public static final class Builder {
      private final List<AssetOptionsPopover.Row> rows = new ArrayList<>();

      public AssetOptionsPopover.Builder toggle(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
         this.rows.add(new AssetOptionsPopover.ToggleRow(label, getter, setter));
         return this;
      }

      public AssetOptionsPopover.Builder cycle(String label, Supplier<String> valueLabel, Runnable onCycle, IntSupplier swatchColor) {
         this.rows.add(new AssetOptionsPopover.CycleRow(label, valueLabel, onCycle, swatchColor));
         return this;
      }

      public AssetOptionsPopover.Builder slider(String label, DoubleSupplier getter, DoubleConsumer setter, double min, double max, double step) {
         this.rows.add(new AssetOptionsPopover.SliderRow(label, getter, setter, min, max, step));
         return this;
      }

      public AssetOptionsPopover.Builder keybind(String label, IntSupplier getter, IntConsumer setter) {
         this.rows.add(new AssetOptionsPopover.KeybindRow(label, getter, setter));
         return this;
      }

      public List<AssetOptionsPopover.Row> build() {
         return this.rows;
      }
   }

   public static final class CycleRow extends AssetOptionsPopover.Row {
      private final Supplier<String> valueLabel;
      private final Runnable onCycle;
      private final IntSupplier swatchColor;

      public CycleRow(String label, Supplier<String> valueLabel, Runnable onCycle, IntSupplier swatchColor) {
         super(label);
         this.valueLabel = valueLabel;
         this.onCycle = onCycle;
         this.swatchColor = swatchColor;
      }

      @Override
      void renderControl(WLGraphics2D g, float rightX, float ry, float rowH, float s, float dt, float alpha, int accent) {
         String val = this.valueLabel.get();
         float textSize = 7.6F * s;
         float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(val, textSize);
         boolean hasDot = this.swatchColor != null;
         float dot = hasDot ? 5.5F * s : 0.0F;
         float gap = hasDot ? 4.5F * s : 0.0F;
         float pillH = 14.5F * s;
         float pillW = textW + dot + gap + 12.0F * s;
         float px = rightX - pillW;
         float py = ry + (rowH - pillH) * 0.5F;
         int bg = ColorUtils.withAlpha(553648127, alpha);
         g.fillRoundedGradient(px, py, px + pillW, py + pillH, bg, bg, bg, bg, pillH * 0.5F);
         float cx = px + 6.0F * s;
         if (hasDot) {
            int dotCol = ColorUtils.withAlpha(this.swatchColor.getAsInt(), alpha);
            float dy = py + (pillH - dot) * 0.5F;
            g.fillRoundedGradient(cx, dy, cx + dot, dy + dot, dotCol, dotCol, dotCol, dotCol, dot * 0.5F);
            cx += dot + gap;
         }

         float base = py + pillH * 0.5F + textSize * 0.59043F * 0.5F;
         Fonts.SFPRO_DISPLAY_MEDIUM
            .extract(g, val, cx, Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(base, textSize), textSize, ColorUtils.withAlpha(Theme.get().label(), alpha));
      }

      @Override
      void onClick() {
         this.onCycle.run();
      }
   }

   public static final class KeybindRow extends AssetOptionsPopover.Row {
      private final IntSupplier getter;
      final IntConsumer setter;
      boolean listening = false;

      public KeybindRow(String label, IntSupplier getter, IntConsumer setter) {
         super(label);
         this.getter = getter;
         this.setter = setter;
      }

      @Override
      void renderControl(WLGraphics2D g, float rightX, float ry, float rowH, float s, float dt, float alpha, int accent) {
         String val = this.listening ? "Press a key..." : Type.KEYSYM.getOrCreate(this.getter.getAsInt()).getDisplayName().getString();
         float textSize = 7.6F * s;
         float textW = Fonts.SFPRO_DISPLAY_MEDIUM.width(val, textSize);
         float pillH = 14.5F * s;
         float pillW = textW + 14.0F * s;
         float px = rightX - pillW;
         float py = ry + (rowH - pillH) * 0.5F;
         int bg = this.listening ? ColorUtils.withAlpha(accent, 0.35F * alpha) : ColorUtils.withAlpha(553648127, alpha);
         g.fillRoundedGradient(px, py, px + pillW, py + pillH, bg, bg, bg, bg, pillH * 0.5F);
         float base = py + pillH * 0.5F + textSize * 0.59043F * 0.5F;
         int col = this.listening ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(Theme.get().label(), alpha);
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(g, val, px + 7.0F * s, Fonts.SFPRO_DISPLAY_MEDIUM.topForBaseline(base, textSize), textSize, col);
      }

      @Override
      void onClick() {
      }
   }

   public abstract static class Row {
      final String label;
      float hoverAnim = 0.0F;

      Row(String label) {
         this.label = label;
      }

      abstract void renderControl(WLGraphics2D var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8);

      abstract void onClick();
   }

   public static final class SliderRow extends AssetOptionsPopover.Row {
      private final DoubleSupplier getter;
      private final DoubleConsumer setter;
      private final double min;
      private final double max;
      private final double step;

      public SliderRow(String label, DoubleSupplier getter, DoubleConsumer setter, double min, double max, double step) {
         super(label);
         this.getter = getter;
         this.setter = setter;
         this.min = min;
         this.max = max;
         this.step = step;
      }

      @Override
      void renderControl(WLGraphics2D g, float rightX, float ry, float rowH, float s, float dt, float alpha, int accent) {
         double val = Mth.clamp(this.getter.getAsDouble(), this.min, this.max);
         float frac = (float)((val - this.min) / Math.max(1.0E-4, this.max - this.min));
         float trackW = 62.0F * s;
         float trackH = 3.0F * s;
         float tx = rightX - trackW;
         float ty = ry + (rowH - trackH) * 0.5F;
         int bg = ColorUtils.withAlpha(687865855, alpha);
         int fill = ColorUtils.withAlpha(accent, alpha);
         g.fillRoundedGradient(tx, ty, tx + trackW, ty + trackH, bg, bg, bg, bg, trackH * 0.5F);
         float fillW = Math.max(trackH, trackW * frac);
         g.fillRoundedGradient(tx, ty, tx + fillW, ty + trackH, fill, fill, fill, fill, trackH * 0.5F);
         float knob = 8.0F * s;
         float kx = tx + trackW * frac - knob * 0.5F;
         float ky = ry + (rowH - knob) * 0.5F;
         int knobCol = ColorUtils.withAlpha(-1, alpha);
         g.fillRoundedGradient(kx, ky, kx + knob, ky + knob, knobCol, knobCol, knobCol, knobCol, knob * 0.5F);
         String num = String.format(Locale.ROOT, "%.2f", val);
         float numSize = 7.2F * s;
         float numW = Fonts.SFPRO_DISPLAY.width(num, numSize);
         float base = ry + rowH * 0.5F + numSize * 0.59043F * 0.5F;
         Fonts.SFPRO_DISPLAY
            .extract(
               g,
               num,
               tx - 6.0F * s - numW,
               Fonts.SFPRO_DISPLAY.topForBaseline(base, numSize),
               numSize,
               ColorUtils.withAlpha(Theme.get().secondaryLabel(), alpha)
            );
      }

      void applyMouseX(double mouseX, float rightX, float s) {
         float trackW = 62.0F * s;
         float tx = rightX - trackW;
         double frac = Mth.clamp((mouseX - tx) / trackW, 0.0, 1.0);
         double raw = this.min + frac * (this.max - this.min);
         double snapped = Math.round(raw / this.step) * this.step;
         this.setter.accept(Mth.clamp(snapped, this.min, this.max));
      }

      @Override
      void onClick() {
      }
   }

   public static final class ToggleRow extends AssetOptionsPopover.Row {
      private final BooleanSupplier getter;
      private final Consumer<Boolean> setter;
      private float anim;

      public ToggleRow(String label, BooleanSupplier getter, Consumer<Boolean> setter) {
         super(label);
         this.getter = getter;
         this.setter = setter;
         this.anim = getter.getAsBoolean() ? 1.0F : 0.0F;
      }

      @Override
      void renderControl(WLGraphics2D g, float rightX, float ry, float rowH, float s, float dt, float alpha, int accent) {
         boolean on = this.getter.getAsBoolean();
         this.anim = MathUtils.approach(this.anim, on ? 1.0F : 0.0F, 18.0F, dt);
         float swW = 24.0F * s;
         float swH = 13.0F * s;
         float sx = rightX - swW;
         float sy = ry + (rowH - swH) * 0.5F;
         int offCol = ColorUtils.withAlpha(788529151, alpha);
         int onCol = ColorUtils.withAlpha(accent, alpha * 0.95F);
         int trackCol = AssetOptionsPopover.lerpArgb(offCol, onCol, this.anim);
         g.fillRoundedGradient(sx, sy, sx + swW, sy + swH, trackCol, trackCol, trackCol, trackCol, swH * 0.5F);
         float knob = swH - 3.0F * s;
         float kx = sx + 1.5F * s + (swW - knob - 3.0F * s) * this.anim;
         float ky = sy + 1.5F * s;
         int knobCol = ColorUtils.withAlpha(-1, alpha);
         g.fillRoundedGradient(kx, ky, kx + knob, ky + knob, knobCol, knobCol, knobCol, knobCol, knob * 0.5F);
      }

      @Override
      void onClick() {
         this.setter.accept(!this.getter.getAsBoolean());
      }
   }
}
