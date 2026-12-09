package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.UiRippleManager;
import dev.nocturne.client.outline.BlockOutlineStyle;
import dev.nocturne.client.outline.BlockOutlineStyleRenderer;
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
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public final class BlockOutlineGalleryWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final int COLUMNS = 3;
   private static final float TILE_HEIGHT = 80.0F;
   private static final float GAP = 7.0F;
   private static final float PAD = 6.0F;
   private static final int[][] BOX_EDGES = new int[][]{{0, 1}, {1, 5}, {5, 4}, {4, 0}, {2, 3}, {3, 7}, {7, 6}, {6, 2}, {0, 2}, {1, 3}, {5, 7}, {4, 6}};
   private static final float[][][] RUNE_GLYPHS = new float[][][]{
      {{-0.5F, -0.8F, -0.5F, 0.8F}, {-0.5F, 0.8F, 0.5F, 0.2F}, {-0.5F, 0.1F, 0.4F, -0.5F}},
      {{0.0F, -0.8F, 0.0F, 0.8F}, {-0.5F, 0.4F, 0.5F, -0.4F}, {-0.5F, -0.4F, 0.5F, 0.4F}},
      {{-0.5F, -0.8F, 0.5F, 0.8F}, {0.5F, -0.8F, -0.5F, 0.8F}},
      {{0.0F, -0.8F, 0.0F, 0.8F}, {-0.55F, 0.25F, 0.0F, 0.8F}, {0.55F, 0.25F, 0.0F, 0.8F}},
      {{-0.45F, -0.8F, -0.45F, 0.8F}, {-0.45F, 0.8F, 0.45F, 0.3F}, {0.45F, 0.3F, -0.45F, -0.1F}, {-0.45F, -0.1F, 0.5F, -0.8F}},
      {{-0.45F, 0.0F, 0.0F, 0.8F}, {0.0F, 0.8F, 0.45F, 0.0F}, {0.45F, 0.0F, 0.0F, -0.8F}, {0.0F, -0.8F, -0.45F, 0.0F}}
   };
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final BlockOutlineStyle[] styles = BlockOutlineStyle.values();
   private final float[] hoverAnims = new float[this.styles.length];

   public BlockOutlineGalleryWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.styles.length + 3 - 1) / 3);
      float totalH = 12.0F * this.uiScale + rows * 80.0F * this.uiScale + (rows - 1) * 7.0F * this.uiScale;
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
      return this.getY() + 6.0F * this.uiScale + row * (80.0F * this.uiScale + 7.0F * this.uiScale);
   }

   @Override
   protected void extractControl(WLGraphics2D graphics, int mouseX, int mouseY, float dt, float alpha, boolean available) {
      float s = this.uiScale;
      float tw = this.tileWidth();
      float th = 80.0F * s;
      float radius = 9.0F * s;
      int accent = this.config.getAccent().getArgb();
      boolean enabled = this.config.isBlockOutlineEnabled();
      BlockOutlineStyle activeStyle = this.config.getBlockOutlineStyle();
      int customColor = this.config.getBlockOutlineColor().getArgb();
      float glow = Mth.clamp(this.config.getBlockOutlineGlowIntensity(), 0.0F, 2.0F);
      double timeSec = System.nanoTime() * 1.0E-9;

      for (int i = 0; i < this.styles.length; i++) {
         BlockOutlineStyle style = this.styles[i];
         int col = i % 3;
         int row = i / 3;
         float tx = this.tileX(col);
         float ty = this.tileY(row);
         boolean selected = enabled && style == activeStyle;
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
         int styleArgb = style.isSignatureStyle() ? style.getDefaultArgb() : customColor;
         int borderCol = selected ? ColorUtils.withAlpha(accent, alpha) : ColorUtils.withAlpha(-1, (0.11F + 0.22F * this.hoverAnims[i]) * alpha);
         graphics.fillRoundedGradient(tx - 1.0F, ty - 1.0F, tx + tw + 1.0F, ty + th + 1.0F, borderCol, borderCol, borderCol, borderCol, radius + 1.0F);
         int bgTop = ColorUtils.withAlpha(-16118764, alpha);
         int bgBot = ColorUtils.withAlpha(-16382197, alpha);
         graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th, bgTop, bgTop, bgBot, bgBot, radius);
         int tintTop = ColorUtils.withAlpha(styleArgb, (0.08F + 0.06F * this.hoverAnims[i]) * alpha);
         int tintClear = ColorUtils.withAlpha(styleArgb, 0.0F);
         graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th * 0.72F, tintTop, tintTop, tintClear, tintClear, radius);
         float cx = tx + tw * 0.5F;
         float cy = ty + th * 0.45F;
         float cubeScale = Math.min(tw * 0.24F, th * 0.3F) * (1.0F + 0.05F * this.hoverAnims[i]);
         BlockOutlineGalleryWidget.Iso3D iso = new BlockOutlineGalleryWidget.Iso3D(cx, cy, cubeScale);
         this.renderExact3DStylePreview(graphics, iso, style, styleArgb, glow, timeSec, alpha, s);
         graphics.fillRoundedGradient(
            tx,
            ty + th * 0.58F,
            tx + tw,
            ty + th,
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(0, alpha),
            ColorUtils.withAlpha(-502987254, alpha),
            ColorUtils.withAlpha(-502987254, alpha),
            radius
         );
         float labelSize = 7.4F * s;
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, style.getDisplayName(), tx + 6.5F * s, ty + th - 12.0F * s, labelSize, ColorUtils.withAlpha(-1, alpha));
         if (selected) {
            String badge = "ACTIVE";
            float pSize = 5.4F * s;
            float bw = Fonts.SFPRO_DISPLAY_BOLD.width(badge, pSize) + 7.5F * s;
            float bh = 10.5F * s;
            float px = tx + tw - 5.0F * s - bw;
            float py = ty + 5.0F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.92F * alpha);
            graphics.fillRoundedGradient(px, py, px + bw, py + bh, pCol, pCol, pCol, pCol, bh * 0.5F);
            float pBase = py + bh * 0.5F + pSize * 0.59043F * 0.5F;
            Fonts.SFPRO_DISPLAY_BOLD
               .extract(graphics, badge, px + 3.75F * s, Fonts.SFPRO_DISPLAY_BOLD.topForBaseline(pBase, pSize), pSize, ColorUtils.withAlpha(-1, alpha));
         }
      }
   }

   private static float[][] boxCorners(float half) {
      return new float[][]{
         {-half, -half, -half},
         {half, -half, -half},
         {-half, half, -half},
         {half, half, -half},
         {-half, -half, half},
         {half, -half, half},
         {-half, half, half},
         {half, half, half}
      };
   }

   private static void drawBlockCore(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float alpha) {
      float h = 0.48F;
      float[][] c = boxCorners(h);
      int blockTint = ColorUtils.withAlpha(-14867920, 0.52F * alpha);
      float rx = iso.scale * 0.72F;
      float ry = iso.scale * 0.72F;
      g.fillRoundedGradient(
         iso.cx - rx,
         iso.cy - ry,
         iso.cx + rx,
         iso.cy + ry,
         blockTint,
         blockTint,
         ColorUtils.withAlpha(-15657954, 0.65F * alpha),
         ColorUtils.withAlpha(-15657954, 0.65F * alpha),
         rx * 0.42F
      );
      int edgeHint = ColorUtils.withAlpha(-13814456, 0.32F * alpha);

      for (int[] e : BOX_EDGES) {
         if (e[0] != 0 && e[1] != 0) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];
            drawLine3D(g, iso, a[0], a[1], a[2], b[0], b[1], b[2], 0.75F, edgeHint, 0.0F);
         }
      }
   }

   private void renderExact3DStylePreview(
      WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, BlockOutlineStyle style, int customArgb, float glow, double t, float alpha, float s
   ) {
      drawBlockCore(g, iso, alpha);
      float w = 1.15F * s;
      float gMul = Mth.clamp(glow, 0.0F, 2.0F);
      switch (style) {
         case CORNERS_PARTICLES -> {
            drawCorners3D(g, iso, 0.51F, 0.25F, w * 1.1F, ColorUtils.withAlpha(customArgb, alpha), 0.3F * gMul * alpha);
            float[][] c = boxCorners(0.54F);

            for (int k = 1; k < 8; k++) {
               double cyc = (t * 0.9 + k * 0.17) % 1.0;
               float py = c[k][1] + (float)cyc * 0.28F;
               float pa = (float)Math.sin(cyc * Math.PI) * alpha;
               drawDot3D(g, iso, c[k][0], py, c[k][2], 1.35F * s, customArgb, pa);
            }
         }
         case LUMINOUS_SPARK -> {
            drawWireframe3D(g, iso, 0.505F, w, ColorUtils.withAlpha(customArgb, 0.95F * alpha), 0.38F * gMul * alpha);
            float[][] c = boxCorners(0.52F);

            for (int k = 1; k < 8; k++) {
               float twk = 0.45F + 0.55F * (float)Math.sin(t * 5.2 + k * 1.45);
               drawStar3D(g, iso, c[k][0], c[k][1], c[k][2], 2.4F * s * twk, customArgb, alpha * twk);
            }
         }
         case FULL -> {
            drawWireframe3D(g, iso, 0.505F, w * 1.15F, ColorUtils.withAlpha(customArgb, 0.96F * alpha), 0.32F * gMul * alpha);
         }
         case CORNER_GLOW -> {
            drawWireframe3D(g, iso, 0.502F, w * 0.65F, ColorUtils.withAlpha(customArgb, 0.28F * alpha), 0.0F);
            drawCorners3D(g, iso, 0.515F, 0.28F, w * 1.35F, ColorUtils.withAlpha(customArgb, alpha), 0.48F * gMul * alpha);
         }
         case VOID -> {
            float[][] c = boxCorners(0.505F);
            int segs = 6;

            for (int e = 0; e < 12; e++) {
               if (BOX_EDGES[e][0] != 0 && BOX_EDGES[e][1] != 0) {
                  float[] a = c[BOX_EDGES[e][0]];
                  float[] b = c[BOX_EDGES[e][1]];

                  for (int seg = 0; seg < segs; seg++) {
                     float phase = (float)Math.sin(t * 2.8 + e * 1.93 + seg * 2.47);
                     if (!(phase < -0.15F)) {
                        float vis = Mth.clamp((phase + 0.15F) / 0.65F, 0.0F, 1.0F);
                        float t0 = (seg + 0.08F) / segs;
                        float t1 = (seg + 0.88F) / segs;
                        int col = ColorUtils.withAlpha(lerpRgb(-8704769, -3109633, vis * 0.65F), (0.35F + 0.65F * vis) * alpha);
                        drawLine3D(
                           g,
                           iso,
                           Mth.lerp(t0, a[0], b[0]),
                           Mth.lerp(t0, a[1], b[1]),
                           Mth.lerp(t0, a[2], b[2]),
                           Mth.lerp(t1, a[0], b[0]),
                           Mth.lerp(t1, a[1], b[1]),
                           Mth.lerp(t1, a[2], b[2]),
                           w,
                           col,
                           0.34F * vis * gMul * alpha
                        );
                     }
                  }
               }
            }

            for (int p = 0; p < 8; p++) {
               double cyc = (t * 0.72 + p * 0.29) % 1.0;
               float ang = p * 0.85F + (float)t * 0.25F;
               float dist = 0.56F + (float)cyc * 0.26F;
               float pa = (float)Math.sin(cyc * Math.PI) * alpha;
               drawDot3D(g, iso, (float)Math.cos(ang) * dist, -0.25F + (float)cyc * 0.65F, (float)Math.sin(ang) * dist, 1.5F * s, -4690945, pa);
            }
         }
         case LOCK_ON -> {
            float cycle = (float)(t * 0.65 % 1.0);
            float p = Mth.clamp(cycle / 0.38F, 0.0F, 1.0F);
            float ease = 1.0F - (float)Math.pow(1.0F - p, 3.0);
            float half = 0.505F + 0.22F * (1.0F - ease);
            float flash = p < 1.0F ? 1.0F - p : 0.0F;
            int coreCol = ColorUtils.withAlpha(lerpRgb(-56264, -25950, flash * 0.65F), 0.96F * alpha);
            drawCorners3D(g, iso, half, 0.23F, w * 1.18F, coreCol, (0.36F + 0.28F * flash) * gMul * alpha);
            float r = 0.26F + 0.1F * (1.0F - ease);
            float rot = (float)(t * 1.4);
            int retCol = ColorUtils.withAlpha(-54724, 0.95F * alpha);
            float fx = 0.52F;

            for (int i = 0; i < 16; i++) {
               if (i % 4 != 3) {
                  float a0 = rot + (float)(i * Math.PI * 2.0 / 16.0);
                  float a1 = rot + (float)((i + 1) * Math.PI * 2.0 / 16.0);
                  drawLine3D(
                     g,
                     iso,
                     fx,
                     (float)Math.cos(a0) * r,
                     (float)Math.sin(a0) * r,
                     fx,
                     (float)Math.cos(a1) * r,
                     (float)Math.sin(a1) * r,
                     w * 0.85F,
                     retCol,
                     0.0F
                  );
               }
            }

            for (int k = 0; k < 4; k++) {
               float a = (float)(k * Math.PI * 0.5);
               float ca = (float)Math.cos(a);
               float sa = (float)Math.sin(a);
               drawLine3D(g, iso, fx, ca * r * 0.65F, sa * r * 0.65F, fx, ca * r * 1.38F, sa * r * 1.38F, w * 0.85F, retCol, 0.0F);
            }
         }
         case SATURN -> {
            float rad = 0.86F;
            float tiltX = (float)Math.toRadians(22.0 + 11.0 * Math.sin(t * 0.65));
            float tiltZ = (float)Math.toRadians(14.0 * Math.cos(t * 0.48));
            float spin = (float)(t * 1.15);
            drawSaturnRing3D(g, iso, rad, tiltX, tiltZ, spin, false, w * 1.15F, ColorUtils.withAlpha(-10138, 0.72F * alpha), 0.25F * gMul * alpha);
            drawWireframe3D(g, iso, 0.503F, w * 0.82F, ColorUtils.withAlpha(-10645, 0.85F * alpha), 0.26F * gMul * alpha);
            drawSaturnRing3D(g, iso, rad, tiltX, tiltZ, spin, true, w * 1.25F, ColorUtils.withAlpha(-10138, 0.98F * alpha), 0.4F * gMul * alpha);
            float[] pt = new float[3];

            for (int p = 0; p < 5; p++) {
               BlockOutlineStyleRenderer.computeSaturnRingPoint(rad * 1.03F, tiltX, tiltZ, spin + p * 1.256F, pt);
               drawDot3D(g, iso, pt[0], pt[1], pt[2], 1.45F * s, -2880, alpha);
            }
         }
         case HOLOGRAPHIC_SCAN -> {
            float scanFrac = 0.5F + 0.5F * (float)Math.sin(t * 1.85);
            float scanY = -0.505F + 1.01F * scanFrac;
            drawWireframe3D(g, iso, 0.505F, w * 0.85F, ColorUtils.withAlpha(-15415172, 0.78F * alpha), 0.24F * gMul * alpha);

            for (int i = 1; i < 6; i++) {
               float ly = -0.505F + 1.01F * (i / 6.0F);
               float prox = Mth.clamp(1.0F - Math.abs(ly - scanY) / 0.35F, 0.0F, 1.0F);
               int lCol = ColorUtils.withAlpha(-14092896, (0.16F + 0.44F * prox) * alpha);
               drawHorizRect3D(g, iso, 0.505F, ly, w * 0.55F, lCol, 0.0F);
            }

            drawHorizRect3D(g, iso, 0.58F, scanY, w * 1.35F, ColorUtils.withAlpha(-11075656, 0.98F * alpha), 0.55F * gMul * alpha);
         }
         case ECHO -> {
            drawWireframe3D(g, iso, 0.503F, w, ColorUtils.withAlpha(-38732, 0.96F * alpha), 0.35F * gMul * alpha);

            for (int k = 0; k < 3; k++) {
               float phase = (float)((t * 0.72 + k / 3.0) % 1.0);
               float ease = 1.0F - (float)Math.pow(1.0F - phase, 2.2);
               float half = 0.512F + ease * 0.24F;
               float fade = (1.0F - phase) * (1.0F - phase);
               int ghostCol = ColorUtils.withAlpha(lerpRgb(-41048, -18212, 1.0F - phase), 0.8F * fade * alpha);
               drawWireframe3D(g, iso, half, Math.max(0.75F * s, w * (0.95F - 0.35F * phase)), ghostCol, 0.22F * fade * gMul * alpha);
            }
         }
         case BLOODLINE -> {
            float pulse = 0.75F + 0.25F * (float)Math.sin(t * 2.4);
            int coreCol = ColorUtils.withAlpha(lerpRgb(-5764586, -56784, pulse), 0.95F * alpha);
            drawWireframe3D(g, iso, 0.505F, w * 1.15F, coreCol, 0.42F * pulse * gMul * alpha);

            for (int face = 0; face < 2; face++) {
               for (int r = 0; r < 3; r++) {
                  float u = -0.32F + r * 0.32F + 0.04F * (float)Math.sin(face * 3.1 + r * 2.2);
                  float flow = (float)((t * 0.35 + face * 0.27 + r * 0.39) % 1.0);
                  float dripLen = 0.16F + 0.62F * (float)Math.sin(flow * Math.PI);
                  float px = face == 0 ? 0.515F : u;
                  float pz = face == 0 ? u : 0.515F;
                  drawLine3D(g, iso, px, 0.505F, pz, px, 0.505F - dripLen, pz, w * 1.3F, ColorUtils.withAlpha(-1699810, 0.94F * alpha), 0.25F * gMul * alpha);
                  if (flow > 0.55F) {
                     float dropF = (flow - 0.55F) / 0.45F;
                     drawDot3D(g, iso, px, 0.505F - dripLen - dropF * 0.35F, pz, 1.45F * s, -58838, (1.0F - dropF) * alpha);
                  }
               }
            }
         }
         case CONSTELLATION -> {
            float[][] c = boxCorners(0.506F);

            for (int e = 0; e < 12; e++) {
               if (BOX_EDGES[e][0] != 0 && BOX_EDGES[e][1] != 0) {
                  float sh = 0.65F + 0.35F * (float)Math.sin(t * 2.3 + e * 1.1);
                  int col = ColorUtils.withAlpha(lerpRgb(-8604417, -1379073, sh), 0.78F * sh * alpha);
                  float[] a = c[BOX_EDGES[e][0]];
                  float[] b = c[BOX_EDGES[e][1]];
                  drawLine3D(g, iso, a[0], a[1], a[2], b[0], b[1], b[2], w * 0.72F, col, 0.2F * gMul * alpha);
               }
            }

            int[][] diags = new int[][]{{1, 7}, {5, 6}, {2, 7}};

            for (int i = 0; i < diags.length; i++) {
               float twk = 0.45F + 0.55F * (float)Math.sin(t * 1.9 + i * 1.6);
               float[] a = c[diags[i][0]];
               float[] b = c[diags[i][1]];
               drawLine3D(g, iso, a[0], a[1], a[2], b[0], b[1], b[2], w * 0.48F, ColorUtils.withAlpha(-4662017, 0.38F * twk * alpha), 0.0F);
            }

            for (int k = 1; k < 8; k++) {
               float twk = 0.55F + 0.45F * (float)Math.sin(t * 4.0 + k * 1.7);
               drawStar3D(g, iso, c[k][0], c[k][1], c[k][2], 3.1F * s * twk, -1379073, alpha * twk);
            }
         }
         case BLACK_HOLE -> {
            drawWireframe3D(g, iso, 0.506F, w * 1.1F, ColorUtils.withAlpha(-14152888, 0.96F * alpha), 0.55F * gMul * alpha);
            float fx = 0.525F;
            float maxR = 0.46F;
            int arms = 5;
            int steps = 12;

            for (int arm = 0; arm < arms; arm++) {
               float armBase = (float)(arm * ((Math.PI * 2) / arms) + t * 2.1);

               for (int st = 0; st < steps; st++) {
                  float f0 = (float)st / steps;
                  float f1 = (float)(st + 1) / steps;
                  float r0 = maxR * (1.0F - f0 * 0.84F);
                  float r1 = maxR * (1.0F - f1 * 0.84F);
                  float a0 = armBase + f0 * 3.1F;
                  float a1 = armBase + f1 * 3.1F;
                  float fade = (float)Math.sin(f0 * Math.PI);
                  int col = ColorUtils.withAlpha(lerpRgb(-9494785, -1922817, f0), 0.92F * fade * alpha);
                  drawLine3D(
                     g,
                     iso,
                     fx,
                     (float)Math.cos(a0) * r0,
                     (float)Math.sin(a0) * r0,
                     fx,
                     (float)Math.cos(a1) * r1,
                     (float)Math.sin(a1) * r1,
                     w * 0.88F,
                     col,
                     0.22F * gMul * alpha
                  );
               }
            }

            float hpx = iso.px(fx, 0.0F, 0.0F);
            float hpy = iso.py(fx, 0.0F, 0.0F);
            float hr = iso.scale * 0.14F;
            int core = ColorUtils.withAlpha(-16514806, 0.95F * alpha);
            g.fillRoundedGradient(hpx - hr, hpy - hr, hpx + hr, hpy + hr, core, core, core, core, hr);

            for (int i = 0; i < 12; i++) {
               float a0 = (float)(i * Math.PI * 2.0 / 12.0);
               float a1 = (float)((i + 1) * Math.PI * 2.0 / 12.0);
               drawLine3D(
                  g,
                  iso,
                  fx,
                  (float)Math.cos(a0) * 0.12F,
                  (float)Math.sin(a0) * 0.12F,
                  fx,
                  (float)Math.cos(a1) * 0.12F,
                  (float)Math.sin(a1) * 0.12F,
                  w * 0.85F,
                  ColorUtils.withAlpha(-4427521, 0.9F * alpha),
                  0.0F
               );
            }
         }
         case RUNIC -> {
            float[][] c = boxCorners(0.51F);
            int runesPerEdge = 4;
            float glyphSize = 0.072F;

            for (int e = 0; e < 12; e++) {
               if (BOX_EDGES[e][0] != 0 && BOX_EDGES[e][1] != 0) {
                  float[] a = c[BOX_EDGES[e][0]];
                  float[] d = c[BOX_EDGES[e][1]];
                  float ex = d[0] - a[0];
                  float ey = d[1] - a[1];
                  float ez = d[2] - a[2];
                  float elen = Math.max(1.0E-4F, (float)Math.sqrt(ex * ex + ey * ey + ez * ez));
                  float tx = ex / elen;
                  float ty = ey / elen;
                  float tz = ez / elen;
                  float mx = (a[0] + d[0]) * 0.5F;
                  float my = (a[1] + d[1]) * 0.5F;
                  float mz = (a[2] + d[2]) * 0.5F;
                  float px = ty * mz - tz * my;
                  float py = tz * mx - tx * mz;
                  float pz = tx * my - ty * mx;
                  float plen = Math.max(1.0E-4F, (float)Math.sqrt(px * px + py * py + pz * pz));
                  px /= plen;
                  py /= plen;
                  pz /= plen;

                  for (int r = 0; r < runesPerEdge; r++) {
                     float u = (float)(((float)r / runesPerEdge + t * 0.18 + e * 0.07) % 1.0);
                     float edgeFade = Mth.clamp(Math.min(u, 1.0F - u) * 7.0F, 0.0F, 1.0F);
                     float breath = 0.5F + 0.5F * (float)Math.sin(t * 2.6 + e * 1.7 + r * 2.3);
                     float ra = edgeFade * breath * alpha;
                     if (!(ra <= 0.1F)) {
                        float gx = a[0] + ex * u;
                        float gy = a[1] + ey * u;
                        float gz = a[2] + ez * u;
                        float[][] glyph = RUNE_GLYPHS[(e * 3 + r) % RUNE_GLYPHS.length];
                        int col = ColorUtils.withAlpha(lerpRgb(-15410996, -6488074, breath), ra);

                        for (float[] seg : glyph) {
                           drawLine3D(
                              g,
                              iso,
                              gx + (tx * seg[0] + px * seg[1]) * glyphSize,
                              gy + (ty * seg[0] + py * seg[1]) * glyphSize,
                              gz + (tz * seg[0] + pz * seg[1]) * glyphSize,
                              gx + (tx * seg[2] + px * seg[3]) * glyphSize,
                              gy + (ty * seg[2] + py * seg[3]) * glyphSize,
                              gz + (tz * seg[2] + pz * seg[3]) * glyphSize,
                              w * 0.72F,
                              col,
                              0.18F * gMul * ra
                           );
                        }
                     }
                  }
               }
            }
         }
         case INFERNO -> {
            float[][] c = boxCorners(0.505F);

            for (int e = 0; e < 12; e++) {
               if (BOX_EDGES[e][0] != 0 && BOX_EDGES[e][1] != 0) {
                  float[] a = c[BOX_EDGES[e][0]];
                  float[] d = c[BOX_EDGES[e][1]];
                  float fl = 0.65F + 0.35F * (float)Math.sin(t * 11.0 + e * 2.1) * (float)Math.cos(t * 7.3 + e);
                  int baseRgb = e < 4 ? -55288 : (e < 8 ? -14296 : -38896);
                  int col = ColorUtils.withAlpha(lerpRgb(baseRgb, -5530, fl * 0.45F), (0.8F + 0.2F * fl) * alpha);
                  drawLine3D(g, iso, a[0], a[1], a[2], d[0], d[1], d[2], w * 1.1F, col, 0.38F * fl * gMul * alpha);
               }
            }

            for (int p = 0; p < 12; p++) {
               double cyc = (t * 1.2 + p * 0.17) % 1.0;
               int vIdx = 1 + p % 7;
               float jx = (float)Math.sin(t * 9.0 + p * 2.3) * 0.08F;
               float jz = (float)Math.cos(t * 8.0 + p * 1.9) * 0.08F;
               int fCol = cyc < 0.35 ? -5547 : (cyc < 0.7 ? -34280 : -1693680);
               drawDot3D(
                  g, iso, c[vIdx][0] + jx, c[vIdx][1] + (float)cyc * 0.55F, c[vIdx][2] + jz, (2.0F - (float)cyc * 1.1F) * s, fCol, (1.0F - (float)cyc) * alpha
               );
            }
         }
         case SAKURA -> {
            float breath = 0.82F + 0.18F * (float)Math.sin(t * 2.0);
            drawWireframe3D(g, iso, 0.503F, w * 0.82F, ColorUtils.withAlpha(-16166, 0.92F * breath * alpha), 0.28F * breath * gMul * alpha);

            for (int p = 0; p < 7; p++) {
               double cyc = (t * 0.38 + p * 0.143) % 1.0;
               float x = -0.68F + (float)cyc * 1.36F + (float)Math.sin(t * 2.2 + p) * 0.12F;
               float y = 0.65F - (float)cyc * 1.25F + (float)Math.cos(t * 1.8 + p * 1.5) * 0.08F;
               float z = -0.25F + p % 3 * 0.35F;
               float pa = (float)Math.sin(cyc * Math.PI) * alpha;
               drawDot3D(g, iso, x, y, z, 1.75F * s, p % 2 == 0 ? -19752 : -8981, pa);
            }
         }
         case HEARTBEAT -> {
            float cycle = (float)(t * 0.88 % 1.0);
            float lub = (float)Math.exp(-Math.pow((cycle - 0.14F) / 0.045F, 2.0));
            float dub = 0.75F * (float)Math.exp(-Math.pow((cycle - 0.3F) / 0.042F, 2.0));
            float beat = Mth.clamp(lub + dub, 0.0F, 1.0F);
            float half = 0.508F + beat * 0.045F;
            int coreCol = ColorUtils.withAlpha(lerpRgb(-6419420, -51626, beat), (0.8F + 0.2F * beat) * alpha);
            drawWireframe3D(g, iso, half, w * (0.9F + beat * 0.75F), coreCol, (0.28F + 0.45F * beat) * gMul * alpha);
            if (cycle > 0.14F && cycle < 0.82F) {
               float sp = (cycle - 0.14F) / 0.68F;
               float se = 1.0F - (float)Math.pow(1.0F - sp, 2.0);
               int waveCol = ColorUtils.withAlpha(-53684, (1.0F - sp) * (1.0F - sp) * 0.72F * alpha);
               drawWireframe3D(g, iso, 0.52F + se * 0.22F, w * 0.78F, waveCol, 0.0F);
            }

            float amp = 0.16F + 0.22F * beat;
            int ecgCol = ColorUtils.withAlpha(-47512, (0.88F + 0.12F * beat) * alpha);
            drawFaceEcg3D(g, iso, 0.525F, 0.0F, -0.48F, 0.525F, 0.0F, 0.48F, amp, ecgCol, w * 0.92F);
            drawFaceEcg3D(g, iso, -0.48F, 0.0F, 0.525F, 0.48F, 0.0F, 0.525F, amp, ecgCol, w * 0.92F);
         }
         case DIVINE -> {
            float sh = 0.8F + 0.2F * (float)Math.sin(t * 2.2);
            drawWireframe3D(g, iso, 0.503F, w * 0.82F, ColorUtils.withAlpha(-6776, 0.92F * sh * alpha), 0.3F * sh * gMul * alpha);
            int arcCol = ColorUtils.withAlpha(-9626, 0.72F * sh * alpha);
            float[][][] pairs = new float[][][]{{{0.51F, 0.5F, -0.5F}, {0.51F, 0.5F, 0.5F}}, {{-0.5F, 0.5F, 0.51F}, {0.5F, 0.5F, 0.51F}}};

            for (float[][] fp : pairs) {
               float[] a = fp[0];
               float[] d = fp[1];

               for (int st = 0; st < 8; st++) {
                  float u0 = st / 8.0F;
                  float u1 = (st + 1) / 8.0F;
                  float sag0 = (float)Math.sin(u0 * Math.PI) * 0.52F;
                  float sag1 = (float)Math.sin(u1 * Math.PI) * 0.52F;
                  drawLine3D(
                     g,
                     iso,
                     Mth.lerp(u0, a[0], d[0]),
                     a[1] - sag0,
                     Mth.lerp(u0, a[2], d[2]),
                     Mth.lerp(u1, a[0], d[0]),
                     a[1] - sag1,
                     Mth.lerp(u1, a[2], d[2]),
                     w * 0.72F,
                     arcCol,
                     0.16F * gMul * alpha
                  );
               }
            }

            float haloY = 0.74F + (float)Math.sin(t * 1.8) * 0.03F;
            float haloR = 0.38F;
            float spin = (float)(t * 0.75);

            for (int i = 0; i < 20; i++) {
               float a0 = spin + (float)(i * Math.PI * 2.0 / 20.0);
               float a1 = spin + (float)((i + 1) * Math.PI * 2.0 / 20.0);
               drawLine3D(
                  g,
                  iso,
                  (float)Math.cos(a0) * haloR,
                  haloY,
                  (float)Math.sin(a0) * haloR,
                  (float)Math.cos(a1) * haloR,
                  haloY,
                  (float)Math.sin(a1) * haloR,
                  w * 1.15F,
                  ColorUtils.withAlpha(-4452, 0.98F * alpha),
                  0.35F * gMul * alpha
               );
            }

            float[][] c = boxCorners(0.51F);

            for (int k : new int[]{2, 3, 5, 6, 7}) {
               float twk = 0.65F + 0.35F * (float)Math.sin(t * 3.8 + k);
               drawStar3D(g, iso, c[k][0], c[k][1], c[k][2], 2.7F * s * twk, -2878, alpha * twk);
            }
         }
      }
   }

   private static void drawWireframe3D(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float half, float w, int argb, float glowA) {
      float[][] c = boxCorners(half);

      for (int[] e : BOX_EDGES) {
         if (e[0] != 0 && e[1] != 0) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];
            drawLine3D(g, iso, a[0], a[1], a[2], b[0], b[1], b[2], w, argb, glowA);
         }
      }
   }

   private static void drawCorners3D(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float half, float frac, float w, int argb, float glowA) {
      float[][] c = boxCorners(half);

      for (int[] e : BOX_EDGES) {
         if (e[0] != 0 && e[1] != 0) {
            float[] a = c[e[0]];
            float[] b = c[e[1]];
            drawLine3D(g, iso, a[0], a[1], a[2], Mth.lerp(frac, a[0], b[0]), Mth.lerp(frac, a[1], b[1]), Mth.lerp(frac, a[2], b[2]), w, argb, glowA);
            drawLine3D(
               g,
               iso,
               Mth.lerp(1.0F - frac, a[0], b[0]),
               Mth.lerp(1.0F - frac, a[1], b[1]),
               Mth.lerp(1.0F - frac, a[2], b[2]),
               b[0],
               b[1],
               b[2],
               w,
               argb,
               glowA
            );
         }
      }
   }

   private static void drawHorizRect3D(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float half, float y, float w, int argb, float glowA) {
      drawLine3D(g, iso, -half, y, -half, half, y, -half, w, argb, glowA);
      drawLine3D(g, iso, half, y, -half, half, y, half, w, argb, glowA);
      drawLine3D(g, iso, half, y, half, -half, y, half, w, argb, glowA);
      drawLine3D(g, iso, -half, y, half, -half, y, -half, w, argb, glowA);
   }

   private static void drawSaturnRing3D(
      WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float rad, float tiltX, float tiltZ, float spin, boolean frontHalf, float w, int argb, float glowA
   ) {
      int segs = 32;
      float[] p0 = new float[3];
      float[] p1 = new float[3];

      for (int i = 0; i < segs; i++) {
         float a0 = spin + (float)(i * Math.PI * 2.0 / segs);
         float a1 = spin + (float)((i + 1) * Math.PI * 2.0 / segs);
         BlockOutlineStyleRenderer.computeSaturnRingPoint(rad, tiltX, tiltZ, a0, p0);
         BlockOutlineStyleRenderer.computeSaturnRingPoint(rad, tiltX, tiltZ, a1, p1);
         float midDepth = iso.depth((p0[0] + p1[0]) * 0.5F, (p0[1] + p1[1]) * 0.5F, (p0[2] + p1[2]) * 0.5F);
         if (midDepth >= 0.0F == frontHalf) {
            drawLine3D(g, iso, p0[0], p0[1], p0[2], p1[0], p1[1], p1[2], w, argb, glowA);
         }
      }
   }

   private static void drawFaceEcg3D(
      WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float ax, float ay, float az, float bx, float by, float bz, float amp, int col, float w
   ) {
      float[] us = new float[]{0.06F, 0.34F, 0.42F, 0.5F, 0.58F, 0.66F, 0.94F};
      float[] ys = new float[]{0.0F, 0.0F, amp * 0.3F, amp, -amp * 0.62F, amp * 0.22F, 0.0F};

      for (int i = 0; i < us.length - 1; i++) {
         float u0 = us[i];
         float u1 = us[i + 1];
         drawLine3D(g, iso, Mth.lerp(u0, ax, bx), ay + ys[i], Mth.lerp(u0, az, bz), Mth.lerp(u1, ax, bx), by + ys[i + 1], Mth.lerp(u1, az, bz), w, col, 0.0F);
      }
   }

   private static void drawLine3D(
      WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float x0, float y0, float z0, float x1, float y1, float z1, float width, int argb, float glowA
   ) {
      drawSeg2D(g, iso.px(x0, y0, z0), iso.py(x0, y0, z0), iso.px(x1, y1, z1), iso.py(x1, y1, z1), width, argb, glowA);
   }

   private static void drawSeg2D(WLGraphics2D g, float x1, float y1, float x2, float y2, float width, int argb, float glowA) {
      float dx = x2 - x1;
      float dy = y2 - y1;
      float len = (float)Math.hypot(dx, dy);
      if (!(len < 0.2F) && (argb >>> 24 & 0xFF) >= 4) {
         float angle = (float)Math.atan2(dy, dx);
         Matrix3x2fStack pose = g.pose();
         pose.pushMatrix();
         pose.translate((x1 + x2) * 0.5F, (y1 + y2) * 0.5F);
         pose.rotate(angle);
         float halfLen = len * 0.5F;
         if (glowA > 0.02F) {
            int gc = ColorUtils.withAlpha(argb, Math.min(1.0F, glowA));
            float gw = width * 2.25F;
            g.fillRoundedGradient(-halfLen - gw * 0.25F, -gw * 0.5F, halfLen + gw * 0.25F, gw * 0.5F, gc, gc, gc, gc, gw * 0.5F);
         }

         g.fillRoundedGradient(-halfLen, -width * 0.5F, halfLen, width * 0.5F, argb, argb, argb, argb, width * 0.5F);
         pose.popMatrix();
      }
   }

   private static void drawDot3D(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float x, float y, float z, float rad, int argb, float alpha) {
      if (!(alpha <= 0.02F) && !(rad <= 0.2F)) {
         float sx = iso.px(x, y, z);
         float sy = iso.py(x, y, z);
         int col = ColorUtils.withAlpha(argb, alpha);
         g.fillRoundedGradient(sx - rad, sy - rad, sx + rad, sy + rad, col, col, col, col, rad);
      }
   }

   private static void drawStar3D(WLGraphics2D g, BlockOutlineGalleryWidget.Iso3D iso, float x, float y, float z, float rad, int argb, float alpha) {
      if (!(alpha <= 0.02F) && !(rad <= 0.3F)) {
         float sx = iso.px(x, y, z);
         float sy = iso.py(x, y, z);
         int col = ColorUtils.withAlpha(argb, alpha);
         drawSeg2D(g, sx - rad, sy, sx + rad, sy, rad * 0.32F, col, alpha * 0.35F);
         drawSeg2D(g, sx, sy - rad, sx, sy + rad, rad * 0.32F, col, alpha * 0.35F);
         int core = ColorUtils.withAlpha(-1, alpha);
         float cr = rad * 0.4F;
         g.fillRoundedGradient(sx - cr, sy - cr, sx + cr, sy + cr, core, core, core, core, cr);
      }
   }

   private static int lerpRgb(int a, int b, float t) {
      float k = Mth.clamp(t, 0.0F, 1.0F);
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      int r = Math.round(ar + (br - ar) * k);
      int gr = Math.round(ag + (bg - ag) * k);
      int bl = Math.round(ab + (bb - ab) * k);
      return 0xFF000000 | r << 16 | gr << 8 | bl;
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && this.isInteractive() && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float tw = this.tileWidth();
         float th = 80.0F * this.uiScale;

         for (int i = 0; i < this.styles.length; i++) {
            int col = i % 3;
            int row = i / 3;
            float tx = this.tileX(col);
            float ty = this.tileY(row);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               BlockOutlineStyle chosen = this.styles[i];
               this.config.setBlockOutlineStyle(chosen);
               this.config.setBlockOutlineEnabled(true);
               int rippleColor = chosen.isSignatureStyle() ? chosen.getDefaultArgb() : this.config.getBlockOutlineColor().getArgb();
               UiRippleManager.spawn((float)event.x(), (float)event.y(), rippleColor);
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private static final class Iso3D {
      final float cx;
      final float cy;
      final float scale;
      static final float COS_A = 0.8660254F;
      static final float SIN_A = 0.48F;

      Iso3D(float cx, float cy, float scale) {
         this.cx = cx;
         this.cy = cy;
         this.scale = scale;
      }

      float px(float x, float y, float z) {
         return this.cx + (x - z) * 0.8660254F * this.scale;
      }

      float py(float x, float y, float z) {
         return this.cy + (x + z) * 0.48F * this.scale - y * this.scale;
      }

      float depth(float x, float y, float z) {
         return x + z + y * 0.45F;
      }
   }
}
