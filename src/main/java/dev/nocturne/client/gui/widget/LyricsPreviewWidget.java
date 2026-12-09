package dev.nocturne.client.gui.widget;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.spotify.LyricLayoutMode;
import dev.nocturne.client.spotify.LyricMotion;
import dev.nocturne.client.spotify.LyricsColorPreset;
import dev.nocturne.client.spotify.WorldLyricsRenderer;
import java.util.Locale;
import main.walksy.lib.api.config.option.Option;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ScrollPanel.ExtendedPaint;
import main.walksy.lib.core.gui.widget.options.OptionRowWidget;
import main.walksy.lib.core.gui.widget.options.RowContext;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.utils.ColorUtils;
import org.joml.Matrix3x2fStack;

public final class LyricsPreviewWidget extends OptionRowWidget<Object> implements ExtendedPaint {
   private static final float CARD_HEIGHT = 82.0F;
   private static final String[] SAMPLE_LINES = new String[]{"Nocturne Client", "Lights fading in the midnight sky", "Feel the rhythm take control"};
   private static final int[] DYNAMIC_PALETTE = new int[]{-51108, -11799809, -11930, -3830785, -1, -37975};
   private final NocturneClientConfig config = NocturneClientConfig.getInstance();
   private final LyricMotion.LetterTransform lt = new LyricMotion.LetterTransform();

   public LyricsPreviewWidget(Option<Object> option, RowContext ctx, int x, int y, int width, int rowHeight) {
      super(option, ctx, x, y, width, rowHeight);
      this.setHeight(Math.round(82.0F * this.uiScale));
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
      float x = this.getX() + 6.0F * s;
      float y = this.getY() + 4.0F * s;
      float w = Math.max(40.0F, this.getWidth() - 12.0F * s);
      float h = this.getHeight() - 8.0F * s;
      float radius = 10.0F * s;
      long now = System.currentTimeMillis();
      long cycleMs = 3400L;
      int lineIdx = (int)(now / cycleMs % SAMPLE_LINES.length);
      long elapsed = now % cycleMs;
      LyricsColorPreset colorPreset = this.config.getSpotifyLyricsColor();
      LyricLayoutMode layoutMode = this.config.getSpotifyLayoutMode();
      LyricMotion.Appear appear = this.config.getSpotifyAppearAnim();
      LyricMotion.Idle idle = this.config.getSpotifyIdleAnim();
      LyricMotion.Disappear disappear = this.config.getSpotifyDisappearAnim();
      boolean glow = this.config.isSpotifyLyricsGlow();
      boolean upper = this.config.isSpotifyLyricsUppercase();
      boolean dynamicWords = this.config.isSpotifyLyricsDynamicWords();
      int liveRgb = colorPreset.resolveActiveRgb(now, 0);
      int liveArgb = 0xFF000000 | liveRgb;
      graphics.fillRoundedGradient(
         x,
         y,
         x + w,
         y + h,
         ColorUtils.withAlpha(-16316404, alpha),
         ColorUtils.withAlpha(-16316404, alpha),
         ColorUtils.withAlpha(-15987178, alpha),
         ColorUtils.withAlpha(-15987178, alpha),
         radius
      );
      graphics.fillRoundedGradient(
         x,
         y + h * 0.4F,
         x + w,
         y + h,
         ColorUtils.withAlpha(liveArgb, 0.0F),
         ColorUtils.withAlpha(liveArgb, 0.0F),
         ColorUtils.withAlpha(liveArgb, 0.16F * alpha),
         ColorUtils.withAlpha(liveArgb, 0.16F * alpha),
         radius
      );
      float capSize = 6.3F * s;
      Fonts.SFPRO_DISPLAY_MEDIUM
         .extract(
            graphics,
            "LIVE PREVIEW • " + layoutMode.getDisplayName().toUpperCase(Locale.ROOT),
            x + 9.0F * s,
            y + 7.0F * s,
            capSize,
            ColorUtils.withAlpha(Theme.get().tertiaryLabel(), alpha)
         );
      String meta = appear.getDisplayName() + " • " + idle.getDisplayName() + " • " + disappear.getDisplayName();
      float metaW = Fonts.SFPRO_DISPLAY.width(meta, capSize);
      Fonts.SFPRO_DISPLAY.extract(graphics, meta, x + w - 9.0F * s - metaW, y + 7.0F * s, capSize, ColorUtils.withAlpha(liveArgb, alpha * 0.88F));
      long introDur = appear == LyricMotion.Appear.TYPEWRITER ? LyricMotion.typeMs(cycleMs) : LyricMotion.introMs(appear, cycleMs);
      long outroDur = LyricMotion.outroMs(disappear, cycleMs);
      long fadeStart = cycleMs - outroDur;
      float appearLinear = LyricMotion.clamp01((float)elapsed / (float)Math.max(1L, introDur));
      float disappearLinear = elapsed < fadeStart ? 0.0F : LyricMotion.clamp01((float)(elapsed - fadeStart) / (float)Math.max(1L, outroDur));
      String rawLine = upper ? SAMPLE_LINES[lineIdx].toUpperCase(Locale.ROOT) : SAMPLE_LINES[lineIdx];
      String[] words = rawLine.split(" ");
      int activeWord = Math.min(words.length - 1, (int)((float)elapsed / (float)cycleMs * words.length * 1.15F));
      float lineScale = LyricMotion.idleScale(idle, now, 1.0F);
      float lineLift = LyricMotion.idleLift(idle, now, 1.0F) * s * 0.85F;
      float lineRotRad = (float)Math.toRadians(LyricMotion.idleRotationDeg(idle, now, 1.0F));
      boolean multiRow = layoutMode != LyricLayoutMode.LINE && layoutMode != LyricLayoutMode.WORD_BY_WORD;
      float baseFontSize = (multiRow ? 8.6F : 10.6F) * s * lineScale;
      float spaceW = Fonts.SFPRO_DISPLAY_BOLD.width(" ", baseFontSize);
      float[] rawWidths = new float[words.length];

      for (int i = 0; i < words.length; i++) {
         rawWidths[i] = Fonts.SFPRO_DISPLAY_BOLD.width(words[i], baseFontSize);
      }

      if (layoutMode == LyricLayoutMode.LYRICS_FLOW) {
         float[][] previewSlots = new float[][]{
            {-56.0F, -9.0F, -6.0F, 1.05F}, {48.0F, -12.0F, 5.0F, 0.92F}, {-14.0F, 9.0F, 3.0F, 1.18F}, {56.0F, 11.0F, -5.0F, 0.88F}
         };
         Matrix3x2fStack pPose = graphics.pose();
         pPose.pushMatrix();
         pPose.translate(x + w * 0.5F, y + h * 0.59F);

         for (int i = 0; i < Math.min(words.length, previewSlots.length); i++) {
            float wordSlotMs = (float)cycleMs / (Math.min(words.length, previewSlots.length) + 0.8F);
            float age = (float)elapsed - i * wordSlotMs;
            if (!(age < 0.0F)) {
               boolean isCur = i == Math.min(activeWord, previewSlots.length - 1);
               float a = LyricMotion.clamp01(age / 140.0F) * (isCur ? 1.0F : 0.48F) * alpha;
               float driftY = -Math.min(age / 1000.0F * 4.5F, 9.0F) * s;
               float pop = 1.0F + 0.22F * (1.0F - LyricMotion.easeOut(LyricMotion.clamp01(age / 240.0F)));
               float wSize = 9.0F * s * previewSlots[i][3] * pop;
               int shownLen = Math.max(1, (int)Math.ceil(words[i].length() * LyricMotion.clamp01(age / 230.0F)));
               String txt = words[i].substring(0, Math.min(words[i].length(), shownLen));
               float tw = Fonts.SFPRO_DISPLAY_BOLD.width(txt, wSize);
               int wRgb = dynamicWords ? DYNAMIC_PALETTE[Math.abs(words[i].hashCode() + i * 7) % DYNAMIC_PALETTE.length] : colorPreset.resolveActiveRgb(now, i);
               int wArgb = 0xFF000000 | wRgb;
               pPose.pushMatrix();
               pPose.translate(previewSlots[i][0] * s, previewSlots[i][1] * s + driftY);
               pPose.rotate((float)Math.toRadians(previewSlots[i][2]));
               if (glow && isCur) {
                  int gCol = ColorUtils.withAlpha(wArgb, a * 0.3F);
                  Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, txt, -tw * 0.5F - 0.9F * s, -wSize * 0.48F - 0.7F * s, wSize, gCol);
                  Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, txt, -tw * 0.5F + 0.9F * s, -wSize * 0.48F + 0.7F * s, wSize, gCol);
               }

               Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, txt, -tw * 0.5F, -wSize * 0.48F, wSize, ColorUtils.withAlpha(wArgb, a));
               pPose.popMatrix();
            }
         }

         pPose.popMatrix();
      } else {
         int startWord = 0;
         int endWord = words.length;
         WorldLyricsRenderer.WordSlot[] slots;
         if (layoutMode == LyricLayoutMode.WORD_BY_WORD) {
            startWord = activeWord;
            endWord = activeWord + 1;
            float wordSlotMs = (float)cycleMs / (words.length * 1.15F);
            float wordAge = LyricMotion.clamp01(((float)elapsed - activeWord * wordSlotMs) / 180.0F);
            float pop = 1.16F * (0.76F + 0.24F * LyricMotion.backOut(wordAge));
            slots = new WorldLyricsRenderer.WordSlot[words.length];
            slots[activeWord] = new WorldLyricsRenderer.WordSlot(0.0F, 0.0F, 0.0F, pop, 0.0F);
         } else {
            slots = WorldLyricsRenderer.computeWordSlots(words, rawWidths, spaceW, layoutMode, dynamicWords, activeWord, lineIdx * 1337L + 42L);
         }

         int totalLetters = 0;

         for (int i = startWord; i < endWord; i++) {
            totalLetters += words[i].length();
         }

         float midX = x + w * 0.5F;
         float midY = y + h * 0.59F + lineLift;
         Matrix3x2fStack pose = graphics.pose();
         pose.pushMatrix();
         pose.translate(midX, midY);
         if (Math.abs(lineRotRad) > 0.001F) {
            pose.rotate(lineRotRad);
         }

         int letterIdx = 0;

         for (int i = startWord; i < endWord; i++) {
            String word = words[i];
            WorldLyricsRenderer.WordSlot slot = slots[i];
            boolean sung = layoutMode == LyricLayoutMode.WORD_BY_WORD || i <= activeWord;
            float localAppear = appearLinear;
            if (multiRow) {
               float wordSlotMs = (float)cycleMs / (words.length * 1.25F);
               float wordElapsed = (float)elapsed - i * wordSlotMs;
               if (wordElapsed < 0.0F) {
                  letterIdx += word.length();
                  continue;
               }

               localAppear = LyricMotion.clamp01(wordElapsed / 320.0F);
            }

            int wRgb = dynamicWords
               ? DYNAMIC_PALETTE[Math.abs(word.hashCode() + i * 7) % DYNAMIC_PALETTE.length]
               : (sung ? colorPreset.resolveActiveRgb(now, i) : colorPreset.getIdleRgb());
            int wArgb = 0xFF000000 | wRgb;
            float wSize = baseFontSize * slot.scale();
            float scaledWordW = rawWidths[i] * slot.scale();
            double rad = Math.toRadians(slot.rotDeg());
            float cos = (float)Math.cos(rad);
            float sin = (float)Math.sin(rad);
            float along = -scaledWordW * 0.5F;

            for (int c = 0; c < word.length(); c++) {
               String ch = String.valueOf(word.charAt(c));
               float cw = Fonts.SFPRO_DISPLAY_BOLD.width(ch, wSize);
               float localOff = along + cw * 0.5F;
               float gx = slot.cx() + localOff * cos;
               float gy = slot.cy() * s * 0.95F + localOff * sin;
               this.lt.reset();
               if (multiRow) {
                  LyricMotion.applyAppear(appear, this.lt, localAppear, c, word.length(), 0, 1);
               } else {
                  LyricMotion.applyAppear(appear, this.lt, localAppear, letterIdx, totalLetters, i - startWord, endWord - startWord);
               }

               LyricMotion.applyIdle(idle, this.lt, now, 1.0F, letterIdx, (gx + 100.0F) / Math.max(0.5F, s));
               LyricMotion.applyDisappear(disappear, this.lt, disappearLinear, letterIdx, totalLetters);
               float lAlpha = this.lt.alpha * alpha;
               if (lAlpha > 0.03F) {
                  pose.pushMatrix();
                  pose.translate(gx + this.lt.dx * s * 0.85F, gy + this.lt.dy * s * 0.85F);
                  if (Math.abs(slot.rotDeg()) > 0.05F) {
                     pose.rotate((float)rad);
                  }

                  pose.scale(this.lt.scale, this.lt.scale);
                  float drawX = -cw * 0.5F;
                  float drawY = -wSize * 0.48F;
                  if (glow && sung) {
                     int glowCol = ColorUtils.withAlpha(wArgb, lAlpha * 0.3F);
                     Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, ch, drawX - 0.9F * s, drawY - 0.7F * s, wSize, glowCol);
                     Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, ch, drawX + 0.9F * s, drawY + 0.7F * s, wSize, glowCol);
                  }

                  Fonts.SFPRO_DISPLAY_BOLD.extract(graphics, ch, drawX, drawY, wSize, ColorUtils.withAlpha(wArgb, lAlpha));
                  pose.popMatrix();
               }

               along += cw;
               letterIdx++;
            }
         }

         pose.popMatrix();
      }
   }
}
