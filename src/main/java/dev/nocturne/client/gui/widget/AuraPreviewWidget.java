package dev.nocturne.client.gui.widget;

import dev.nocturne.client.aura.AuraColor;
import dev.nocturne.client.aura.AuraStyle;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.gui.UiRippleManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public final class AuraPreviewWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final Identifier TEX_ORB = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_orb.png");
   private static final Identifier TEX_GALAXY = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_galaxy_disc.png");
   private static final Identifier TEX_STAR = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_star.png");
   private static final Identifier TEX_NEBULA = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_nebula.png");
   private static final Identifier TEX_HOLO_WING = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_holo_wing.png");
   private static final Identifier TEX_PETAL = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_petal.png");
   private static final Identifier TEX_SPARK = Identifier.fromNamespaceAndPath("nocturne", "textures/aura/aura_spark.png");
   private static final float STAGE_H = 104.0F;
   private static final float SWATCH_BAR_H = 22.0F;
   private static final int COLUMNS = 2;
   private static final float TILE_H = 42.0F;
   private static final float GAP = 6.0F;
   private static final float PAD = 6.0F;
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final AuraStyle[] styles = AuraStyle.values();
   private final AuraColor[] colors = AuraColor.values();
   private final float[] hoverAnims = new float[this.styles.length];

   public AuraPreviewWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      int rows = Math.max(1, (this.styles.length + 2 - 1) / 2);
      float totalH = 12.0F * this.uiScale
         + 104.0F * this.uiScale
         + 6.0F * this.uiScale
         + 22.0F * this.uiScale
         + 6.0F * this.uiScale
         + rows * 42.0F * this.uiScale
         + (rows - 1) * 6.0F * this.uiScale;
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
      float pad = 6.0F * s;
      float gap = 6.0F * s;
      float radius = 9.0F * s;
      double timeSec = System.nanoTime() * 1.0E-9;
      int accent = this.config.getAccent().getArgb();
      AuraStyle activeStyle = this.config.getAuraStyle();
      AuraColor activeColor = this.config.getAuraColor();
      int liveRgb = activeColor.resolveRgb(this.config, timeSec, 0.0F);
      int liveArgb = 0xFF000000 | liveRgb;
      float stageX = this.getX() + pad;
      float stageY = this.getY() + pad;
      float stageW = this.getWidth() - pad * 2.0F;
      float stageH = 104.0F * s;
      int stageBorder = ColorUtils.withAlpha(liveArgb, 0.42F * alpha);
      graphics.fillRoundedGradient(
         stageX - 1.0F, stageY - 1.0F, stageX + stageW + 1.0F, stageY + stageH + 1.0F, stageBorder, stageBorder, stageBorder, stageBorder, radius + 1.0F
      );
      graphics.fillRoundedGradient(
         stageX,
         stageY,
         stageX + stageW,
         stageY + stageH,
         ColorUtils.withAlpha(-16316144, alpha),
         ColorUtils.withAlpha(-15986660, alpha),
         ColorUtils.withAlpha(liveArgb, 0.16F * alpha),
         ColorUtils.withAlpha(-16382196, alpha),
         radius
      );
      float stageCx = stageX + stageW * 0.5F;
      float stageCy = stageY + stageH * 0.54F;
      float projScale = stageH * 0.34F;
      List<AuraPreviewWidget.PreviewSprite> allSprites = new ArrayList<>();
      this.collectPreviewSprites(allSprites, activeStyle, stageCx, stageCy, projScale, timeSec, 1.0F);
      allSprites.sort(Comparator.comparingDouble(p -> p.depth));

      for (AuraPreviewWidget.PreviewSprite p : allSprites) {
         if (p.sx + Math.abs(p.halfW) >= stageX
            && p.sx - Math.abs(p.halfW) <= stageX + stageW
            && p.sy + Math.abs(p.halfH) >= stageY
            && p.sy - Math.abs(p.halfH) <= stageY + stageH) {
            drawSprite2D(graphics, p, alpha);
         }
      }

      Fonts.SFPRO_DISPLAY_BOLD
         .extract(graphics, activeStyle.getDisplayName(), stageX + 8.0F * s, stageY + 6.5F * s, 7.4F * s, ColorUtils.withAlpha(-1, 0.92F * alpha));
      String targetLabel = this.config.getAuraTargetMode().getDisplayName();
      float twLabel = Fonts.SFPRO_DISPLAY_MEDIUM.width(targetLabel, 6.2F * s);
      Fonts.SFPRO_DISPLAY_MEDIUM
         .extract(graphics, targetLabel, stageX + stageW - 8.0F * s - twLabel, stageY + 7.2F * s, 6.2F * s, ColorUtils.withAlpha(liveArgb, 0.92F * alpha));
      float swBarY = stageY + stageH + gap;
      float swBarH = 22.0F * s;
      graphics.fillRoundedGradient(
         stageX,
         swBarY,
         stageX + stageW,
         swBarY + swBarH,
         ColorUtils.withAlpha(-15921126, 0.9F * alpha),
         ColorUtils.withAlpha(-15921126, 0.9F * alpha),
         ColorUtils.withAlpha(-16184558, 0.94F * alpha),
         ColorUtils.withAlpha(-16184558, 0.94F * alpha),
         7.0F * s
      );
      float dotSize = 12.0F * s;
      float dotGap = Math.min(7.0F * s, (stageW - 14.0F * s - this.colors.length * dotSize) / Math.max(1, this.colors.length - 1));
      float totalDotsW = this.colors.length * dotSize + (this.colors.length - 1) * dotGap;
      float dotsStartX = stageX + (stageW - totalDotsW) * 0.5F;
      float dotsY = swBarY + (swBarH - dotSize) * 0.5F;

      for (int i = 0; i < this.colors.length; i++) {
         AuraColor c = this.colors[i];
         float dx = dotsStartX + i * (dotSize + dotGap);
         boolean sel = c == activeColor;
         boolean hov = available
            && !OptionRowWidget.coveredByOverlay(mouseX, mouseY)
            && mouseX >= dx - 2.0F
            && mouseX <= dx + dotSize + 2.0F
            && mouseY >= dotsY - 2.0F
            && mouseY <= dotsY + dotSize + 2.0F;
         if (hov) {
            WLRenderSystem.cursors().requestIf(true, Cursor.POINTER);
         }

         int swatchRgb = c.getPreviewArgb();
         if (sel || hov) {
            int ring = ColorUtils.withAlpha(-1, (sel ? 0.95F : 0.45F) * alpha);
            graphics.fillRoundedGradient(dx - 1.5F, dotsY - 1.5F, dx + dotSize + 1.5F, dotsY + dotSize + 1.5F, ring, ring, ring, ring, (dotSize + 3.0F) * 0.5F);
         }

         int fillCol = ColorUtils.withAlpha(swatchRgb, alpha);
         graphics.fillRoundedGradient(dx, dotsY, dx + dotSize, dotsY + dotSize, fillCol, fillCol, fillCol, fillCol, dotSize * 0.5F);
      }

      float gridTopY = swBarY + swBarH + gap;
      float tw = this.tileW();
      float th = 42.0F * s;

      for (int i = 0; i < this.styles.length; i++) {
         AuraStyle style = this.styles[i];
         int col = i % 2;
         int row = i / 2;
         float tx = stageX + col * (tw + gap);
         float ty = gridTopY + row * (th + gap);
         boolean selected = this.config.isAuraEnabled() && style == activeStyle;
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
         int border = selected ? ColorUtils.withAlpha(liveArgb, alpha) : ColorUtils.withAlpha(-1, (0.12F + 0.24F * this.hoverAnims[i]) * alpha);
         int bgTop = selected ? ColorUtils.withAlpha(liveArgb, 0.22F * alpha) : ColorUtils.withAlpha(-15723747, (0.86F + 0.12F * this.hoverAnims[i]) * alpha);
         int bgBot = ColorUtils.withAlpha(-16250352, 0.95F * alpha);
         graphics.fillRoundedGradient(tx - 0.9F, ty - 0.9F, tx + tw + 0.9F, ty + th + 0.9F, border, border, border, border, radius + 0.9F);
         graphics.fillRoundedGradient(tx, ty, tx + tw, ty + th, bgTop, bgTop, bgBot, bgBot, radius);
         float miniCx = tx + tw - 22.0F * s;
         float miniCy = ty + th * 0.52F;
         List<AuraPreviewWidget.PreviewSprite> mini = new ArrayList<>();
         this.collectPreviewSprites(mini, style, miniCx, miniCy, 11.0F * s, timeSec + i * 0.7, 0.42F);
         mini.sort(Comparator.comparingDouble(p -> p.depth));

         for (AuraPreviewWidget.PreviewSprite p : mini) {
            AuraPreviewWidget.PreviewSprite scaled = new AuraPreviewWidget.PreviewSprite(
               p.tex,
               p.texSize,
               p.sx,
               p.sy,
               Math.max(1.8F, p.halfW * 0.45F),
               Math.max(1.8F, p.halfH * 0.45F),
               p.rotRad,
               p.squashY,
               p.flipX,
               p.depth,
               p.rgb,
               p.alpha * 0.88F,
               p.whiteCore
            );
            drawSprite2D(graphics, scaled, alpha);
         }

         float titleY = selected ? ty + 9.0F * s : ty + (th - 8.0F * s) * 0.5F;
         Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, style.getDisplayName(), tx + 8.5F * s, titleY, 8.0F * s, ColorUtils.withAlpha(-1, alpha));
         if (selected) {
            String txt = "ACTIVE";
            float ps = 4.9F * s;
            float ptw = Fonts.SFPRO_DISPLAY_BOLD.width(txt, ps);
            float pw = ptw + 7.0F * s;
            float ph = 9.0F * s;
            float px = tx + 8.5F * s;
            float py = ty + th - ph - 6.0F * s;
            int pCol = ColorUtils.withAlpha(accent, 0.94F * alpha);
            graphics.fillRoundedGradient(px, py, px + pw, py + ph, pCol, pCol, pCol, pCol, ph * 0.5F);
            Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, txt, px + (pw - ptw) * 0.5F, py + (ph - ps) * 0.5F - 0.4F * s, ps, ColorUtils.withAlpha(-1, alpha));
         }
      }
   }

   private void collectPreviewSprites(
      List<AuraPreviewWidget.PreviewSprite> out, AuraStyle style, float cx, float cy, float scale, double timeSec, float densityScale
   ) {
      AuraColor color = this.config.getAuraColor();
      double speed = this.config.getAuraOrbitSpeed();
      float sizeMul = Mth.clamp(this.config.getAuraOrbSize(), 0.65F, 1.25F);
      float radMul = Mth.clamp(this.config.getAuraOrbitRadius() / 0.95F, 0.75F, 1.12F);
      int baseRgb = color.resolveRgb(this.config, timeSec, 0.0F);
      switch (style) {
         case GLOWING_ORBS -> {
            int count = Math.max(3, Math.round(this.config.getAuraOrbCount() * (densityScale < 0.7F ? 0.65F : 1.0F)));
            int trailSteps = densityScale < 0.7F ? 4 : 7;

            for (int i = 0; i < count; i++) {
               float frac = (float)i / count;
               double tilt = 0.42 + i % 4 * 0.24;
               double az = frac * Math.PI * 2.0 + timeSec * (0.28 * speed) * (i % 2 == 0 ? 1.0 : -1.0);
               double spd = speed * (1.35 + i % 3 * 0.22) * (i % 2 == 0 ? 1.0 : -1.0);
               double theta = timeSec * spd + frac * Math.PI * 2.0;
               double r = 0.88 * radMul;
               int rgb = color.resolveRgb(this.config, timeSec, frac);
               this.addProjectedOrbitPt(out, TEX_ORB, 64, cx, cy, scale, r, 0.92, tilt, az, theta, 8.2F * sizeMul, rgb, 0.95F, true);

               for (int t = 1; t <= trailSteps; t++) {
                  double lag = t * 0.095 * Math.signum(spd);
                  float f = 1.0F - (float)t / (trailSteps + 1);
                  this.addProjectedOrbitPt(out, TEX_ORB, 64, cx, cy, scale, r, 0.92, tilt, az, theta - lag, 6.0F * sizeMul * f, rgb, 0.68F * f * f, false);
               }
            }
         }
         case GALAXY_VORTEX -> {
            float discR = scale * 1.25F * radMul;
            out.add(
               new AuraPreviewWidget.PreviewSprite(
                  TEX_GALAXY, 256, cx, cy + scale * 0.58F, discR, discR, (float)(timeSec * speed * 0.8), 0.34F, false, -0.6F, baseRgb, 0.9F, false
               )
            );
            int stars = densityScale < 0.7F ? 7 : 14;

            for (int i = 0; i < stars; i++) {
               float frac = (float)i / stars;
               double cyc = (timeSec * speed * 0.3 + frac * 1.37) % 1.0;
               double th = -timeSec * speed * 1.2 + frac * Math.PI * 6.0 + cyc * 3.8;
               double r = (1.0 - 0.3 * Math.sin(cyc * Math.PI)) * radMul;
               float x3 = (float)(Math.cos(th) * r);
               float z3 = (float)(Math.sin(th) * r);
               float y3 = (float)(-0.72 + cyc * 1.56);
               float env = (float)Math.sin(cyc * Math.PI);
               int rgb = color.resolveRgb(this.config, timeSec, frac);
               if (i % 3 == 0) {
                  out.add(
                     new AuraPreviewWidget.PreviewSprite(
                        TEX_NEBULA,
                        64,
                        cx + x3 * scale,
                        cy - y3 * scale * 0.8F,
                        11.0F * sizeMul * env,
                        11.0F * sizeMul * env,
                        (float)(timeSec + i),
                        1.0F,
                        false,
                        z3,
                        rgb,
                        0.44F * env,
                        false
                     )
                  );
               }

               out.add(
                  new AuraPreviewWidget.PreviewSprite(
                     TEX_STAR,
                     64,
                     cx + x3 * scale,
                     cy - y3 * scale * 0.8F + z3 * scale * 0.16F,
                     6.5F * sizeMul * env,
                     6.5F * sizeMul * env,
                     (float)(timeSec * 0.8 + i),
                     1.0F,
                     false,
                     z3,
                     rgb,
                     0.95F * env,
                     true
                  )
               );
            }
         }
         case HOLO_WINGS -> {
            float flap = (float)Math.sin(timeSec * speed * 2.4) * 0.14F;
            float wHalf = scale * 0.72F * sizeMul * radMul;
            float hHalf = scale * 0.72F * sizeMul * radMul;
            out.add(
               new AuraPreviewWidget.PreviewSprite(
                  TEX_HOLO_WING, 256, cx + wHalf * 0.88F, cy - scale * 0.06F, wHalf, hHalf, -0.08F + flap, 1.0F, false, -0.5F, baseRgb, 0.94F, false
               )
            );
            out.add(
               new AuraPreviewWidget.PreviewSprite(
                  TEX_HOLO_WING, 256, cx - wHalf * 0.88F, cy - scale * 0.06F, wHalf, hHalf, 0.08F - flap, 1.0F, true, -0.5F, baseRgb, 0.94F, false
               )
            );
            int sparks = densityScale < 0.7F ? 4 : 8;

            for (int i = 0; i < sparks; i++) {
               float frac = (float)i / sparks;
               double cyc = (timeSec * speed * 0.45 + frac) % 1.0;
               int side = i % 2 == 0 ? 1 : -1;
               float sx = cx + side * (0.45F + i % 4 * 0.22F) * scale;
               float sy = cy - scale * 0.36F + (float)cyc * scale * 0.95F;
               float env = (float)Math.sin(cyc * Math.PI);
               int rgb = color.resolveRgb(this.config, timeSec, frac);
               out.add(
                  new AuraPreviewWidget.PreviewSprite(
                     TEX_STAR, 64, sx, sy, 5.0F * sizeMul * env, 5.0F * sizeMul * env, (float)(timeSec + i), 1.0F, false, 0.35F, rgb, 0.9F * env, true
                  )
               );
            }
         }
         case LUMINOUS_HALO -> {
            double headTh = timeSec * speed * 3.1;
            int segs = densityScale < 0.7F ? 14 : 28;
            float rx = scale * 0.86F * radMul;
            float ry = rx * 0.3F;

            for (int s = 0; s < segs; s++) {
               float u = (float)s / segs;
               double th = headTh - u * Math.PI * 1.88;
               float fade = 1.0F - u;
               float px = cx + (float)Math.cos(th) * rx;
               float py = cy + (float)Math.sin(th) * ry;
               int rgb = color.resolveRgb(this.config, timeSec, u * 0.6F);
               float sz = (5.2F + 4.2F * fade) * sizeMul;
               out.add(new AuraPreviewWidget.PreviewSprite(TEX_ORB, 64, px, py, sz, sz, 0.0F, 1.0F, false, (float)Math.sin(th), rgb, 0.92F * fade, s < 4));
            }

            float tipX = cx + (float)Math.cos(headTh) * rx;
            float tipY = cy + (float)Math.sin(headTh) * ry;
            out.add(
               new AuraPreviewWidget.PreviewSprite(
                  TEX_STAR, 64, tipX, tipY, 9.8F * sizeMul, 9.8F * sizeMul, (float)(timeSec * 4.0), 1.0F, false, 1.0F, baseRgb, 1.0F, true
               )
            );
         }
         case CELESTIAL_RIBBON -> {
            int segs = densityScale < 0.7F ? 10 : 20;

            for (int st = 0; st < 2; st++) {
               double headT = timeSec * speed * 1.9 + st * Math.PI;

               for (int s = 0; s < segs; s++) {
                  float u = (float)s / segs;
                  double t = headT - u * 3.4;
                  double r = (0.74 + 0.2 * Math.sin(t * 1.4)) * radMul;
                  float x3 = (float)(Math.cos(t) * r);
                  float z3 = (float)(Math.sin(t) * r);
                  float y3 = (float)(0.74 * Math.sin(t * 0.72 + st * 1.2));
                  float env = (float)Math.sin(u * Math.PI);
                  int rgb = color.resolveRgb(this.config, timeSec, u * 0.5F + st * 0.5F);
                  out.add(
                     new AuraPreviewWidget.PreviewSprite(
                        TEX_ORB,
                        64,
                        cx + x3 * scale,
                        cy - y3 * scale * 0.8F,
                        5.8F * sizeMul * env,
                        5.8F * sizeMul * env,
                        0.0F,
                        1.0F,
                        false,
                        z3,
                        rgb,
                        0.88F * env,
                        s < 3
                     )
                  );
               }
            }
         }
         case SAKURA_SLASH -> {
            int petals = densityScale < 0.7F ? 7 : 14;

            for (int i = 0; i < petals; i++) {
               float frac = (float)i / petals;
               double cyc = (timeSec * speed * 0.28 + frac * 1.43) % 1.0;
               double th = timeSec * speed * 1.05 + frac * Math.PI * 4.0 + cyc * 3.0;
               double r = (0.74 + 0.34 * Math.sin(cyc * Math.PI + i)) * radMul;
               float x3 = (float)(Math.cos(th) * r);
               float z3 = (float)(Math.sin(th) * r);
               float y3 = (float)(0.8 - cyc * 1.55);
               float env = (float)Math.sin(cyc * Math.PI);
               int rgb = color.resolveRgb(this.config, timeSec, frac);
               out.add(
                  new AuraPreviewWidget.PreviewSprite(
                     TEX_PETAL,
                     64,
                     cx + x3 * scale,
                     cy - y3 * scale * 0.8F,
                     5.5F * sizeMul * env,
                     5.5F * sizeMul * env,
                     (float)(timeSec * 3.0 + i),
                     1.0F,
                     false,
                     z3,
                     rgb,
                     0.92F * env,
                     false
                  )
               );
            }

            for (int k = 0; k < 10; k++) {
               float u = k / 9.0F;
               double th = timeSec * speed * 2.4 - u * 1.7;
               float taper = (float)Math.sin(u * Math.PI);
               this.addProjectedOrbitPt(
                  out, TEX_SPARK, 64, cx, cy, scale, 0.94 * radMul, 0.7, 0.55, timeSec * 0.4, th, 7.0F * sizeMul * taper, baseRgb, 0.85F * taper, true
               );
            }
         }
      }
   }

   private void addProjectedOrbitPt(
      List<AuraPreviewWidget.PreviewSprite> out,
      Identifier tex,
      int texSize,
      float cx,
      float cy,
      float scale,
      double r,
      double vSpan,
      double tilt,
      double az,
      double theta,
      float radiusPx,
      int rgb,
      float alpha,
      boolean whiteCore
   ) {
      double lx = Math.cos(theta) * r;
      double lz = Math.sin(theta) * r;
      double ly = Math.sin(theta) * Math.sin(tilt) * vSpan;
      double lzT = lz * Math.cos(tilt);
      double cosA = Math.cos(az);
      double sinA = Math.sin(az);
      float x3 = (float)(lx * cosA - lzT * sinA);
      float z3 = (float)(lx * sinA + lzT * cosA);
      float y3 = (float)ly;
      float sx = cx + x3 * scale;
      float sy = cy - y3 * scale * 0.82F + z3 * scale * 0.16F;
      float depthScale = 0.84F + 0.24F * Mth.clamp((z3 + 1.2F) / 2.4F, 0.0F, 1.0F);
      float rad = radiusPx * depthScale;
      out.add(new AuraPreviewWidget.PreviewSprite(tex, texSize, sx, sy, rad, rad, 0.0F, 1.0F, false, z3, rgb, alpha, whiteCore));
   }

   private static void drawSprite2D(WLGraphics2D graphics, AuraPreviewWidget.PreviewSprite p, float globalAlpha) {
      float a = Mth.clamp(p.alpha * globalAlpha, 0.0F, 1.0F);
      if (!(a <= 0.02F)) {
         float hw = Math.abs(p.halfW);
         float hh = Math.abs(p.halfH);
         if (!(hw <= 0.4F) && !(hh <= 0.4F)) {
            int col = ColorUtils.withAlpha(0xFF000000 | p.rgb, a);
            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(p.sx, p.sy);
            if (Math.abs(p.squashY - 1.0F) > 0.001F) {
               pose.scale(1.0F, p.squashY);
            }

            if (Math.abs(p.rotRad) > 0.001F) {
               pose.rotate(p.rotRad);
            }

            float u0 = p.flipX ? p.texSize : 0.0F;
            int regW = p.flipX ? -p.texSize : p.texSize;
            graphics.blitRounded(p.tex, -hw, -hh, u0, 0.0F, hw * 2.0F, hh * 2.0F, regW, p.texSize, p.texSize, p.texSize, col, 0.0F);
            if (p.whiteCore) {
               float cw = hw * 0.44F;
               float ch = hh * 0.44F;
               int core = ColorUtils.withAlpha(-1, Mth.clamp(a * 0.92F, 0.0F, 1.0F));
               graphics.blitRounded(p.tex, -cw, -ch, u0, 0.0F, cw * 2.0F, ch * 2.0F, regW, p.texSize, p.texSize, p.texSize, core, 0.0F);
            }

            pose.popMatrix();
         }
      }
   }

   @Override
   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (event.button() == 0 && !OptionRowWidget.coveredByOverlay(event.x(), event.y())) {
         float s = this.uiScale;
         float pad = 6.0F * s;
         float gap = 6.0F * s;
         float stageX = this.getX() + pad;
         float stageY = this.getY() + pad;
         float stageW = this.getWidth() - pad * 2.0F;
         float stageH = 104.0F * s;
         float swBarY = stageY + stageH + gap;
         float swBarH = 22.0F * s;
         float dotSize = 12.0F * s;
         float dotGap = Math.min(7.0F * s, (stageW - 14.0F * s - this.colors.length * dotSize) / Math.max(1, this.colors.length - 1));
         float totalDotsW = this.colors.length * dotSize + (this.colors.length - 1) * dotGap;
         float dotsStartX = stageX + (stageW - totalDotsW) * 0.5F;
         float dotsY = swBarY + (swBarH - dotSize) * 0.5F;

         for (int i = 0; i < this.colors.length; i++) {
            float dx = dotsStartX + i * (dotSize + dotGap);
            if (event.x() >= dx - 2.0F && event.x() <= dx + dotSize + 2.0F && event.y() >= dotsY - 2.0F && event.y() <= dotsY + dotSize + 2.0F) {
               this.config.setAuraColor(this.colors[i]);
               UiRippleManager.spawn((float)event.x(), (float)event.y(), this.colors[i].getPreviewArgb());
               return true;
            }
         }

         float gridTopY = swBarY + swBarH + gap;
         float tw = this.tileW();
         float th = 42.0F * s;

         for (int i = 0; i < this.styles.length; i++) {
            int col = i % 2;
            int row = i / 2;
            float tx = stageX + col * (tw + gap);
            float ty = gridTopY + row * (th + gap);
            if (event.x() >= tx && event.x() <= tx + tw && event.y() >= ty && event.y() <= ty + th) {
               this.config.setAuraStyle(this.styles[i]);
               if (!this.config.isAuraEnabled()) {
                  this.config.setAuraEnabled(true);
               }

               UiRippleManager.spawn((float)event.x(), (float)event.y(), this.config.getAccent().getArgb());
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   private record PreviewSprite(
      Identifier tex,
      int texSize,
      float sx,
      float sy,
      float halfW,
      float halfH,
      float rotRad,
      float squashY,
      boolean flipX,
      float depth,
      int rgb,
      float alpha,
      boolean whiteCore
   ) {
   }
}
