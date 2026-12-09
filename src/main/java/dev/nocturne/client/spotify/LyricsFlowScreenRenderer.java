package dev.nocturne.client.spotify;

import dev.nocturne.client.config.NocturneClientConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public final class LyricsFlowScreenRenderer {
   private static final float ENTER_MS = 300.0F;
   private static final float EXIT_MS = 650.0F;
   private static final long WORD_LEAD_MS = 40L;
   private static final long EXIT_STAGGER_MS = 55L;
   private static final float[][] SCREEN_ANCHORS = new float[][]{
      {0.5F, 0.24F}, {0.34F, 0.3F}, {0.66F, 0.28F}, {0.5F, 0.74F}, {0.32F, 0.68F}, {0.68F, 0.7F}, {0.5F, 0.2F}, {0.38F, 0.76F}
   };
   private static final List<LyricsFlowScreenRenderer.ScreenPhrase> PHRASES = new ArrayList<>();
   private static long lastLineKey = Long.MIN_VALUE;
   private static int anchorCursor = 0;

   private LyricsFlowScreenRenderer() {
   }

   public static void clear() {
      PHRASES.clear();
      lastLineKey = Long.MIN_VALUE;
   }

   public static void render(GuiGraphics context) {
   }

   private static void renderDisabled(GuiGraphics context) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null && mc.player != null && !mc.options.hideGui) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (cfg.isSpotifyHudEnabled() && cfg.isSpotifyWorldLyricsEnabled()) {
            SpotifySyncManager sync = SpotifySyncManager.getInstance();
            WindowsSpotifyReader.Snapshot snap = sync.getSnapshot();
            if (snap != null && snap.playing() && snap.title() != null && !snap.title().isEmpty()) {
               long now = System.currentTimeMillis();
               long progressMs = snap.positionNow();
               SpotifyLyricsManager.LyricLine line = sync.getLyricsManager().getActiveLine(progressMs);
               if (line == null && cfg.isSpotifyLyricsMusicNotes()) {
                  long bucket = progressMs / 4000L * 4000L;
                  line = new SpotifyLyricsManager.LyricLine(bucket, bucket + 4000L, "♪   ♫   ♪");
               }

               long key = line == null ? Long.MIN_VALUE : line.timeMs();
               if (key != lastLineKey) {
                  lastLineKey = key;

                  for (LyricsFlowScreenRenderer.ScreenPhrase p : PHRASES) {
                     if (p.exitAt < 0L) {
                        p.exitAt = now;
                     }
                  }

                  if (line != null && line.text() != null && !line.text().isBlank()) {
                     String raw = cfg.isSpotifyLyricsUppercase() ? line.text().toUpperCase(Locale.ROOT) : line.text().trim();
                     String[] words = raw.split("\\s+");
                     if (words.length > 0 && !words[0].isEmpty()) {
                        long lineStart = now - Math.max(0L, progressMs - line.timeMs());
                        long lineDur = Math.max(900L, line.endMs() - line.timeMs());
                        long[] starts = computeWordStarts(words, lineStart, lineDur);
                        float[] anchor = SCREEN_ANCHORS[anchorCursor % SCREEN_ANCHORS.length];
                        anchorCursor++;
                        long seed = key ^ raw.hashCode() * 31L;
                        float tiltDeg = (Math.abs((int)(seed % 701L)) / 700.0F * 2.0F - 1.0F) * 3.2F;
                        PHRASES.add(new LyricsFlowScreenRenderer.ScreenPhrase(words, starts, anchor[0], anchor[1], tiltDeg, seed, lineStart + lineDur));

                        while (PHRASES.size() > 4) {
                           PHRASES.remove(0);
                        }
                     }
                  }
               }

               PHRASES.removeIf(p -> p.exitAt >= 0L && (float)(now - p.exitAt) > 650.0F + (float)(p.words.length * 55L) + 120.0F);
               if (!PHRASES.isEmpty()) {
                  Font tr = mc.font;
                  int sw = context.guiWidth();
                  int sh = context.guiHeight();
                  float userScale = Mth.clamp(cfg.getSpotifyLyricsScale(), 0.6F, 2.2F);
                  float baseScale = 1.65F * userScale;
                  double sec = System.nanoTime() * 1.0E-9;
                  int rgb = cfg.getSpotifyLyricsColor().getActiveRgb();
                  boolean glowOn = cfg.isSpotifyLyricsGlow();
                  LyricsFontStyle fontStyle = cfg.getSpotifyLyricsFont();
                  Style textStyle = fontStyle.getFontId() != null ? Style.EMPTY.withFont(new Resource(fontStyle.getFontId())) : Style.EMPTY;

                  for (LyricsFlowScreenRenderer.ScreenPhrase phrase : PHRASES) {
                     if (phrase.exitAt < 0L && now >= phrase.naturalEndMs) {
                        phrase.exitAt = phrase.naturalEndMs;
                     }

                     int n = phrase.words.length;
                     int splitIdx = n > 5 ? (n + 1) / 2 : n;
                     float spaceW = tr.width(Component.literal(" ").setStyle(textStyle));
                     float[] wWidths = new float[n];

                     for (int i = 0; i < n; i++) {
                        wWidths[i] = tr.width(Component.literal(phrase.words[i]).setStyle(textStyle));
                     }

                     float line1W = sumWidth(wWidths, 0, splitIdx, spaceW);
                     float line2W = splitIdx < n ? sumWidth(wWidths, splitIdx, n, spaceW) : 0.0F;
                     float cx = phrase.sx * sw;
                     float cy = phrase.sy * sh;
                     Matrix3x2fStack mats = context.pose();
                     mats.pushMatrix();
                     mats.translate(cx, cy);
                     mats.rotate((float)Math.toRadians(phrase.tiltDeg));
                     float curX1 = -line1W * 0.5F;
                     float curX2 = -line2W * 0.5F;
                     float lineGap = 12.5F;

                     for (int i = 0; i < n; i++) {
                        boolean secondRow = i >= splitIdx;
                        float wx = secondRow ? curX2 : curX1;
                        float wy = secondRow ? lineGap * 0.55F : (splitIdx < n ? -lineGap * 0.55F : 0.0F);
                        if (secondRow) {
                           curX2 += wWidths[i] + spaceW;
                        } else {
                           curX1 += wWidths[i] + spaceW;
                        }

                        long wordStart = phrase.wordStarts[i] - 40L;
                        float enterP = clamp01((float)(now - wordStart) / 300.0F);
                        if (!(enterP <= 0.0F)) {
                           float alpha = easeOutCubic(enterP);
                           float riseY = (1.0F - easeOutCubic(enterP)) * 6.5F;
                           float popScale = 0.82F + 0.18F * easeOutBack(enterP);
                           if (phrase.exitAt >= 0L) {
                              long exStart = phrase.exitAt + 55L * i;
                              float exP = clamp01((float)(now - exStart) / 650.0F);
                              if (exP >= 1.0F) {
                                 continue;
                              }

                              float exEase = easeInOut(exP);
                              alpha *= 1.0F - exEase;
                              riseY -= exEase * 8.0F;
                              popScale *= 1.0F - 0.08F * exEase;
                           }

                           if (!(alpha <= 0.02F)) {
                              float bobY = (float)(Math.sin(sec * 1.6 + i * 0.9 + (phrase.seed & 255L)) * 0.75);
                              float totalScale = baseScale * popScale;
                              Component wordText = Component.literal(phrase.words[i]).setStyle(textStyle);
                              float halfW = wWidths[i] * 0.5F;
                              mats.pushMatrix();
                              mats.translate((wx + halfW) * baseScale, (wy + riseY + bobY) * baseScale);
                              mats.scale(totalScale, totalScale);
                              int mainAlpha = Math.max(4, Math.min(255, Math.round(alpha * 255.0F)));
                              int mainCol = mainAlpha << 24 | rgb;
                              if (glowOn) {
                                 int glowA = Math.max(4, Math.min(255, Math.round(alpha * 0.32F * 255.0F)));
                                 int glowCol = glowA << 24 | rgb;
                                 context.drawString(tr, wordText, Math.round(-halfW - 1.0F), -5, glowCol, false);
                                 context.drawString(tr, wordText, Math.round(-halfW + 1.0F), -5, glowCol, false);
                                 context.drawString(tr, wordText, Math.round(-halfW), -6, glowCol, false);
                                 context.drawString(tr, wordText, Math.round(-halfW), -4, glowCol, false);
                              }

                              context.drawString(tr, wordText, Math.round(-halfW), -4, mainCol, true);
                              mats.popMatrix();
                           }
                        }
                     }

                     mats.popMatrix();
                  }
               }
            }
         }
      }
   }

   private static float sumWidth(float[] widths, int from, int to, float spaceW) {
      float sum = 0.0F;

      for (int i = from; i < to; i++) {
         sum += widths[i];
         if (i + 1 < to) {
            sum += spaceW;
         }
      }

      return sum;
   }

   private static long[] computeWordStarts(String[] words, long lineStart, long lineDur) {
      long[] starts = new long[words.length];
      long usable = Math.max(400L, (long)(lineDur * 0.8));
      int totalChars = 0;

      for (String w : words) {
         totalChars += Math.max(2, w.length());
      }

      int acc = 0;

      for (int i = 0; i < words.length; i++) {
         starts[i] = lineStart + usable * acc / Math.max(1, totalChars);
         acc += Math.max(2, words[i].length());
      }

      return starts;
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float easeOutCubic(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private static float easeOutBack(float t) {
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float u = t - 1.0F;
      return 1.0F + c3 * u * u * u + c1 * u * u;
   }

   private static float easeInOut(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static final class ScreenPhrase {
      final String[] words;
      final long[] wordStarts;
      final float sx;
      final float sy;
      final float tiltDeg;
      final long seed;
      final long naturalEndMs;
      long exitAt = -1L;

      ScreenPhrase(String[] words, long[] wordStarts, float sx, float sy, float tiltDeg, long seed, long naturalEndMs) {
         this.words = words;
         this.wordStarts = wordStarts;
         this.sx = sx;
         this.sy = sy;
         this.tiltDeg = tiltDeg;
         this.seed = seed;
         this.naturalEndMs = naturalEndMs;
      }
   }
}
