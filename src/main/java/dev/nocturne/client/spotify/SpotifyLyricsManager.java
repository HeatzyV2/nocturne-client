package dev.nocturne.client.spotify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.NocturneClientMod;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SpotifyLyricsManager {
   private static final String API_BASE = "https://lrclib.net/api/";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).build();
   private static final Pattern LRC_STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?\\]");
   private static final Pattern WORD_STAMP = Pattern.compile("<\\d{1,3}:\\d{2}(?:[.:]\\d{1,3})?>");
   private static final Pattern LRC_OFFSET = Pattern.compile("\\[offset:([+-]?\\d+)\\]", 2);
   private static final Map<String, List<SpotifyLyricsManager.LyricLine>> CACHE = Collections.synchronizedMap(
      new LinkedHashMap<String, List<SpotifyLyricsManager.LyricLine>>(64, 0.75F, true) {
         @Override
         protected boolean removeEldestEntry(Entry<String, List<SpotifyLyricsManager.LyricLine>> eldest) {
            return this.size() > 200;
         }
      }
   );
   private volatile List<SpotifyLyricsManager.LyricLine> currentLyrics = List.of();
   private volatile String currentTrackKey = "";
   private volatile int generation = 0;

   public void fetchForTrack(String trackName, String artistName, long durationMs) {
      if (trackName != null && !trackName.isBlank()) {
         String safeArtist = artistName != null ? artistName : "";
         String key = trackName + "\u0000" + safeArtist;
         if (!key.equals(this.currentTrackKey)) {
            this.currentTrackKey = key;
            this.currentLyrics = List.of();
            List<SpotifyLyricsManager.LyricLine> cached = CACHE.get(key);
            if (cached != null) {
               this.currentLyrics = cached;
            } else {
               int gen = ++this.generation;
               Thread worker = new Thread(() -> {
                  try {
                     List<SpotifyLyricsManager.LyricLine> found = lookup(trackName, safeArtist, durationMs);
                     CACHE.put(key, found);
                     if (gen == this.generation) {
                        this.currentLyrics = found;
                     }
                  } catch (Exception e) {
                     NocturneClientMod.LOGGER.debug("[Nocturne Spotify] Lyrics lookup failed for {}: {}", trackName, e.getMessage());
                  }
               }, "Nocturne-Lyrics");
               worker.setDaemon(true);
               worker.start();
            }
         }
      } else {
         this.currentTrackKey = "";
         this.currentLyrics = List.of();
      }
   }

   public SpotifyLyricsManager.LyricLine getActiveLine(long positionMs) {
      List<SpotifyLyricsManager.LyricLine> lines = this.currentLyrics;
      if (lines != null && !lines.isEmpty()) {
         int lo = 0;
         int hi = lines.size() - 1;
         int best = -1;

         while (lo <= hi) {
            int mid = lo + hi >>> 1;
            if (lines.get(mid).timeMs() <= positionMs) {
               best = mid;
               lo = mid + 1;
            } else {
               hi = mid - 1;
            }
         }

         if (best < 0) {
            return null;
         }

         SpotifyLyricsManager.LyricLine line = lines.get(best);
         return positionMs <= line.endMs() + 400L ? line : null;
      } else {
         return null;
      }
   }

   public boolean hasLyrics() {
      return !this.currentLyrics.isEmpty();
   }

   public void clear() {
      this.currentTrackKey = "";
      this.currentLyrics = List.of();
      this.generation++;
   }

   private static List<SpotifyLyricsManager.LyricLine> lookup(String track, String artist, long durationMs) throws Exception {
      String clean = cleanTitle(track);
      String dur = durationMs > 0L ? "&duration=" + Math.round(durationMs / 1000.0) : "";
      String who = "&artist_name=" + enc(artist);
      List<SpotifyLyricsManager.LyricLine> res = synced(getJson("get-cached?track_name=" + enc(track) + who + dur));
      if (!res.isEmpty()) {
         return res;
      }

      res = synced(getJson("get?track_name=" + enc(track) + who + dur));
      if (!res.isEmpty()) {
         return res;
      }

      if (!clean.equalsIgnoreCase(track)) {
         res = closeEnough(getJson("get?track_name=" + enc(clean) + who), durationMs);
         if (!res.isEmpty()) {
            return res;
         }
      }

      res = bestFromSearch("search?track_name=" + enc(clean) + who, durationMs);
      return !res.isEmpty() ? res : bestFromSearch("search?q=" + enc(clean + " " + artist), durationMs);
   }

   private static List<SpotifyLyricsManager.LyricLine> closeEnough(JsonObject json, long durationMs) {
      if (json != null && durationMs > 0L && json.has("duration") && !json.get("duration").isJsonNull()) {
         double diff = Math.abs(json.get("duration").getAsDouble() - durationMs / 1000.0);
         if (diff > 9.0) {
            return List.of();
         }
      }

      return synced(json);
   }

   private static List<SpotifyLyricsManager.LyricLine> bestFromSearch(String query, long durationMs) throws Exception {
      String body = get(query);
      if (body == null) {
         return List.of();
      }

      JsonElement parsed = JsonParser.parseString(body);
      if (!parsed.isJsonArray()) {
         return List.of();
      }

      JsonArray arr = parsed.getAsJsonArray();
      JsonObject best = null;
      double bestDiff = Double.MAX_VALUE;

      for (JsonElement el : arr) {
         if (el.isJsonObject()) {
            JsonObject obj = el.getAsJsonObject();
            if (obj.has("syncedLyrics") && !obj.get("syncedLyrics").isJsonNull()) {
               double diff = durationMs > 0L && obj.has("duration") && !obj.get("duration").isJsonNull()
                  ? Math.abs(obj.get("duration").getAsDouble() - durationMs / 1000.0)
                  : 0.0;
               if (diff < bestDiff) {
                  bestDiff = diff;
                  best = obj;
               }
            }
         }
      }

      return best != null && bestDiff <= 9.0 ? synced(best) : List.of();
   }

   private static List<SpotifyLyricsManager.LyricLine> synced(JsonObject json) {
      return json != null && json.has("syncedLyrics") && !json.get("syncedLyrics").isJsonNull() ? parseLrc(json.get("syncedLyrics").getAsString()) : List.of();
   }

   private static String cleanTitle(String title) {
      String t = title.replaceAll("\\s*[(\\[][^)\\]]*[)\\]]", "");
      int dash = t.indexOf(" - ");
      if (dash > 0) {
         t = t.substring(0, dash);
      }

      t = t.replaceAll("(?i)\\s+(feat\\.?|ft\\.?|with)\\s+.*$", "").trim();
      return t.isEmpty() ? title : t;
   }

   private static JsonObject getJson(String path) throws Exception {
      String body = get(path);
      if (body == null) {
         return null;
      }

      JsonElement el = JsonParser.parseString(body);
      return el.isJsonObject() ? el.getAsJsonObject() : null;
   }

   private static String get(String path) throws Exception {
      HttpRequest req = HttpRequest.newBuilder()
         .uri(URI.create("https://lrclib.net/api/" + path))
         .header("User-Agent", "NocturneClient/1.0 (Minecraft Fabric)")
         .timeout(Duration.ofSeconds(8L))
         .GET()
         .build();
      HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
      if (resp.statusCode() == 200) {
         return resp.body();
      } else if (resp.statusCode() == 404) {
         return null;
      } else {
         throw new IOException("LRCLIB HTTP " + resp.statusCode());
      }
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   private static List<SpotifyLyricsManager.LyricLine> parseLrc(String lrc) {
      Matcher offsetTag = LRC_OFFSET.matcher(lrc);
      long offset = offsetTag.find() ? Long.parseLong(offsetTag.group(1)) : 0L;
      List<long[]> stamps = new ArrayList<>();
      List<String> texts = new ArrayList<>();

      for (String raw : lrc.split("\n")) {
         String line = raw.trim();
         Matcher m = LRC_STAMP.matcher(line);
         List<Long> times = new ArrayList<>();

         int pos;
         for (pos = 0; m.find() && m.start() == pos; pos = m.end()) {
            long min = Long.parseLong(m.group(1));
            long sec = Long.parseLong(m.group(2));
            String frac = m.group(3);
            long ms = frac == null ? 0L : Long.parseLong(frac) * (frac.length() == 1 ? 100L : (frac.length() == 2 ? 10L : 1L));
            times.add(Math.max(0L, min * 60000L + sec * 1000L + ms - offset));
         }

         if (!times.isEmpty()) {
            String clean = WORD_STAMP.matcher(line.substring(pos)).replaceAll("").replaceAll("\\s+", " ").trim();
            texts.add(clean);
            int idx = texts.size() - 1;

            for (long t : times) {
               stamps.add(new long[]{t, idx});
            }
         }
      }

      stamps.sort((a, b) -> Long.compare(a[0], b[0]));
      List<SpotifyLyricsManager.LyricLine> parsed = new ArrayList<>();

      for (int i = 0; i < stamps.size(); i++) {
         String text = texts.get((int)stamps.get(i)[1]);
         if (!text.isEmpty() && !text.equals("♪")) {
            long start = stamps.get(i)[0];
            long end = i + 1 < stamps.size() ? stamps.get(i + 1)[0] : start + 4800L;
            if (end <= start + 350L) {
               end = start + 2400L;
            }

            parsed.add(new SpotifyLyricsManager.LyricLine(start, end, text));
         }
      }

      return parsed;
   }

   public record LyricLine(long timeMs, long endMs, String text) {
   }
}
