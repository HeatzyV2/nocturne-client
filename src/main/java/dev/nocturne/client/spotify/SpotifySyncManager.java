package dev.nocturne.client.spotify;

import com.sun.jna.Platform;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.spotify.engine.AlbumArt;
import dev.nocturne.client.spotify.engine.Lyrics;
import dev.nocturne.client.spotify.engine.LyricsQuery;
import dev.nocturne.client.spotify.engine.LyricsService;
import dev.nocturne.client.spotify.engine.MediaSession;
import dev.nocturne.client.spotify.engine.NowPlaying;
import dev.nocturne.client.spotify.engine.PlayerSource;
import dev.nocturne.client.spotify.engine.SpotifyWindow;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads what Spotify is playing through the system media session (Windows, macOS, Linux), falling back to the
 * Spotify window title on Windows. Publishes a {@link NowPlaying} for the HUD card (album art, timeline, synced
 * lyrics, transport) and a {@link WindowsSpotifyReader.Snapshot} for the 3D world lyrics and sky renderers.
 */
public final class SpotifySyncManager {
   private static final Logger LOGGER = LoggerFactory.getLogger("Nocturne");
   private static final SpotifySyncManager INSTANCE = new SpotifySyncManager();
   private static final long POLL_MS = 400L;
   private static final long WINDOW_POLL_MS = 1000L;
   private static final long KEY_COOLDOWN_MS = 200L;
   private final SpotifyLyricsManager lyricsManager = new SpotifyLyricsManager();
   private final LyricsService lyricsService = new LyricsService();
   private final Object publishLock = new Object();
   private volatile WindowsSpotifyReader.Snapshot latestSnapshot;
   private volatile NowPlaying nowPlaying = NowPlaying.WAITING;
   private volatile LyricsQuery lyricsQuery;
   private volatile boolean started = false;
   private ScheduledThreadPoolExecutor executor;
   private PlayerSource media;
   private boolean mediaFailed;
   private SpotifyWindow window;
   private boolean windowFailed;
   private long nextWindowReadAt;
   private AlbumArt art;
   private int artVersion;
   private boolean artDecoded;
   private LyricsQuery candidate;
   private int candidatePolls;
   private int sessionFailures;
   private long lastKeyAt;

   private SpotifySyncManager() {
   }

   public static SpotifySyncManager getInstance() {
      return INSTANCE;
   }

   public synchronized void start() {
      if (!this.started && PlayerSource.supported()) {
         this.started = true;
         this.executor = new ScheduledThreadPoolExecutor(1, runnable -> {
            Thread thread = new Thread(runnable, "Nocturne-Spotify");
            thread.setDaemon(true);
            return thread;
         });
         this.executor.setRemoveOnCancelPolicy(true);
         this.executor.scheduleWithFixedDelay(this::poll, 0L, POLL_MS, TimeUnit.MILLISECONDS);
      } else if (!PlayerSource.supported()) {
         this.nowPlaying = NowPlaying.UNSUPPORTED;
      }
   }

   private void poll() {
      try {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!cfg.isSpotifyHudEnabled()) {
            this.publish(NowPlaying.WAITING);
            return;
         }

         NowPlaying next = this.readSession();
         if (next == null) {
            if (this.sessionFailures > 0 && this.sessionFailures <= 2 && this.nowPlaying.source() == NowPlaying.Source.SESSION) {
               return;
            }

            long now = System.currentTimeMillis();
            if (this.nowPlaying.source() != NowPlaying.Source.SESSION && now < this.nextWindowReadAt) {
               return;
            }

            this.nextWindowReadAt = now + WINDOW_POLL_MS;
            next = this.readWindow();
         }

         if (next != null) {
            this.publish(next);
         }
      } catch (LinkageError | RuntimeException e) {
         LOGGER.debug("[Nocturne] Spotify poll failed", e);
      }
   }

   private void publish(NowPlaying next) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      WindowsSpotifyReader.Snapshot snap = null;
      if (next.hasTrack() && next.active()) {
         long now = System.currentTimeMillis();
         snap = new WindowsSpotifyReader.Snapshot(next.title(), next.artist(), next.album(), next.positionAt(now), next.durationMs(), next.playing(), now);
      }

      synchronized (this.publishLock) {
         this.nowPlaying = next;
         this.latestSnapshot = snap;
      }

      if (snap != null) {
         if (next.art() == null) {
            SpotifyAlbumArtManager.getInstance().fetchForTrack(snap.title(), snap.artist());
         }

         if (cfg.isSpotifyWorldLyricsEnabled()) {
            this.lyricsManager.fetchForTrack(snap.title(), snap.artist(), snap.durationMs());
         }

         this.updateLyricsQuery(next);
      } else {
         SpotifyAlbumArtManager.getInstance().clear();
         this.lyricsManager.clear();
         this.candidate = null;
         this.candidatePolls = 0;
         this.lyricsQuery = null;
      }
   }

   private void updateLyricsQuery(NowPlaying now) {
      if (!now.lyricsEligible()) {
         this.lyricsQuery = null;
         return;
      }

      LyricsQuery query = new LyricsQuery(now.title(), now.artist(), now.album(), 0).withDurationMillis(now.durationMs());
      if (query.equals(this.candidate)) {
         this.candidatePolls++;
      } else {
         this.candidate = query;
         this.candidatePolls = 1;
      }

      if (this.candidatePolls >= 2) {
         this.lyricsQuery = this.candidate;
      }
   }

   private NowPlaying readSession() {
      if (this.mediaFailed) {
         return null;
      }

      if (this.media == null) {
         try {
            this.media = PlayerSource.spotify();
         } catch (LinkageError e) {
            LOGGER.warn("[Nocturne] Spotify media session unavailable ({})", e.toString());
            this.mediaFailed = true;
            return null;
         }
      }

      if (this.media.isUnsupported()) {
         return null;
      }

      MediaSession.Snapshot snapshot = this.media.poll();
      if (snapshot != null) {
         this.sessionFailures = 0;
         return NowPlaying.fromSession(snapshot, this.artFor(snapshot), this.nowPlaying);
      }

      String error = this.media.lastError();
      this.sessionFailures = error != null && !this.media.isUnsupported() ? this.sessionFailures + 1 : 0;
      return null;
   }

   private AlbumArt artFor(MediaSession.Snapshot snapshot) {
      if (!this.artDecoded || snapshot.thumbnailVersion() != this.artVersion) {
         this.artDecoded = true;
         this.artVersion = snapshot.thumbnailVersion();
         this.art = null;
         if (snapshot.hasThumbnail()) {
            try {
               this.art = AlbumArt.decode(snapshot.thumbnail(), 256);
            } catch (RuntimeException | LinkageError e) {
               LOGGER.debug("[Nocturne] Spotify album art could not be decoded", e);
            }
         }
      }

      return this.art;
   }

   private NowPlaying readWindow() {
      if (!Platform.isWindows()) {
         return this.media != null && !this.mediaFailed && !this.media.isUnsupported() ? NowPlaying.NOT_RUNNING : NowPlaying.UNSUPPORTED;
      }

      if (!this.windowFailed && this.window == null) {
         try {
            this.window = new SpotifyWindow();
         } catch (LinkageError e) {
            this.windowFailed = true;
         }
      }

      if (this.window != null) {
         try {
            return NowPlaying.fromWindowTitle(this.window.readTitle(), this.nowPlaying);
         } catch (LinkageError e) {
            this.window = null;
            this.windowFailed = true;
         }
      }

      return NowPlaying.NOT_RUNNING;
   }

   /** Sends a transport command (play/pause, next, previous) to Spotify. */
   public void press(SpotifyWindow.MediaKey key) {
      long now = System.currentTimeMillis();
      ScheduledThreadPoolExecutor running = this.executor;
      if (running == null || now - this.lastKeyAt < KEY_COOLDOWN_MS) {
         return;
      }

      this.lastKeyAt = now;

      try {
         running.execute(() -> this.control(key));
         running.schedule(this::poll, 250L, TimeUnit.MILLISECONDS);
         if (key == SpotifyWindow.MediaKey.PLAY_PAUSE) {
            synchronized (this.publishLock) {
               this.nowPlaying = this.nowPlaying.toggled();
            }
         }
      } catch (RejectedExecutionException ignored) {
      }
   }

   private void control(SpotifyWindow.MediaKey key) {
      if (this.media != null && this.nowPlaying.source() == NowPlaying.Source.SESSION) {
         boolean accepted = switch (key) {
            case PLAY_PAUSE -> this.media.togglePlayPause();
            case NEXT -> this.media.skipNext();
            case PREVIOUS -> this.media.skipPrevious();
         };
         if (accepted || this.media.lastError() == null) {
            return;
         }
      }

      if (Platform.isWindows()) {
         try {
            SpotifyWindow.tap(key);
         } catch (RuntimeException | LinkageError e) {
            LOGGER.debug("[Nocturne] Spotify media key failed", e);
         }
      }
   }

   public NowPlaying getNowPlaying() {
      return this.nowPlaying;
   }

   /** Synced lyrics for the given track, or null while unknown / disabled. */
   public Lyrics lyricsFor(NowPlaying now) {
      LyricsQuery query = this.lyricsQuery;
      if (query == null || now == null || !now.lyricsEligible()) {
         return null;
      }

      if (!query.title().equals(now.title()) || !query.artist().equals(now.artist())) {
         return null;
      }

      this.lyricsService.setOnline(true);
      return this.lyricsService.lookup(query);
   }

   public WindowsSpotifyReader.Snapshot getSnapshot() {
      return this.latestSnapshot;
   }

   public boolean isConnected() {
      return this.latestSnapshot != null;
   }

   public SpotifyLyricsManager getLyricsManager() {
      return this.lyricsManager;
   }

   public void tickClient() {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isSpotifyHudEnabled() && cfg.isSpotifyWorldLyricsEnabled()) {
         WindowsSpotifyReader.Snapshot snap = this.latestSnapshot;
         if (snap != null && snap.playing()) {
            long posMs = snap.positionNow();
            SpotifyLyricsManager.LyricLine active = this.lyricsManager.getActiveLine(posMs);
            if (active == null && cfg.isSpotifyLyricsMusicNotes()) {
               long bucket = posMs / 4000L * 4000L;
               active = new SpotifyLyricsManager.LyricLine(bucket, bucket + 4000L, "♪   ♫   ♪");
            }

            WorldLyricsRenderer.getInstance().updateCurrentLine(active, posMs);
         } else {
            WorldLyricsRenderer.getInstance().updateCurrentLine(null, 0L);
         }
      } else {
         WorldLyricsRenderer.getInstance().clear();
      }
   }
}
