package dev.nocturne.client.spotify;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.nocturne.client.config.NocturneClientConfig;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class WorldLyricsRenderer {
   private static final WorldLyricsRenderer INSTANCE = new WorldLyricsRenderer();
   private static final int FULL_BRIGHT = 15728880;
   private static final double BASE_DISTANCE = 5.4;
   private static final float BASE_WORLD_SCALE = 0.036F;
   private static final Style NOTE_FALLBACK_STYLE = Style.EMPTY.withFont(new Resource(Identifier.withDefaultNamespace("default")));
   private static final Set<String> SMALL_WORDS = new HashSet<>(
      Arrays.asList(
         "the",
         "and",
         "you",
         "your",
         "got",
         "was",
         "for",
         "but",
         "not",
         "are",
         "his",
         "her",
         "its",
         "our",
         "i'm",
         "im",
         "can",
         "all",
         "too",
         "yeah",
         "they",
         "she",
         "him",
         "this",
         "from",
         "le",
         "la",
         "les",
         "de",
         "du",
         "des",
         "un",
         "une",
         "et",
         "en",
         "à",
         "au",
         "je",
         "tu",
         "il",
         "on",
         "ce"
      )
   );
   private static final int[] DYNAMIC_PALETTE = new int[]{-51108, -11799809, -11930, -3830785, -1, -37975};
   private static final float[][] GLOW_OFFSETS = new float[][]{{-0.9F, -0.7F}, {0.9F, -0.7F}, {-0.9F, 0.7F}, {0.9F, 0.7F}};
   private static final float[][] FLOW_SLOTS = new float[][]{
      {-28.0F, 14.0F},
      {28.0F, 14.0F},
      {-30.0F, -4.0F},
      {30.0F, -4.0F},
      {-22.0F, -15.0F},
      {22.0F, -15.0F},
      {-16.0F, 19.0F},
      {16.0F, 19.0F},
      {-34.0F, 6.0F},
      {34.0F, 6.0F},
      {-26.0F, -11.0F},
      {26.0F, -11.0F},
      {-18.0F, 12.0F},
      {18.0F, 12.0F}
   };
   private final List<WorldLyricsRenderer.WorldLyricPiece> pieces = new ArrayList<>();
   private final List<WorldLyricsRenderer.FlowChunk> flowChunks = new ArrayList<>();
   private final Random flowRng = new Random();
   private int flowLastSlot = -1;
   private int flowPrevSlot = -1;
   private final LyricMotion.LetterTransform scratchTransform = new LyricMotion.LetterTransform();
   private long currentLineKey = Long.MIN_VALUE;
   private Vec3 smoothedFollowPos = Vec3.ZERO;
   private long lastFollowNanos = 0L;

   private WorldLyricsRenderer() {
   }

   public static WorldLyricsRenderer getInstance() {
      return INSTANCE;
   }

   public void clear() {
      synchronized (this.pieces) {
         this.pieces.clear();
         this.flowChunks.clear();
      }

      this.currentLineKey = Long.MIN_VALUE;
      this.smoothedFollowPos = Vec3.ZERO;
   }

   public void updateCurrentLine(SpotifyLyricsManager.LyricLine line, long progressMs) {
      long key = line == null ? Long.MIN_VALUE : line.timeMs();
      if (key != this.currentLineKey) {
         this.currentLineKey = key;
         long now = System.currentTimeMillis();
         synchronized (this.pieces) {
            for (WorldLyricsRenderer.WorldLyricPiece p : this.pieces) {
               p.fadeAt = Math.min(p.fadeAt, now);
            }

            if (line != null) {
               Minecraft mc = Minecraft.getInstance();
               if (mc != null && mc.player != null && mc.level != null) {
                  NocturneClientConfig cfg = NocturneClientConfig.getInstance();
                  if (cfg.isSpotifyHudEnabled() && cfg.isSpotifyWorldLyricsEnabled()) {
                     String text = cfg.isSpotifyLyricsUppercase() ? line.text().toUpperCase(Locale.ROOT) : line.text();
                     String[] words = text.trim().split("\\s+");
                     if (words.length != 0 && !words[0].isEmpty()) {
                        Camera camera = mc.gameRenderer.getMainCamera();
                        Vec3 eye = camera.position();
                        float yaw = camera.yRot();
                        float pitch = Mth.clamp(camera.xRot(), -18.0F, 12.0F);
                        Vec3 look = Vec3.directionFromRotation(pitch, yaw);
                        Vec3 desired = eye.add(look.scale(5.4)).add(0.0, 0.55, 0.0);
                        Vec3 placed = clipAgainstWorld(mc, eye, desired);
                        placed = keepAboveFloor(mc, placed);
                        if (this.smoothedFollowPos.equals(Vec3.ZERO) || this.smoothedFollowPos.distanceToSqr(mc.player.position()) > 1024.0) {
                           this.smoothedFollowPos = mc.player.position();
                        }

                        long lineStart = now - Math.max(0L, progressMs - line.timeMs());
                        long lineDuration = Math.max(800L, line.endMs() - line.timeMs());
                        long[] wordTimes = computeWordTimes(words, lineStart, lineDuration);
                        long fadeAt = lineStart + lineDuration;
                        Vec3 placedPos = placed;
                        this.pieces.removeIf(old -> {
                           Vec3 oldPos = cfg.isSpotifyLyricsFollowPlayer() ? old.worldPos.add(this.smoothedFollowPos.subtract(old.playerAnchor)) : old.worldPos;
                           return oldPos.distanceToSqr(placedPos) < 4.5 || old.fadeAt <= now;
                        });
                        this.pieces
                           .add(
                              new WorldLyricsRenderer.WorldLyricPiece(
                                 words, wordTimes, placed, this.smoothedFollowPos, yaw, pitch * 0.25F, now, fadeAt, lineDuration, key ^ text.hashCode() * 31L
                              )
                           );

                        while (this.pieces.size() > 6) {
                           this.pieces.remove(0);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   public void renderAll(PoseStack matrices, Vec3 cameraPos, SubmitNodeCollector queue) {
      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.player != null && mc.level != null) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (cfg.isSpotifyHudEnabled() && cfg.isSpotifyWorldLyricsEnabled()) {
            long now = System.currentTimeMillis();
            this.updateFollow(mc);
            LyricLayoutMode layoutMode = cfg.getSpotifyLayoutMode();
            LyricMotion.Appear appear = cfg.getSpotifyAppearAnim();
            LyricMotion.Idle idle = cfg.getSpotifyIdleAnim();
            LyricMotion.Disappear disappear = cfg.getSpotifyDisappearAnim();
            synchronized (this.pieces) {
               this.pieces.removeIf(px -> {
                  long outroMs = LyricMotion.outroMs(disappear, px.windowMs);
                  return now - px.fadeAt > outroMs + 60L || this.resolveWorldPos(px, cfg.isSpotifyLyricsFollowPlayer()).distanceToSqr(cameraPos) > 4096.0;
               });
               if (!this.pieces.isEmpty()) {
                  Font tr = mc.font;
                  LyricsFontStyle font = cfg.getSpotifyLyricsFont();
                  LyricsColorPreset colorPreset = cfg.getSpotifyLyricsColor();
                  float userScale = Mth.clamp(cfg.getSpotifyLyricsScale(), 0.6F, 1.8F);
                  boolean follow = cfg.isSpotifyLyricsFollowPlayer();
                  boolean glow = cfg.isSpotifyLyricsGlow();
                  boolean dynamicWords = cfg.isSpotifyLyricsDynamicWords();
                  if (layoutMode == LyricLayoutMode.LYRICS_FLOW) {
                     this.renderLyricsFlowMode(mc, matrices, cameraPos, queue, tr, now, font, colorPreset, userScale, follow, glow, dynamicWords);
                  } else {
                     this.flowChunks.clear();

                     for (WorldLyricsRenderer.WorldLyricPiece p : this.pieces) {
                        this.renderPiece(
                           matrices,
                           cameraPos,
                           queue,
                           tr,
                           p,
                           now,
                           font,
                           colorPreset,
                           layoutMode,
                           appear,
                           idle,
                           disappear,
                           userScale,
                           follow,
                           glow,
                           dynamicWords
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private void renderLyricsFlowMode(
      Minecraft mc,
      PoseStack matrices,
      Vec3 cameraPos,
      SubmitNodeCollector queue,
      Font tr,
      long now,
      LyricsFontStyle font,
      LyricsColorPreset colorPreset,
      float userScale,
      boolean follow,
      boolean glow,
      boolean dynamicWords
   ) {
      if (!this.pieces.isEmpty()) {
         WorldLyricsRenderer.WorldLyricPiece latest = this.pieces.get(this.pieces.size() - 1);
         if (now <= latest.fadeAt + 300L) {
            if (latest.flowChunkTexts == null) {
               buildFlowChunks(latest);
            }

            while (latest.nextFlowChunk < latest.flowChunkTexts.length && now >= latest.flowChunkTimes[latest.nextFlowChunk]) {
               this.spawnFlowChunk(mc, tr, font, userScale, latest.flowChunkTexts[latest.nextFlowChunk], latest.nextFlowChunk, now);
               latest.nextFlowChunk++;
            }
         }
      }

      this.flowChunks.removeIf(fcx -> fcx.goneAt != 0L && now - fcx.goneAt > 2200L);
      if (!this.flowChunks.isEmpty()) {
         Style fontBase = font.applyTo(Style.EMPTY);
         Iterator var15 = this.flowChunks.iterator();

         while (true) {
            WorldLyricsRenderer.FlowChunk fc;
            long age;
            float alpha;
            float bright;
            boolean current;
            while (true) {
               if (!var15.hasNext()) {
                  return;
               }

               fc = (WorldLyricsRenderer.FlowChunk)var15.next();
               age = now - fc.bornAt;
               alpha = LyricMotion.clamp01((float)age / 140.0F);
               bright = 1.0F;
               current = fc.goneAt == 0L;
               if (current) {
                  break;
               }

               float k = (float)(now - fc.goneAt) / 2200.0F;
               if (!(k >= 1.0F)) {
                  alpha *= 1.0F - k * k;
                  bright = 1.0F - 0.5F * LyricMotion.easeOut(LyricMotion.clamp01((float)(now - fc.goneAt) / 240.0F));
                  break;
               }
            }

            if (!(alpha < 0.03F)) {
               double driftY = Math.min(age / 1000.0 * 0.25, 1.0);
               float pop = 1.0F + 0.22F * (1.0F - LyricMotion.easeOut(LyricMotion.clamp01((float)age / 240.0F)));
               float scale = 0.041399997F * userScale * fc.size * pop;
               String fullText = fc.text;
               int shownLen = Math.max(1, (int)Math.ceil(fullText.length() * LyricMotion.clamp01((float)age / 230.0F)));
               String shown = fullText.substring(0, Math.min(fullText.length(), shownLen));
               float fullW = measureWordWidth(tr, fullText, fontBase);
               int baseRgb = dynamicWords
                  ? DYNAMIC_PALETTE[Math.abs(fullText.hashCode() + fc.chunkIndex * 7) % DYNAMIC_PALETTE.length]
                  : colorPreset.resolveActiveRgb(now, fc.chunkIndex);
               int rgb = blendDark(baseRgb, bright);
               int alphaByte = Mth.clamp(Math.round(alpha * 255.0F), 8, 255);
               int mainAlpha = alphaByte << 24 | 16777215;
               int glowAlpha = Mth.clamp(Math.round(alpha * bright * (current ? 92.0F : 56.0F)), 4, 255);
               int shadowAlpha = Mth.clamp(Math.round(alpha * 115.0F), 4, 255);
               Vec3 pos = follow ? fc.worldPos.add(this.smoothedFollowPos.subtract(fc.playerAnchor)) : fc.worldPos;
               matrices.pushPose();
               matrices.translate(pos.x - cameraPos.x, pos.y + driftY - cameraPos.y, pos.z - cameraPos.z);
               matrices.mulPose(Axis.YP.rotationDegrees(-fc.yaw + fc.yawTilt));
               matrices.mulPose(Axis.XP.rotationDegrees(fc.pitchTilt));
               matrices.mulPose(Axis.ZP.rotationDegrees(fc.rollTilt));
               matrices.scale(-scale, -scale, scale);
               float cursorX = -fullW * 0.5F;

               for (int c = 0; c < shown.length(); c++) {
                  char ch = shown.charAt(c);
                  String gs = String.valueOf(ch);
                  Style gsStyle = isNoteGlyph(ch) ? NOTE_FALLBACK_STYLE : fontBase;
                  float cw = tr.width(Component.literal(gs).setStyle(gsStyle));
                  FormattedCharSequence ord = Component.literal(gs).setStyle(gsStyle.withColor(rgb)).getVisualOrderText();
                  if (!glow) {
                     FormattedCharSequence shadowOrd = Component.literal(gs).setStyle(gsStyle.withColor(658450)).getVisualOrderText();
                     matrices.pushPose();
                     matrices.translate(0.0F, 0.0F, 0.05F);
                     queue.submitText(matrices, cursorX + 0.65F, -3.85F, shadowOrd, false, DisplayMode.NORMAL, 15728880, shadowAlpha << 24 | 16777215, 0, 0);
                     matrices.popPose();
                  } else {
                     matrices.pushPose();
                     matrices.translate(0.0F, 0.0F, 0.06F);
                     int gCol = glowAlpha << 24 | 16777215;

                     for (float[] offset : GLOW_OFFSETS) {
                        queue.submitText(matrices, cursorX + offset[0], -4.5F + offset[1], ord, false, DisplayMode.NORMAL, 15728880, gCol, 0, 0);
                     }

                     matrices.popPose();
                  }

                  queue.submitText(matrices, cursorX, -4.5F, ord, false, DisplayMode.NORMAL, 15728880, mainAlpha, 0, 0);
                  cursorX += cw;
               }

               matrices.popPose();
            }
         }
      }
   }

   private static void buildFlowChunks(WorldLyricsRenderer.WorldLyricPiece p) {
      List<String> texts = new ArrayList<>();
      List<Long> times = new ArrayList<>();
      int i = 0;

      while (i < p.words.length) {
         String a = p.words[i];
         if (a.length() <= 3 && i + 1 < p.words.length) {
            texts.add(a + " " + p.words[i + 1]);
            times.add(p.wordTimes[i]);
            i += 2;
         } else {
            texts.add(a);
            times.add(p.wordTimes[i]);
            i++;
         }
      }

      p.flowChunkTexts = texts.toArray(new String[0]);
      p.flowChunkTimes = new long[times.size()];

      for (int k = 0; k < times.size(); k++) {
         p.flowChunkTimes[k] = times.get(k);
      }
   }

   private void spawnFlowChunk(Minecraft mc, Font tr, LyricsFontStyle font, float userScale, String text, int chunkIndex, long now) {
      if (mc.player != null && mc.gameRenderer != null) {
         Camera camera = mc.gameRenderer.getMainCamera();
         Vec3 eye = camera.position();
         float camYaw = camera.yRot();
         float camPitch = Mth.clamp(camera.xRot(), -20.0F, 15.0F);
         Style fontBase = font.applyTo(Style.EMPTY);
         float rawW = measureWordWidth(tr, text, fontBase);
         double bestScore = Double.MAX_VALUE;
         float bestYawOff = 0.0F;
         float bestPitchOff = 0.0F;
         double bestDist = 7.5;
         float bestSize = 1.0F;
         float bestHalfW = 0.8F;
         float bestHalfH = 0.35F;
         int bestSlot = 0;

         for (int attempt = 0; attempt < FLOW_SLOTS.length * 2; attempt++) {
            int slot = attempt < FLOW_SLOTS.length
               ? (attempt + Math.max(0, this.flowLastSlot + 3)) % FLOW_SLOTS.length
               : this.flowRng.nextInt(FLOW_SLOTS.length);
            if (slot != this.flowLastSlot && slot != this.flowPrevSlot) {
               float yawOff = FLOW_SLOTS[slot][0] + (this.flowRng.nextFloat() - 0.5F) * 5.0F;
               float pitchOff = FLOW_SLOTS[slot][1] + (this.flowRng.nextFloat() - 0.5F) * 4.5F;
               double dist = 6.2 + this.flowRng.nextDouble() * 4.0;
               float size = 0.85F + this.flowRng.nextFloat() * 0.35F;
               float scale = 0.040319998F * userScale * size;
               float hw = rawW * scale * 0.58F;
               float hh = 9.0F * scale * 0.72F;
               double az = Math.toRadians(camYaw + yawOff);
               double el = Math.toRadians(Mth.clamp(-camPitch + pitchOff * 0.88F, -24.0F, 34.0F));
               double score = this.computeFlowOverlapScore(az, el, dist, hw, hh, eye);
               if (Math.abs(yawOff) < 13.0F && Math.abs(pitchOff) < 11.0F) {
                  score += 12.0;
               }

               if (score < bestScore) {
                  bestScore = score;
                  bestYawOff = yawOff;
                  bestPitchOff = pitchOff;
                  bestDist = dist;
                  bestSize = size;
                  bestHalfW = hw;
                  bestHalfH = hh;
                  bestSlot = slot;
                  if (score <= 0.0) {
                     break;
                  }
               }
            }
         }

         this.flowPrevSlot = this.flowLastSlot;
         this.flowLastSlot = bestSlot;
         Vec3 dir = Vec3.directionFromRotation(Mth.clamp(camPitch - bestPitchOff * 0.88F, -34.0F, 24.0F), camYaw + bestYawOff);
         Vec3 desired = eye.add(dir.scale(bestDist)).add(0.0, 0.35, 0.0);
         Vec3 placed = keepAboveFloor(mc, clipAgainstWorld(mc, eye, desired));
         float yawTilt = (this.flowRng.nextBoolean() ? 1.0F : -1.0F) * (8.0F + this.flowRng.nextFloat() * 14.0F);
         float pitchTilt = (this.flowRng.nextFloat() - 0.5F) * 10.0F;
         float rollTilt = (this.flowRng.nextFloat() - 0.5F) * 7.0F;

         for (WorldLyricsRenderer.FlowChunk fc : this.flowChunks) {
            if (fc.goneAt == 0L) {
               fc.goneAt = now;
            }
         }

         this.flowChunks
            .add(
               new WorldLyricsRenderer.FlowChunk(
                  text, chunkIndex, placed, this.smoothedFollowPos, camYaw + bestYawOff, yawTilt, pitchTilt, rollTilt, bestSize, bestHalfW, bestHalfH, now
               )
            );

         while (this.flowChunks.size() > 7) {
            this.flowChunks.remove(0);
         }
      }
   }

   private double computeFlowOverlapScore(double az, double el, double dist, float hw, float hh, Vec3 eye) {
      double score = 0.0;
      double angW = hw / Math.max(1.0, dist);
      double angH = hh / Math.max(1.0, dist);

      for (WorldLyricsRenderer.FlowChunk o : this.flowChunks) {
         double ex = o.worldPos.x - eye.x;
         double ey = o.worldPos.y - eye.y;
         double ez = o.worldPos.z - eye.z;
         double d = Math.sqrt(ex * ex + ey * ey + ez * ez);
         if (!(d < 0.5)) {
            double oAz = Math.atan2(-ex, ez);
            double oEl = Math.asin(Math.max(-1.0, Math.min(1.0, ey / d)));
            double dAz = Math.abs(((az - oAz) % (Math.PI * 2) + (Math.PI * 3)) % (Math.PI * 2) - Math.PI) * Math.cos(el);
            double dEl = Math.abs(el - oEl);
            double needW = angW + o.halfW / d + 0.14;
            double needH = angH + o.halfH / d + 0.11;
            if (dAz < needW && dEl < needH) {
               score += (1.0 - dAz / needW) * 2.0 + (1.0 - dEl / needH) * 2.0 + 1.0;
            }
         }
      }

      return score;
   }

   private void renderPiece(
      PoseStack matrices,
      Vec3 cameraPos,
      SubmitNodeCollector queue,
      Font tr,
      WorldLyricsRenderer.WorldLyricPiece p,
      long now,
      LyricsFontStyle font,
      LyricsColorPreset colorPreset,
      LyricLayoutMode layoutMode,
      LyricMotion.Appear appear,
      LyricMotion.Idle idle,
      LyricMotion.Disappear disappear,
      float userScale,
      boolean follow,
      boolean glow,
      boolean dynamicWords
   ) {
      long introDur = appear == LyricMotion.Appear.TYPEWRITER ? LyricMotion.typeMs(p.windowMs) : LyricMotion.introMs(appear, p.windowMs);
      long outroDur = LyricMotion.outroMs(disappear, p.windowMs);
      float appearLinear = LyricMotion.clamp01((float)(now - p.spawnedAt) / (float)Math.max(1L, introDur));
      float disappearLinear = now < p.fadeAt ? 0.0F : LyricMotion.clamp01((float)(now - p.fadeAt) / (float)Math.max(1L, outroDur));
      if (!(disappearLinear >= 1.0F)) {
         int activeWordIdx = -1;

         for (int i = 0; i < p.words.length; i++) {
            if (now >= p.wordTimes[i]) {
               activeWordIdx = i;
            }
         }

         Style fontBase = font.applyTo(Style.EMPTY);
         int idleRgb = colorPreset.getIdleRgb();
         float spaceW = tr.width(Component.literal(" ").setStyle(fontBase));
         float[] rawWidths = new float[p.words.length];

         for (int w = 0; w < p.words.length; w++) {
            rawWidths[w] = measureWordWidth(tr, p.words[w], fontBase);
         }

         int startWord = 0;
         int endWord = p.words.length;
         WorldLyricsRenderer.WordSlot[] slots;
         if (layoutMode == LyricLayoutMode.WORD_BY_WORD) {
            int idx = Math.max(0, Math.min(p.words.length - 1, activeWordIdx));
            startWord = idx;
            endWord = idx + 1;
            float wordAge = LyricMotion.clamp01((float)(now - p.wordTimes[idx]) / 180.0F);
            float pop = 1.15F * (0.76F + 0.24F * LyricMotion.backOut(wordAge));
            slots = new WorldLyricsRenderer.WordSlot[p.words.length];
            slots[idx] = new WorldLyricsRenderer.WordSlot(0.0F, 0.0F, 0.0F, pop, 0.0F);
         } else {
            slots = computeWordSlots(p.words, rawWidths, spaceW, layoutMode, dynamicWords, activeWordIdx, p.seed);
         }

         float minX = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         int totalLetters = 0;

         for (int w = startWord; w < endWord; w++) {
            WorldLyricsRenderer.WordSlot slot = slots[w];
            float halfW = rawWidths[w] * slot.scale * 0.5F;
            minX = Math.min(minX, slot.cx - halfW);
            maxX = Math.max(maxX, slot.cx + halfW);
            totalLetters += p.words[w].length();
         }

         if (totalLetters != 0) {
            float totalSpanW = Math.max(1.0F, maxX - minX);
            float fit = Math.min(1.0F, 230.0F / totalSpanW);
            float lineIdleScale = LyricMotion.idleScale(idle, now, 1.0F);
            float lineIdleLift = LyricMotion.idleLift(idle, now, 1.0F);
            float lineIdleRot = LyricMotion.idleRotationDeg(idle, now, 1.0F);
            float baseScale = 0.036F * userScale * fit * lineIdleScale;
            Vec3 worldPos = this.resolveWorldPos(p, follow);
            matrices.pushPose();
            matrices.translate(worldPos.x - cameraPos.x, worldPos.y - cameraPos.y, worldPos.z - cameraPos.z);
            matrices.mulPose(Axis.YP.rotationDegrees(-p.yaw));
            matrices.mulPose(Axis.XP.rotationDegrees(p.pitch));
            if (Math.abs(lineIdleRot) > 0.02F) {
               matrices.mulPose(Axis.ZP.rotationDegrees(lineIdleRot));
            }

            matrices.scale(-baseScale, -baseScale, baseScale);
            boolean revealByWord = layoutMode == LyricLayoutMode.HERO_WORDS
               || layoutMode == LyricLayoutMode.HERO_TILTED
               || layoutMode == LyricLayoutMode.MAGAZINE_STACK
               || layoutMode == LyricLayoutMode.SCATTER_3D;
            int letterIdx = 0;
            LyricMotion.LetterTransform lt = this.scratchTransform;

            for (int w = startWord; w < endWord; w++) {
               String word = p.words[w];
               WorldLyricsRenderer.WordSlot slot = slots[w];
               boolean isSung = layoutMode == LyricLayoutMode.WORD_BY_WORD || w <= activeWordIdx;
               float localAppear = appearLinear;
               if (revealByWord) {
                  long wordElapsed = now - p.wordTimes[w];
                  if (wordElapsed < 0L) {
                     letterIdx += word.length();
                     continue;
                  }

                  long wordIntro = Math.min(introDur, 360L);
                  localAppear = LyricMotion.clamp01((float)wordElapsed / (float)Math.max(1L, wordIntro));
               }

               int rgb;
               if (dynamicWords) {
                  int dyn = DYNAMIC_PALETTE[Math.abs(word.hashCode() + w * 7) % DYNAMIC_PALETTE.length];
                  rgb = isSung ? dyn : blendDark(dyn, 0.52F);
               } else {
                  rgb = isSung ? colorPreset.resolveActiveRgb(now, w) : idleRgb;
               }

               double rad = Math.toRadians(slot.rotDeg);
               float cos = (float)Math.cos(rad);
               float sin = (float)Math.sin(rad);
               float along = -rawWidths[w] * 0.5F;

               for (int c = 0; c < word.length(); c++) {
                  char ch = word.charAt(c);
                  String glyphStr = String.valueOf(ch);
                  Style glyphStyle = isNoteGlyph(ch) ? NOTE_FALLBACK_STYLE : fontBase;
                  float rawCharW = tr.width(Component.literal(glyphStr).setStyle(glyphStyle));
                  float localOffset = (along + rawCharW * 0.5F) * slot.scale;
                  float gxWorld = slot.cx + localOffset * cos;
                  float gyWorld = slot.cy + localOffset * sin;
                  lt.reset();
                  if (revealByWord) {
                     LyricMotion.applyAppear(appear, lt, localAppear, c, word.length(), 0, 1);
                  } else {
                     LyricMotion.applyAppear(appear, lt, localAppear, letterIdx, totalLetters, w - startWord, endWord - startWord);
                  }

                  LyricMotion.applyIdle(idle, lt, now, 1.0F, letterIdx, gxWorld + 120.0F);
                  LyricMotion.applyDisappear(disappear, lt, disappearLinear, letterIdx, totalLetters);
                  if (lt.alpha > 0.03F) {
                     int alphaByte = Mth.clamp(Math.round(lt.alpha * 255.0F), 8, 255);
                     int mainAlpha = alphaByte << 24 | 16777215;
                     int glowAlpha = Mth.clamp(Math.round(lt.alpha * 78.0F), 4, 255);
                     int shadowAlpha = Mth.clamp(Math.round(lt.alpha * 115.0F), 4, 255);
                     float totalScale = slot.scale * lt.scale;
                     FormattedCharSequence glyphOrd = Component.literal(glyphStr).setStyle(glyphStyle.withColor(rgb)).getVisualOrderText();
                     matrices.pushPose();
                     matrices.translate(gxWorld + lt.dx, gyWorld + lt.dy + lineIdleLift, slot.z);
                     if (Math.abs(slot.rotDeg) > 0.05F) {
                        matrices.mulPose(Axis.ZP.rotationDegrees(slot.rotDeg));
                     }

                     matrices.scale(totalScale, totalScale, 1.0F);
                     float gx = -rawCharW * 0.5F;
                     float gy = -4.5F;
                     if (glow) {
                        matrices.pushPose();
                        matrices.translate(0.0F, 0.0F, 0.06F);
                        int gCol = glowAlpha << 24 | 16777215;

                        for (float[] offset : GLOW_OFFSETS) {
                           queue.submitText(matrices, gx + offset[0], gy + offset[1], glyphOrd, false, DisplayMode.NORMAL, 15728880, gCol, 0, 0);
                        }

                        matrices.popPose();
                     } else {
                        FormattedCharSequence shadowOrd = Component.literal(glyphStr).setStyle(glyphStyle.withColor(658450)).getVisualOrderText();
                        matrices.pushPose();
                        matrices.translate(0.0F, 0.0F, 0.05F);
                        queue.submitText(matrices, gx + 0.65F, gy + 0.65F, shadowOrd, false, DisplayMode.NORMAL, 15728880, shadowAlpha << 24 | 16777215, 0, 0);
                        matrices.popPose();
                     }

                     queue.submitText(matrices, gx, gy, glyphOrd, false, DisplayMode.NORMAL, 15728880, mainAlpha, 0, 0);
                     matrices.popPose();
                  }

                  along += rawCharW;
                  letterIdx++;
               }
            }

            matrices.popPose();
         }
      }
   }

   public static WorldLyricsRenderer.WordSlot[] computeWordSlots(
      String[] words, float[] rawWidths, float spaceW, LyricLayoutMode mode, boolean dynamicWords, int activeWordIdx, long seed
   ) {
      int n = words.length;
      WorldLyricsRenderer.WordSlot[] slots = new WorldLyricsRenderer.WordSlot[n];
      if (n == 0) {
         return slots;
      }

      if (mode == LyricLayoutMode.LINE) {
         float totalW = -spaceW;
         float[] scales = new float[n];

         for (int i = 0; i < n; i++) {
            scales[i] = dynamicWords ? dynamicWordScale(words[i], i, i == activeWordIdx) : 1.0F;
            totalW += rawWidths[i] * scales[i] + spaceW;
         }

         float x = -totalW * 0.5F;

         for (int i = 0; i < n; i++) {
            float w = rawWidths[i] * scales[i];
            slots[i] = new WorldLyricsRenderer.WordSlot(x + w * 0.5F, 0.0F, 0.0F, scales[i], 0.0F);
            x += w + spaceW;
         }

         return slots;
      } else {
         Random rng = new Random(seed);
         if (mode != LyricLayoutMode.HERO_WORDS && mode != LyricLayoutMode.HERO_TILTED) {
            if (mode == LyricLayoutMode.MAGAZINE_STACK) {
               float[] scales = new float[n];

               for (int i = 0; i < n; i++) {
                  String lower = words[i].toLowerCase(Locale.ROOT).replaceAll("[^a-zà-ÿ']", "");
                  if (SMALL_WORDS.contains(lower) || words[i].length() <= 2) {
                     scales[i] = 0.68F + rng.nextFloat() * 0.12F;
                  } else if (i != 0 && words[i].length() < 7 && !(rng.nextFloat() < 0.28F)) {
                     scales[i] = 0.94F + rng.nextFloat() * 0.2F;
                  } else {
                     scales[i] = 1.48F + rng.nextFloat() * 0.28F;
                  }
               }

               int split = Math.max(1, (n + 1) / 2);
               layoutCenteredRow(slots, rawWidths, scales, spaceW * 1.2F, 0, split, -7.5F, rng, 0.0F, 0.0F);
               if (split < n) {
                  layoutCenteredRow(slots, rawWidths, scales, spaceW * 1.2F, split, n, 8.5F, rng, 0.0F, 0.0F);
               }

               return slots;
            } else {
               float[] scales = new float[n];

               for (int i = 0; i < n; i++) {
                  scales[i] = 0.88F + rng.nextFloat() * 0.72F;
               }

               int split = Math.max(1, (n + 1) / 2);
               layoutCenteredRow(slots, rawWidths, scales, spaceW * 2.2F, 0, split, -9.5F, rng, 10.0F, 6.0F);
               if (split < n) {
                  layoutCenteredRow(slots, rawWidths, scales, spaceW * 2.2F, split, n, 9.5F, rng, 10.0F, 6.0F);
               }

               return slots;
            }
         } else {
            boolean tilted = mode == LyricLayoutMode.HERO_TILTED;
            float heroScale = 1.65F;
            slots[0] = new WorldLyricsRenderer.WordSlot(0.0F, -9.0F, 0.0F, heroScale, 0.0F);
            if (n > 1) {
               float[] scales = new float[n];
               float[] tilts = new float[n];
               float rowW = -spaceW * 1.2F;

               for (int i = 1; i < n; i++) {
                  scales[i] = tilted ? 0.86F + rng.nextFloat() * 0.24F : 1.0F;
                  tilts[i] = tilted ? (rng.nextFloat() * 2.0F - 1.0F) * 5.0F : 0.0F;
                  rowW += rawWidths[i] * scales[i] + spaceW * 1.2F;
               }

               float x = -rowW * 0.5F;

               for (int i = 1; i < n; i++) {
                  float w = rawWidths[i] * scales[i];
                  float jy = tilted ? (rng.nextFloat() * 2.0F - 1.0F) * 1.8F : 0.0F;
                  slots[i] = new WorldLyricsRenderer.WordSlot(x + w * 0.5F, 8.0F + jy, 0.0F, scales[i], tilts[i]);
                  x += w + spaceW * 1.2F;
               }
            }

            return slots;
         }
      }
   }

   private static void layoutCenteredRow(
      WorldLyricsRenderer.WordSlot[] slots,
      float[] rawWidths,
      float[] scales,
      float gap,
      int start,
      int end,
      float baseY,
      Random rng,
      float maxTilt,
      float maxZ
   ) {
      float rowW = -gap;

      for (int i = start; i < end; i++) {
         rowW += rawWidths[i] * scales[i] + gap;
      }

      float x = -rowW * 0.5F;

      for (int i = start; i < end; i++) {
         float w = rawWidths[i] * scales[i];
         float jy = maxTilt > 0.0F ? (rng.nextFloat() * 2.0F - 1.0F) * 4.5F : 0.0F;
         float tilt = maxTilt > 0.0F ? (rng.nextFloat() * 2.0F - 1.0F) * maxTilt : 0.0F;
         float z = maxZ > 0.0F ? (rng.nextFloat() * 2.0F - 1.0F) * maxZ : 0.0F;
         slots[i] = new WorldLyricsRenderer.WordSlot(x + w * 0.5F, baseY + jy, z, scales[i], tilt);
         x += w + gap;
      }
   }

   private static float measureWordWidth(Font tr, String word, Style fontBase) {
      float w = 0.0F;

      for (int i = 0; i < word.length(); i++) {
         char ch = word.charAt(i);
         Style s = isNoteGlyph(ch) ? NOTE_FALLBACK_STYLE : fontBase;
         w += tr.width(Component.literal(String.valueOf(ch)).setStyle(s));
      }

      return w;
   }

   private static boolean isNoteGlyph(char ch) {
      return ch == 9834 || ch == 9835 || ch == 9833 || ch == 9836;
   }

   public static float dynamicWordScale(String word, int index, boolean active) {
      int h = Math.abs(word.hashCode() * 31 + index * 17) % 100;
      float base;
      if (word.length() >= 7) {
         base = 1.18F + h % 14 * 0.01F;
      } else if (word.length() <= 3) {
         base = 0.84F + h % 10 * 0.01F;
      } else {
         base = 0.94F + h % 26 * 0.01F;
      }

      return active ? base * 1.08F : base;
   }

   private static int blendDark(int rgb, float factor) {
      int r = Math.round((rgb >>> 16 & 0xFF) * factor);
      int g = Math.round((rgb >>> 8 & 0xFF) * factor);
      int b = Math.round((rgb & 0xFF) * factor);
      return r << 16 | g << 8 | b;
   }

   private Vec3 resolveWorldPos(WorldLyricsRenderer.WorldLyricPiece p, boolean followPlayer) {
      return !followPlayer ? p.worldPos : p.worldPos.add(this.smoothedFollowPos.subtract(p.playerAnchor));
   }

   private void updateFollow(Minecraft mc) {
      if (mc.player != null) {
         Vec3 target = mc.player.position();
         long nowNs = System.nanoTime();
         float dt = this.lastFollowNanos == 0L ? 1.0F : Math.min(0.25F, (float)(nowNs - this.lastFollowNanos) / 1.0E9F);
         this.lastFollowNanos = nowNs;
         if (!this.smoothedFollowPos.equals(Vec3.ZERO) && !(this.smoothedFollowPos.distanceToSqr(target) > 1024.0)) {
            double k = 1.0 - Math.exp(-dt * 8.5);
            this.smoothedFollowPos = this.smoothedFollowPos.add(target.subtract(this.smoothedFollowPos).scale(k));
         } else {
            this.smoothedFollowPos = target;
         }
      }
   }

   private static Vec3 clipAgainstWorld(Minecraft mc, Vec3 eye, Vec3 desired) {
      if (mc.level != null && mc.player != null) {
         BlockHitResult hit = mc.level.clip(new ClipContext(eye, desired, Block.VISUAL, Fluid.NONE, mc.player));
         if (hit != null && hit.getType() == Type.BLOCK) {
            Vec3 hitPos = hit.getLocation();
            Vec3 dir = eye.subtract(hitPos).normalize();
            Vec3 pulled = hitPos.add(dir.scale(0.45));
            return pulled.distanceTo(eye) < 1.6 ? eye.add(desired.subtract(eye).normalize().scale(1.6)) : pulled;
         } else {
            return desired;
         }
      } else {
         return desired;
      }
   }

   private static Vec3 keepAboveFloor(Minecraft mc, Vec3 pos) {
      if (mc.level != null && mc.player != null) {
         double minY = mc.player.getY() + 1.35;
         double y = Math.max(pos.y, minY);

         for (int i = 0; i < 6; i++) {
            BlockPos bp = BlockPos.containing(pos.x, y, pos.z);
            if (mc.level.getBlockState(bp).getCollisionShape(mc.level, bp).isEmpty()) {
               break;
            }

            y = bp.getY() + 1.35;
         }

         return new Vec3(pos.x, y, pos.z);
      } else {
         return pos;
      }
   }

   private static long[] computeWordTimes(String[] words, long lineStart, long lineDuration) {
      int[] syllables = new int[words.length];
      int total = 0;

      for (int i = 0; i < words.length; i++) {
         syllables[i] = countSyllables(words[i]);
         total += syllables[i];
      }

      double msPerSyllable = Math.min(lineDuration * 0.85 / Math.max(1, total), 260.0);
      long[] times = new long[words.length];
      int acc = 0;

      for (int i = 0; i < words.length; i++) {
         times[i] = lineStart - 60L + Math.round(acc * msPerSyllable);
         acc += syllables[i];
      }

      return times;
   }

   private static int countSyllables(String word) {
      String w = word.toLowerCase(Locale.ROOT);
      int groups = 0;
      int letters = 0;
      boolean prevVowel = false;

      for (int i = 0; i < w.length(); i++) {
         char c = w.charAt(i);
         if (Character.isLetter(c)) {
            letters++;
         }

         boolean vowel = "aeiouyàáâäãåèéêëìíîïòóôöõùúûüæœ".indexOf(c) >= 0;
         if (vowel && !prevVowel) {
            groups++;
         }

         prevVowel = vowel;
      }

      if (groups > 1 && w.endsWith("e") && !w.endsWith("le")) {
         groups--;
      }

      return groups == 0 ? Math.max(1, letters / 3) : groups;
   }

   private static final class FlowChunk {
      final String text;
      final int chunkIndex;
      final Vec3 worldPos;
      final Vec3 playerAnchor;
      final float yaw;
      final float yawTilt;
      final float pitchTilt;
      final float rollTilt;
      final float size;
      final float halfW;
      final float halfH;
      final long bornAt;
      long goneAt = 0L;

      FlowChunk(
         String text,
         int chunkIndex,
         Vec3 worldPos,
         Vec3 playerAnchor,
         float yaw,
         float yawTilt,
         float pitchTilt,
         float rollTilt,
         float size,
         float halfW,
         float halfH,
         long bornAt
      ) {
         this.text = text;
         this.chunkIndex = chunkIndex;
         this.worldPos = worldPos;
         this.playerAnchor = playerAnchor;
         this.yaw = yaw;
         this.yawTilt = yawTilt;
         this.pitchTilt = pitchTilt;
         this.rollTilt = rollTilt;
         this.size = size;
         this.halfW = halfW;
         this.halfH = halfH;
         this.bornAt = bornAt;
      }
   }

   public record WordSlot(float cx, float cy, float z, float scale, float rotDeg) {
   }

   private static final class WorldLyricPiece {
      final String[] words;
      final long[] wordTimes;
      final Vec3 worldPos;
      final Vec3 playerAnchor;
      final float yaw;
      final float pitch;
      final long spawnedAt;
      long fadeAt;
      final long windowMs;
      final long seed;
      String[] flowChunkTexts;
      long[] flowChunkTimes;
      int nextFlowChunk = 0;

      WorldLyricPiece(
         String[] words, long[] wordTimes, Vec3 worldPos, Vec3 playerAnchor, float yaw, float pitch, long spawnedAt, long fadeAt, long windowMs, long seed
      ) {
         this.words = words;
         this.wordTimes = wordTimes;
         this.worldPos = worldPos;
         this.playerAnchor = playerAnchor;
         this.yaw = yaw;
         this.pitch = pitch;
         this.spawnedAt = spawnedAt;
         this.fadeAt = fadeAt;
         this.windowMs = windowMs;
         this.seed = seed;
      }
   }
}
