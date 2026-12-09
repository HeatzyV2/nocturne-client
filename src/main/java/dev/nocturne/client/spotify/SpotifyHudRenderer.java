package dev.nocturne.client.spotify;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.spotify.engine.AlbumArt;
import dev.nocturne.client.spotify.engine.DisplayText;
import dev.nocturne.client.spotify.engine.Lyrics;
import dev.nocturne.client.spotify.engine.NowPlaying;
import dev.nocturne.client.spotify.engine.PlaybackClock;
import dev.nocturne.client.spotify.engine.SpotifyWindow;
import dev.nocturne.client.spotify.engine.SyncedLyrics;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import main.walksy.lib.core.gui.WLScreen;
import main.walksy.lib.core.gui.WalksyLibPanelScreen;
import main.walksy.lib.core.gui.style.Theme;
import main.walksy.lib.core.gui.widget.ResetButton;
import main.walksy.lib.core.render.WLGraphics2D;
import main.walksy.lib.core.render.WLRenderSystem;
import main.walksy.lib.core.render.font.Fonts;
import main.walksy.lib.core.render.font.msdf.MsdfFont;
import main.walksy.lib.core.render.glass.api.GlassStyle;
import main.walksy.lib.core.utils.ColorUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * Now-playing card: album art with a halo, live equalizer, scrolling title/artist, clickable transport
 * (while the chat is open), a glowing progress bar and synced karaoke lyrics.
 */
public final class SpotifyHudRenderer {
   public static final float MIN_SCALE = 0.4F;
   public static final float MAX_SCALE = 1.5F;
   private static final float BASE_WIDTH = 176.0F;
   private static final float PAD = 7.0F;
   private static final float ART = 34.0F;
   private static final float TITLE_PX = 7.6F;
   private static final float ARTIST_PX = 6.0F;
   private static final float TIME_PX = 5.0F;
   private static final float LYRIC_PX = 6.6F;
   private static final float LYRIC_GAP = 3.6F;
   private static final float CORNER = 8.0F;
   private static final int SURFACE = 0x0B0E1A;
   private static final Identifier SESSION_ART_ID = Identifier.fromNamespaceAndPath("nocturne", "spotify/session_art");
   private static final NowPlaying SAMPLE = new NowPlaying(
      NowPlaying.Status.PLAYING, "Moonlight Drive", "Nocturne", "Night Shift", NowPlaying.Source.SESSION, 203000L, 71000L, 0L, 1.0, null
   );
   private static final String[] SAMPLE_LINES = new String[]{
      "Under neon skies we drift away", "Every star is calling out your name", "Hold the night until the morning comes", "We were never meant to fade"
   };
   private static final SpotifyWindow.MediaKey[] BUTTON_KEYS = new SpotifyWindow.MediaKey[]{
      SpotifyWindow.MediaKey.PREVIOUS, SpotifyWindow.MediaKey.PLAY_PAUSE, SpotifyWindow.MediaKey.NEXT
   };
   private static final PlaybackClock CLOCK = new PlaybackClock();
   private static final float[] BUTTONS = new float[12];
   private static boolean buttonsLive;
   private static float lastW = BASE_WIDTH;
   private static float lastH = 56.0F;
   private static boolean wasVisible;
   private static long popupStartNanos;
   private static String lastTrackKey = "";
   private static long swapStartNanos;
   private static AlbumArt uploadedArt;
   private static boolean artReady;
   private static int lyricIndex = -1;
   private static long lyricChangeNanos;
   private static float lyricBlockH;
   private static long lastFrameNanos;

   private SpotifyHudRenderer() {
   }

   public static SpotifyHudRenderer.HudBounds computeBounds(int screenW, int screenH) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      float scale = Mth.clamp(cfg.getSpotifyHudScale(), MIN_SCALE, MAX_SCALE);
      float w = lastW * scale / Math.max(0.01F, lastScale);
      float h = lastH * scale / Math.max(0.01F, lastScale);
      float x;
      float y;
      if (cfg.hasCustomSpotifyHudPos()) {
         x = cfg.getSpotifyHudNormX() * Math.max(1.0F, screenW - w);
         y = cfg.getSpotifyHudNormY() * Math.max(1.0F, screenH - h);
      } else {
         switch (cfg.getSpotifyHudPosition()) {
            case TOP_RIGHT:
               x = screenW - 10.0F - w;
               y = 10.0F;
               break;
            case BOTTOM_LEFT:
               x = 10.0F;
               y = screenH - 10.0F - h;
               break;
            case BOTTOM_RIGHT:
               x = screenW - 10.0F - w;
               y = screenH - 10.0F - h;
               break;
            default:
               x = 10.0F;
               y = 10.0F;
         }
      }

      x = Mth.clamp(x, 0.0F, Math.max(0.0F, screenW - w));
      y = Mth.clamp(y, 0.0F, Math.max(0.0F, screenH - h));
      return new SpotifyHudRenderer.HudBounds(x, y, w, h, scale);
   }

   private static float lastScale = 1.0F;

   /** Index of the transport button under the point (0 previous, 1 play/pause, 2 next), or -1. */
   public static int buttonAt(double mx, double my) {
      if (!buttonsLive) {
         return -1;
      }

      for (int i = 0; i < 3; i++) {
         if (mx >= BUTTONS[i * 4] && mx <= BUTTONS[i * 4 + 2] && my >= BUTTONS[i * 4 + 1] && my <= BUTTONS[i * 4 + 3]) {
            return i;
         }
      }

      return -1;
   }

   public static void pressButton(int index) {
      if (index >= 0 && index < BUTTON_KEYS.length) {
         SpotifySyncManager.getInstance().press(BUTTON_KEYS[index]);
      }
   }

   /** Whether the card is drawn right now (used by the chat HUD editor). */
   public static boolean isShowing() {
      return wasVisible;
   }

   public static void render(WLGraphics2D graphics, boolean editorPreview) {
      Minecraft client = Minecraft.getInstance();
      buttonsLive = false;
      if (client == null || client.options.hideGui && !editorPreview || client.player == null && !editorPreview) {
         wasVisible = false;
         return;
      }

      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (!cfg.isSpotifyHudEnabled() || !cfg.isSpotifyShowHudCard()) {
         wasVisible = false;
         return;
      }

      NowPlaying live = SpotifySyncManager.getInstance().getNowPlaying();
      boolean hasLive = live != null && live.hasTrack() && live.active();
      if (!hasLive && !editorPreview) {
         wasVisible = false;
         return;
      }

      NowPlaying track = hasLive ? live : SAMPLE;
      boolean sample = !hasLive;
      long nowNanos = System.nanoTime();
      float dt = lastFrameNanos == 0L ? 0.016F : Mth.clamp((nowNanos - lastFrameNanos) / 1.0E9F, 0.0F, 0.1F);
      lastFrameNanos = nowNanos;
      if (!wasVisible) {
         wasVisible = true;
         popupStartNanos = editorPreview ? nowNanos - 1000000000L : nowNanos;
      }

      if (Fonts.SFPRO_DISPLAY == null) {
         Fonts.load();
         Fonts.warm(WLScreen.uiScaleFactor());
      }

      WalksyLibPanelScreen.THEME = Theme.DARK;
      String trackKey = track.title() + "|" + track.artist();
      if (!trackKey.equals(lastTrackKey)) {
         if (!lastTrackKey.isEmpty()) {
            swapStartNanos = nowNanos;
         }

         lastTrackKey = trackKey;
         lyricIndex = -1;
      }

      long nowMs = System.currentTimeMillis();
      long position;
      if (sample) {
         position = (SAMPLE.positionMs() + nowMs % 60000L) % SAMPLE.durationMs();
      } else {
         CLOCK.update(track, nowMs);
         position = CLOCK.positionAt(nowMs);
      }

      boolean timeline = track.hasTimeline();
      boolean playing = track.playing();
      float s = Mth.clamp(cfg.getSpotifyHudScale(), MIN_SCALE, MAX_SCALE);
      int accent = cfg.getAccent().getArgb();
      int accentDeep = cfg.getAccent().getDeepArgb();
      float popP = Mth.clamp((nowNanos - popupStartNanos) / 3.6E8F, 0.0F, 1.0F);
      float popAlpha = easeOutCubic(popP);
      float popSlide = (1.0F - popAlpha) * 10.0F * s;
      float swapP = Mth.clamp((nowNanos - swapStartNanos) / 4.2E8F, 0.0F, 1.0F);
      float swapEase = easeOutCubic(swapP);
      float swapShift = (1.0F - swapEase) * 8.0F * s;
      float a = Mth.clamp(popAlpha * (0.2F + 0.8F * swapEase), 0.02F, 1.0F);
      // ---- layout: art | title / artist | transport, then a timeline row, then optional lyrics ----
      float pad = PAD * s;
      float artSize = ART * s;
      float titlePx = TITLE_PX * s;
      float artistPx = ARTIST_PX * s;
      String title = DisplayText.fold(track.title());
      String artist = DisplayText.fold(track.artist());
      boolean progressBar = cfg.isSpotifyShowProgressBar() && timeline;
      float timelineH = progressBar ? 9.0F * s : 0.0F;
      float w = BASE_WIDTH * s;
      float header = artSize;
      // lyrics
      Lyrics lyrics = null;
      String lyricStatus = null;
      SyncedLyrics synced = null;
      int lines = cfg.getSpotifyHudLyricLines();
      if (cfg.isSpotifyHudLyrics() && timeline) {
         if (!sample) {
            lyrics = SpotifySyncManager.getInstance().lyricsFor(track);
            if (lyrics != null) {
               switch (lyrics.status()) {
                  case SYNCED:
                     synced = lyrics.synced();
                     break;
                  case LOADING:
                     lyricStatus = "Recherche des paroles…";
                     break;
                  default:
                     lyricStatus = null;
               }
            }
         }
      }

      boolean showLyricBlock = cfg.isSpotifyHudLyrics() && timeline && (sample || synced != null || lyricStatus != null);
      float lyricStep = (LYRIC_PX + LYRIC_GAP) * s;
      float targetBlock = !showLyricBlock ? 0.0F : (lyricStatus != null && synced == null ? 7.0F * s + LYRIC_PX * s : 7.0F * s + lines * lyricStep - LYRIC_GAP * s);
      lyricBlockH = lyricBlockH + (targetBlock - lyricBlockH) * (1.0F - (float)Math.exp(-12.0F * dt));
      if (Math.abs(lyricBlockH - targetBlock) < 0.3F) {
         lyricBlockH = targetBlock;
      }

      float h = Math.round(pad * 2.0F + header + timelineH + lyricBlockH);
      lastW = w;
      lastH = h;
      lastScale = s;
      int screenW = client.getWindow().getGuiScaledWidth();
      int screenH = client.getWindow().getGuiScaledHeight();
      SpotifyHudRenderer.HudBounds b = computeBounds(screenW, screenH);
      float x = Math.round(b.x());
      float y = Math.round(b.y() + popSlide);
      // ---- card ----
      WLRenderSystem.glassUniforms().requestGlassPass(graphics);
      GlassStyle shell = new GlassStyle()
         .layer(0)
         .blurRadius(10)
         .tint(SURFACE, 0.82F * popAlpha)
         .refractionStrength(0.0F)
         .refractionThickness(0.0F)
         .refractionFactor(1.0F)
         .fresnelFactor(0.0F)
         .glareFactor(0.0F)
         .brightEdge(0.0F)
         .edgeDarken(0, 0.0F)
         .innerShadow(0.0F)
         .rimLight(0x8FD8FF, 0.04F)
         .outline(0.8F, 0xA9C8FF, (editorPreview ? 0.28F : 0.12F) * popAlpha)
         .shadow(10.0F, 1.0F, 0.0F, 3.0F)
         .shadowColor(0x02030A, 0.45F * popAlpha)
         .scaled(s);
      float radius = CORNER * s;
      graphics.glass().dimensions(x, y, w, h).cornerRadius(radius).style(shell).extract();
      final long pos = position;
      final SyncedLyrics syncedF = synced;
      final String lyricStatusF = lyricStatus;
      final float hF = h;
      ResetButton.lift(false, () -> {
         float left = x + pad;
         float top = y + pad;
         // album art, with a soft pulse of the accent behind it while playing
         float beat = playing ? 0.55F + 0.45F * (0.5F + 0.5F * (float)Math.sin(nowNanos / 2.6E8)) : 0.2F;
         graphics.radialGlow(left + artSize * 0.5F, top + artSize * 0.5F, artSize * 0.8F, ColorUtils.withAlpha(accent, 0.2F * beat * a));
         drawArt(graphics, track, sample, left, top, artSize, s, a, playing, accent);
         // transport, top right
         float clusterW = drawTransport(graphics, x + w - pad, top + titlePx * 0.62F, s, a, accent, track.playing());
         float tx = left + artSize + 7.0F * s + swapShift;
         float column = x + w - pad - clusterW - 5.0F * s - tx;
         MsdfFont bold = Fonts.SFPRO_DISPLAY_BOLD;
         MsdfFont reg = Fonts.SFPRO_DISPLAY;
         float rowY = top + 1.0F * s;
         marquee(graphics, bold, title, tx, rowY, column, titlePx, ColorUtils.withAlpha(0xFFF4F6FF, a), playing || editorPreview, s);
         rowY += titlePx + 3.0F * s;
         float fullColumn = x + w - pad - tx;
         marquee(graphics, reg, artist.isEmpty() ? "Spotify" : artist, tx, rowY, fullColumn, artistPx, ColorUtils.withAlpha(0xFF9AA3BC, a), playing || editorPreview, s);
         // state line: tiny equalizer + label, under the artist
         float stateY = top + artSize - 5.6F * s;
         drawEqualizer(graphics, tx, stateY, 5.0F * s, playing, s, a, accent);
         Fonts.SFPRO_DISPLAY_MEDIUM.extract(
            graphics, playing ? "EN LECTURE" : "EN PAUSE", tx + 7.5F * s, stateY - 0.4F * s, 4.6F * s, ColorUtils.withAlpha(playing ? accent : 0xFF8C93A8, 0.9F * a)
         );
         if (progressBar) {
            drawTimeline(graphics, x + pad, top + artSize + 5.0F * s, w - pad * 2.0F, track, pos, playing, s, a, accent, accentDeep);
         }

         if (lyricBlockH > 0.5F) {
            float blockTop = top + artSize + timelineH + 7.0F * s;
            float blockBottom = y + hF - pad * 0.6F;
            drawLyrics(graphics, x + pad, blockTop, w - pad * 2.0F, blockBottom, syncedF, sample, lyricStatusF, pos, lines, s, a, accent);
         }
      });
   }

   private static void drawArt(WLGraphics2D graphics, NowPlaying track, boolean sample, float x, float y, float size, float s, float a, boolean playing, int accent) {
      float r = 5.0F * s;
      Identifier texture = null;
      if (!sample) {
         if (track.art() != null) {
            texture = sessionArt(track.art());
         } else {
            releaseArt();
            texture = SpotifyAlbumArtManager.getInstance().getCoverTextureId();
         }
      }

      int rim = ColorUtils.withAlpha(0xFFFFFFFF, 0.16F * a);
      graphics.fillRoundedGradient(x - 0.8F, y - 0.8F, x + size + 0.8F, y + size + 0.8F, rim, rim, rim, rim, r + 0.8F);
      if (texture != null) {
         int texSize = texture == SESSION_ART_ID && uploadedArt != null ? uploadedArt.size() : 128;
         graphics.blitRounded(texture, x, y, 0.0F, 0.0F, size, size, texSize, texSize, texSize, texSize, ColorUtils.withAlpha(-1, a), r);
      } else {
         int c1 = ColorUtils.withAlpha(0xFF1A2140, a);
         int c2 = ColorUtils.withAlpha(0xFF0B0E1A, a);
         graphics.fillRoundedGradient(x, y, x + size, y + size, c1, c1, c2, c2, r);
         float bar = Math.max(2.0F, size * 0.08F);
         float gap = bar * 0.8F;
         float base = y + size * 0.66F;
         float l = x + (size - bar * 3.0F - gap * 2.0F) * 0.5F;
         float[] heights = new float[]{0.2F, 0.34F, 0.26F};
         long now = System.currentTimeMillis();

         for (int i = 0; i < 3; i++) {
            float wave = playing ? 0.6F + 0.4F * (float)Math.sin(now / 160.0 + i * 1.9) : 0.6F;
            float bh = size * heights[i] * wave;
            float bx = l + i * (bar + gap);
            int col = ColorUtils.withAlpha(accent, 0.75F * a);
            graphics.fillRoundedGradient(bx, base - bh, bx + bar, base, col, col, col, col, bar * 0.5F);
         }
      }
   }

   private static Identifier sessionArt(AlbumArt art) {
      if (art == uploadedArt && artReady) {
         return SESSION_ART_ID;
      }

      try {
         int size = art.size();
         ByteBuffer buffer = ByteBuffer.allocate(art.byteSize()).order(ByteOrder.BIG_ENDIAN);
         art.copyTo(buffer);
         buffer.flip();
         NativeImage image = new NativeImage(size, size, true);

         for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
               int r = buffer.get() & 0xFF;
               int g = buffer.get() & 0xFF;
               int bl = buffer.get() & 0xFF;
               int al = buffer.get() & 0xFF;
               image.setPixel(px, py, al << 24 | r << 16 | g << 8 | bl);
            }
         }

         TextureManager tm = Minecraft.getInstance().getTextureManager();
         releaseArt();
         tm.register(SESSION_ART_ID, new DynamicTexture(SESSION_ART_ID::toString, image));
         uploadedArt = art;
         artReady = true;
         return SESSION_ART_ID;
      } catch (Throwable t) {
         uploadedArt = art;
         artReady = false;
         return null;
      }
   }

   private static void releaseArt() {
      if (artReady) {
         try {
            Minecraft.getInstance().getTextureManager().release(SESSION_ART_ID);
         } catch (Throwable ignored) {
         }
      }

      artReady = false;
      uploadedArt = null;
   }

   private static void drawEqualizer(WLGraphics2D graphics, float left, float top, float size, boolean playing, float s, float a, int accent) {
      float bar = Math.max(1.2F, size * 0.22F);
      float gap = Math.max(0.8F, bar * 0.5F);
      float base = top + size * 0.86F;
      float time = (float)(System.nanoTime() / 1.0E9);
      float[] phase = new float[]{0.0F, 1.7F, 3.1F};
      int color = ColorUtils.withAlpha(playing ? accent : 0xFF8C93A8, a);

      for (int i = 0; i < 3; i++) {
         float wobble = playing ? 0.5F + 0.5F * (float)Math.sin(time * (5.2F + i * 1.3F) + phase[i]) : 0.0F;
         float height = size * (0.3F + 0.6F * wobble);
         float bx = left + i * (bar + gap);
         graphics.fillRoundedGradient(bx, base - height, bx + bar, base, color, color, color, color, bar * 0.5F);
      }
   }

   /** Draws previous / play-pause / next ending at {@code right}, centred on {@code centerY}; returns the cluster width. */
   private static float drawTransport(WLGraphics2D graphics, float right, float centerY, float s, float a, int accent, boolean playing) {
      Minecraft mc = Minecraft.getInstance();
      boolean chat = mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen;
      float skip = 4.6F * s;
      float play = 5.8F * s;
      float spacing = 6.0F * s;
      float cluster = skip * 2.0F + play + spacing * 2.0F;
      float left = right - cluster;
      double mx = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / Math.max(1, mc.getWindow().getScreenWidth());
      double my = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / Math.max(1, mc.getWindow().getScreenHeight());
      float[] lefts = new float[]{left, left + skip + spacing, left + skip + play + spacing * 2.0F};
      float[] sizes = new float[]{skip, play, skip};
      float reach = 2.6F * s;

      for (int i = 0; i < 3; i++) {
         float l = lefts[i] - reach;
         float r = lefts[i] + sizes[i] + reach;
         float t = centerY - sizes[i] * 0.5F - reach;
         float bt = centerY + sizes[i] * 0.5F + reach;
         BUTTONS[i * 4] = l;
         BUTTONS[i * 4 + 1] = t;
         BUTTONS[i * 4 + 2] = r;
         BUTTONS[i * 4 + 3] = bt;
         boolean hovered = chat && mx >= l && mx <= r && my >= t && my <= bt;
         if (i == 1) {
            int disc = ColorUtils.withAlpha(hovered ? accent : 0xFFFFFFFF, (hovered ? 0.3F : 0.1F) * a);
            float cr = play * 0.5F + reach;
            float cx = lefts[i] + play * 0.5F;
            graphics.fillRoundedGradient(cx - cr, centerY - cr, cx + cr, centerY + cr, disc, disc, disc, disc, cr);
         } else if (hovered) {
            int hc = ColorUtils.withAlpha(accent, 0.22F * a);
            graphics.fillRoundedGradient(l, t, r, bt, hc, hc, hc, hc, (r - l) * 0.5F);
         }

         int color = ColorUtils.withAlpha(hovered ? accent : (i == 1 ? 0xFFF4F6FF : 0xFFAEB6CC), a);
         if (i == 1) {
            drawPlayPause(graphics, lefts[i], centerY, play, playing, color, s);
         } else {
            drawSkip(graphics, lefts[i], centerY, skip, i == 2, color, s);
         }
      }

      buttonsLive = chat;
      return cluster;
   }

   /** Elapsed time, progress bar and remaining time on one thin row. */
   private static void drawTimeline(
      WLGraphics2D graphics, float left, float top, float width, NowPlaying track, long pos, boolean playing, float s, float a, int accent, int deep
   ) {
      float timePx = TIME_PX * s;
      String elapsed = formatTime(pos);
      String remaining = "-" + formatTime(Math.max(0L, track.durationMs() - pos));
      float ew = Fonts.SFPRO_DISPLAY.width(elapsed, timePx);
      float rw = Fonts.SFPRO_DISPLAY.width(remaining, timePx);
      int tc = ColorUtils.withAlpha(0xFF8C93A8, a);
      float cy = top + timePx * 0.5F;
      Fonts.SFPRO_DISPLAY.extract(graphics, elapsed, left, top, timePx, tc);
      Fonts.SFPRO_DISPLAY.extract(graphics, remaining, left + width - rw, top, timePx, tc);
      float gap = 4.0F * s;
      float barH = Math.max(1.0F, 2.0F * s);
      float bl = left + ew + gap;
      float bw = width - ew - rw - gap * 2.0F;
      if (bw > 4.0F) {
         drawProgress(graphics, bl, cy - barH * 0.5F + 0.6F * s, bw, barH, Mth.clamp((float)pos / Math.max(1L, track.durationMs()), 0.0F, 1.0F), playing, a, accent, deep, s);
      }
   }

   private static void triangle(WLGraphics2D graphics, float left, float top, float w, float h, boolean pointRight, int color) {
      int strips = Math.max(4, Math.round(h * 2.0F));
      float sh = h / strips;

      for (int i = 0; i < strips; i++) {
         float mid = (i + 0.5F) / strips;
         float extent = w * (1.0F - Math.abs(mid - 0.5F) * 2.0F);
         float sy = top + i * sh;
         if (pointRight) {
            graphics.fill(left, sy, left + extent, sy + sh, color, null);
         } else {
            graphics.fill(left + w - extent, sy, left + w, sy + sh, color, null);
         }
      }
   }

   private static void drawSkip(WLGraphics2D graphics, float left, float centerY, float size, boolean next, int color, float s) {
      float top = centerY - size * 0.5F;
      float bar = Math.max(1.0F, size * 0.2F);
      if (next) {
         triangle(graphics, left, top, size - bar, size, true, color);
         graphics.fill(left + size - bar, top, left + size, top + size, color, null);
      } else {
         graphics.fill(left, top, left + bar, top + size, color, null);
         triangle(graphics, left + bar, top, size - bar, size, false, color);
      }
   }

   private static void drawPlayPause(WLGraphics2D graphics, float left, float centerY, float size, boolean playing, int color, float s) {
      float top = centerY - size * 0.5F;
      if (playing) {
         float bar = Math.max(1.5F, size * 0.3F);
         float gap = Math.max(1.5F, size * 0.24F);
         float l = left + (size - bar * 2.0F - gap) * 0.5F;
         graphics.fillRoundedGradient(l, top, l + bar, top + size, color, color, color, color, 0.6F * s);
         graphics.fillRoundedGradient(l + bar + gap, top, l + bar * 2.0F + gap, top + size, color, color, color, color, 0.6F * s);
      } else {
         triangle(graphics, left + size * 0.1F, top, size * 0.86F, size, true, color);
      }
   }

   private static void drawProgress(WLGraphics2D graphics, float left, float top, float width, float height, float progress, boolean playing, float a, int accent, int deep, float s) {
      float r = height * 0.5F;
      int track = ColorUtils.withAlpha(0xFFFFFFFF, 0.13F * a);
      graphics.fillRoundedGradient(left, top, left + width, top + height, track, track, track, track, r);
      float fill = width * progress;
      if (fill >= 1.0F) {
         int c1 = ColorUtils.withAlpha(playing ? deep : 0xFF8C93A8, a);
         int c2 = ColorUtils.withAlpha(playing ? accent : 0xFF8C93A8, a);
         graphics.fillRoundedGradient(left, top, left + fill, top + height, c1, c2, c1, c2, r);
         float cy = top + height * 0.5F;
         float pulse = playing ? 0.5F + 0.5F * (float)Math.sin(System.nanoTime() / 2.2E8) : 0.0F;
         float head = height * (1.3F + 0.35F * pulse);
         if (playing) {
            graphics.radialGlow(left + fill, cy, head * 3.0F, ColorUtils.withAlpha(accent, 0.35F * a));
         }

         int hc = ColorUtils.withAlpha(playing ? 0xFFFFFFFF : accent, a);
         graphics.fillRoundedGradient(left + fill - head, cy - head, left + fill + head, cy + head, hc, hc, hc, hc, head);
      }
   }

   private static void drawLyrics(
      WLGraphics2D graphics, float left, float top, float width, float bottom, SyncedLyrics synced, boolean sample, String status, long pos, int lines, float s, float a, int accent
   ) {
      float px = LYRIC_PX * s;
      float step = (LYRIC_PX + LYRIC_GAP) * s;
      int sepA = ColorUtils.withAlpha(0xFFFFFFFF, 0.1F * a);
      int sepB = ColorUtils.withAlpha(0xFFFFFFFF, 0.0F);
      graphics.fillRoundedGradient(left, top - 4.5F * s, left + width, top - 4.5F * s + Math.max(0.5F, 0.6F * s), sepA, sepB, sepA, sepB, 0.0F);
      graphics.enableScissorWithin(left - 2.0F, top - 2.0F, left + width + 2.0F, Math.max(top, bottom));

      try {
         if (synced == null && !sample) {
            if (status != null) {
               Fonts.SFPRO_DISPLAY.extract(graphics, status, left, top, px * 0.9F, ColorUtils.withAlpha(0xFF8C93A8, a));
            }

            return;
         }

         int index;
         long lineStart;
         long lineEnd;
         String[] texts;
         if (sample) {
            long period = 4200L;
            index = (int)(pos / period);
            lineStart = index * period;
            lineEnd = lineStart + period;
            texts = new String[lines + 1];

            for (int i = -1; i < lines; i++) {
               int idx = Math.floorMod(index + i, SAMPLE_LINES.length);
               texts[i + 1] = SAMPLE_LINES[idx];
            }
         } else {
            index = synced.indexAt(pos + 200L);
            texts = new String[lines + 1];

            for (int i = -1; i < lines; i++) {
               int idx = index + i;
               texts[i + 1] = idx >= 0 && idx < synced.size() ? synced.line(idx).text().strip() : "";
               if (texts[i + 1].isEmpty() && idx >= 0 && idx < synced.size()) {
                  texts[i + 1] = "♪";
               }
            }

            if (index < 0) {
               texts[1] = synced.size() > 0 ? "♪" : "";
               lineStart = 0L;
               lineEnd = synced.size() > 0 ? synced.line(0).timeMs() : 1L;
            } else {
               lineStart = synced.line(index).timeMs();
               lineEnd = index + 1 < synced.size() ? synced.line(index + 1).timeMs() : lineStart + 4000L;
            }
         }

         if (index != lyricIndex) {
            lyricIndex = index;
            lyricChangeNanos = System.nanoTime();
         }

         float changeP = Mth.clamp((System.nanoTime() - lyricChangeNanos) / 3.2E8F, 0.0F, 1.0F);
         float ease = easeOutCubic(changeP);
         float slide = (1.0F - ease) * step;
         float fill = Mth.clamp((float)(pos + 200L - lineStart) / Math.max(1.0F, Math.min(lineEnd - lineStart, 6000.0F) * 0.85F), 0.0F, 1.0F);
         MsdfFont bold = Fonts.SFPRO_DISPLAY_BOLD;
         MsdfFont med = Fonts.SFPRO_DISPLAY_MEDIUM;

         for (int k = -1; k < lines; k++) {
            String text = texts[k + 1];
            if (text == null || text.isEmpty()) {
               continue;
            }

            float ly = top + k * step + slide;
            if (k == -1) {
               float fade = 1.0F - ease;
               if (fade > 0.01F) {
                  String shownPrev = fit(med, text, px, width);
                  med.extract(graphics, shownPrev, left + (width - med.width(shownPrev, px)) * 0.5F, ly, px, ColorUtils.withAlpha(0xFF8C93A8, a * fade * 0.6F));
               }
            } else if (k == 0) {
               String shown = fit(bold, text, px, width);
               float tw = bold.width(shown, px);
               float lx = left + (width - tw) * 0.5F;
               int dim = ColorUtils.withAlpha(0xFF6F7896, a);
               bold.extract(graphics, shown, lx, ly, px, dim);
               float litW = tw * fill;
               if (litW > 0.5F) {
                  graphics.enableScissorWithin(lx - 1.0F, ly - 2.0F, lx + litW, ly + px * 1.6F);

                  try {
                     bold.extract(graphics, shown, lx, ly, px, ColorUtils.withAlpha(0xFFF4F7FF, a));
                  } finally {
                     graphics.disableScissor();
                  }

                  graphics.radialGlow(lx + litW, ly + px * 0.5F, px * 1.4F, ColorUtils.withAlpha(accent, 0.18F * a));
               }
            } else {
               float fall = 1.0F - 0.25F * (k - 1);
               String shownNext = fit(med, text, px, width);
               med.extract(graphics, shownNext, left + (width - med.width(shownNext, px)) * 0.5F, ly, px, ColorUtils.withAlpha(0xFF9AA3BC, a * 0.75F * fall));
            }
         }
      } finally {
         graphics.disableScissor();
      }
   }

   private static void marquee(WLGraphics2D graphics, MsdfFont font, String text, float x, float y, float avail, float size, int color, boolean moving, float s) {
      float tw = font.width(text, size);
      if (tw <= avail || !moving) {
         font.extract(graphics, tw <= avail ? text : fit(font, text, size, avail), x, y, size, color);
         return;
      }

      float gap = 28.0F * s;
      float speed = 20.0F * s;
      float travel = tw + gap;
      float pause = 1.6F;
      float cycle = pause + travel / speed;
      float t = (float)(System.nanoTime() / 1.0E9 % cycle);
      float offset = t < pause ? 0.0F : (t - pause) * speed;
      graphics.enableScissorWithin(x, y - size * 0.4F, x + avail, y + size * 1.4F);

      try {
         font.extract(graphics, text, x - offset, y, size, color);
         font.extract(graphics, text, x - offset + travel, y, size, color);
      } finally {
         graphics.disableScissor();
      }
   }

   private static float easeOutCubic(float t) {
      float u = 1.0F - t;
      return 1.0F - u * u * u;
   }

   private static String fit(MsdfFont font, String text, float size, float maxW) {
      if (text == null || text.isEmpty()) {
         return "";
      }

      if (font.width(text, size) <= maxW) {
         return text;
      }

      String dots = "…";
      float dotsW = font.width(dots, size);
      int end = text.length();

      while (end > 1 && font.width(text.substring(0, end), size) + dotsW > maxW) {
         end--;
      }

      return text.substring(0, end).stripTrailing() + dots;
   }

   private static String formatTime(long ms) {
      long totalSec = Math.max(0L, ms / 1000L);
      long min = totalSec / 60L;
      long sec = totalSec % 60L;
      return min + ":" + (sec < 10L ? "0" : "") + sec;
   }

   public record HudBounds(float x, float y, float w, float h, float scale) {
      public boolean contains(double mx, double my) {
         return mx >= this.x && mx <= this.x + this.w && my >= this.y && my <= this.y + this.h;
      }
   }
}
