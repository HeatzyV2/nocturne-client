package dev.nocturne.client.spotify;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.NocturneClientMod;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D.Float;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.time.Duration;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import javax.imageio.ImageIO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class SpotifyAlbumArtManager {
   private static final SpotifyAlbumArtManager INSTANCE = new SpotifyAlbumArtManager();
   private static final Identifier DYNAMIC_COVER_ID = Identifier.fromNamespaceAndPath("nocturne", "dynamic/spotify_cover");
   private static final int COVER_SIZE = 128;
   private static final float COVER_CORNER_RADIUS = 18.0F;
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NORMAL).build();
   private static final Map<String, byte[]> IMAGE_CACHE = Collections.synchronizedMap(new LinkedHashMap<String, byte[]>(32, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, byte[]> eldest) {
         return this.size() > 64;
      }
   });
   private volatile String currentTrackKey = "";
   private volatile int generation = 0;
   private volatile boolean coverReady = false;

   private SpotifyAlbumArtManager() {
   }

   public static SpotifyAlbumArtManager getInstance() {
      return INSTANCE;
   }

   public Identifier getCoverTextureId() {
      return this.coverReady ? DYNAMIC_COVER_ID : null;
   }

   public void clear() {
      this.currentTrackKey = "";
      this.coverReady = false;
      this.generation++;
   }

   public void fetchForTrack(String title, String artist) {
      if (title != null && !title.isBlank()) {
         String safeArtist = artist != null ? artist : "";
         String key = title + "\u0000" + safeArtist;
         if (!key.equals(this.currentTrackKey)) {
            this.currentTrackKey = key;
            this.coverReady = false;
            int gen = ++this.generation;
            byte[] cached = IMAGE_CACHE.get(key);
            if (cached != null) {
               this.uploadToGpuAsync(cached, gen);
            } else {
               Thread worker = new Thread(
                  () -> {
                     try {
                        String artUrl = resolveArtworkUrl(title, safeArtist);
                        if (artUrl == null || gen != this.generation) {
                           return;
                        }

                        HttpRequest imgReq = HttpRequest.newBuilder()
                           .uri(URI.create(artUrl))
                           .header("User-Agent", "NocturneClient/1.0")
                           .timeout(Duration.ofSeconds(8L))
                           .GET()
                           .build();
                        HttpResponse<byte[]> imgResp = HTTP.send(imgReq, BodyHandlers.ofByteArray());
                        if (imgResp.statusCode() != 200 || imgResp.body() == null || imgResp.body().length == 0) {
                           return;
                        }

                        byte[] bytes = imgResp.body();
                        IMAGE_CACHE.put(key, bytes);
                        if (gen == this.generation) {
                           this.uploadToGpuAsync(bytes, gen);
                        }
                     } catch (Exception e) {
                        NocturneClientMod.LOGGER.debug("[Nocturne Spotify] Album art fetch failed for {}: {}", title, e.getMessage());
                     }
                  },
                  "Nocturne-AlbumArt"
               );
               worker.setDaemon(true);
               worker.start();
            }
         }
      } else {
         this.clear();
      }
   }

   private static String resolveArtworkUrl(String title, String artist) throws Exception {
      String cleanTitle = title.replaceAll("\\s*[(\\[][^)\\]]*[)\\]]", "").trim();
      if (cleanTitle.isEmpty()) {
         cleanTitle = title.trim();
      }

      String primaryArtist = extractPrimaryArtist(artist);
      String normTargetTitle = normalize(cleanTitle);
      String normTargetArtist = normalize(primaryArtist);
      String bestUrl = searchDeezer(cleanTitle, primaryArtist, normTargetTitle, normTargetArtist);
      return bestUrl != null ? bestUrl : searchItunes(cleanTitle, primaryArtist, normTargetTitle, normTargetArtist);
   }

   private static String searchDeezer(String cleanTitle, String primaryArtist, String normTargetTitle, String normTargetArtist) {
      try {
         String rawQuery = primaryArtist.isEmpty() ? "track:\"" + cleanTitle + "\"" : "artist:\"" + primaryArtist + "\" track:\"" + cleanTitle + "\"";
         String url = "https://api.deezer.com/search?q=" + URLEncoder.encode(rawQuery, StandardCharsets.UTF_8) + "&limit=8";
         HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("User-Agent", "NocturneClient/1.0")
            .timeout(Duration.ofSeconds(5L))
            .GET()
            .build();
         HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
         if (resp.statusCode() == 200 && resp.body() != null) {
            JsonElement root = JsonParser.parseString(resp.body());
            if (!root.isJsonObject()) {
               return null;
            }

            JsonObject obj = root.getAsJsonObject();
            if (obj.has("data") && obj.get("data").isJsonArray()) {
               JsonArray arr = obj.getAsJsonArray("data");
               String bestUrl = null;
               int bestScore = 35;

               for (JsonElement el : arr) {
                  if (el.isJsonObject()) {
                     JsonObject item = el.getAsJsonObject();
                     String candTitle = item.has("title") && !item.get("title").isJsonNull() ? item.get("title").getAsString() : "";
                     String candArtist = "";
                     if (item.has("artist") && item.get("artist").isJsonObject()) {
                        JsonObject aObj = item.getAsJsonObject("artist");
                        if (aObj.has("name") && !aObj.get("name").isJsonNull()) {
                           candArtist = aObj.get("name").getAsString();
                        }
                     }

                     String cover = null;
                     if (item.has("album") && item.get("album").isJsonObject()) {
                        JsonObject alb = item.getAsJsonObject("album");
                        if (alb.has("cover_medium") && !alb.get("cover_medium").isJsonNull()) {
                           cover = alb.get("cover_medium").getAsString();
                        } else if (alb.has("cover") && !alb.get("cover").isJsonNull()) {
                           cover = alb.get("cover").getAsString();
                        }
                     }

                     if (cover != null && !cover.isBlank()) {
                        int score = scoreCandidate(candTitle, candArtist, normTargetTitle, normTargetArtist);
                        if (score > bestScore) {
                           bestScore = score;
                           bestUrl = cover;
                        }
                     }
                  }
               }

               return bestUrl;
            } else {
               return null;
            }
         } else {
            return null;
         }
      } catch (Exception ignored) {
         return null;
      }
   }

   private static String searchItunes(String cleanTitle, String primaryArtist, String normTargetTitle, String normTargetArtist) throws Exception {
      String query = URLEncoder.encode(cleanTitle + (primaryArtist.isEmpty() ? "" : " " + primaryArtist), StandardCharsets.UTF_8);
      String url = "https://itunes.apple.com/search?term=" + query + "&media=music&entity=song&limit=10";
      HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).header("User-Agent", "NocturneClient/1.0").timeout(Duration.ofSeconds(6L)).GET().build();
      HttpResponse<String> resp = HTTP.send(req, BodyHandlers.ofString());
      if (resp.statusCode() == 200 && resp.body() != null) {
         JsonElement root = JsonParser.parseString(resp.body());
         if (!root.isJsonObject()) {
            return null;
         }

         JsonObject obj = root.getAsJsonObject();
         if (obj.has("results") && obj.get("results").isJsonArray()) {
            JsonArray arr = obj.getAsJsonArray("results");
            String bestUrl = null;
            int bestScore = 30;

            for (JsonElement el : arr) {
               if (el.isJsonObject()) {
                  JsonObject item = el.getAsJsonObject();
                  if (item.has("artworkUrl100") && !item.get("artworkUrl100").isJsonNull()) {
                     String candTitle = item.has("trackName") && !item.get("trackName").isJsonNull() ? item.get("trackName").getAsString() : "";
                     String candArtist = item.has("artistName") && !item.get("artistName").isJsonNull() ? item.get("artistName").getAsString() : "";
                     int score = scoreCandidate(candTitle, candArtist, normTargetTitle, normTargetArtist);
                     if (score > bestScore) {
                        bestScore = score;
                        bestUrl = item.get("artworkUrl100").getAsString().replace("100x100bb", "256x256bb");
                     }
                  }
               }
            }

            return bestUrl;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   private static int scoreCandidate(String candTitle, String candArtist, String targetTitle, String targetArtist) {
      String ct = normalize(candTitle.replaceAll("\\s*[(\\[][^)\\]]*[)\\]]", ""));
      String ca = normalize(candArtist);
      int score = 0;
      if (!targetTitle.isEmpty()) {
         if (ct.equals(targetTitle)) {
            score += 55;
         } else if (!ct.contains(targetTitle) && !targetTitle.contains(ct)) {
            score -= 30;
         } else {
            score += 30;
         }
      }

      if (!targetArtist.isEmpty()) {
         if (ca.equals(targetArtist)) {
            score += 55;
         } else if (!ca.contains(targetArtist) && !targetArtist.contains(ca)) {
            score -= 40;
         } else {
            score += 35;
         }
      }

      String lowerFull = candTitle.toLowerCase(Locale.ROOT) + " " + candArtist.toLowerCase(Locale.ROOT);
      if ((
            lowerFull.contains("karaoke")
               || lowerFull.contains("tribute")
               || lowerFull.contains("lullaby")
               || lowerFull.contains("ringtone")
               || lowerFull.contains("8-bit")
         )
         && !targetTitle.contains("karaoke")
         && !targetTitle.contains("tribute")) {
         score -= 70;
      }

      return score;
   }

   private static String extractPrimaryArtist(String artist) {
      if (artist != null && !artist.isBlank()) {
         String[] parts = artist.split("\\s*(?:,|&|feat\\.?|ft\\.?|x|;)\\s*");
         return parts.length > 0 ? parts[0].trim() : artist.trim();
      } else {
         return "";
      }
   }

   private static String normalize(String s) {
      if (s == null) {
         return "";
      }

      String nfd = Normalizer.normalize(s, Form.NFD);
      return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "").toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").replaceAll("\\s+", " ").trim();
   }

   private void uploadToGpuAsync(byte[] imageBytes, int expectedGen) {
      try {
         BufferedImage src = ImageIO.read(new ByteArrayInputStream(imageBytes));
         if (src == null) {
            return;
         }

         BufferedImage rounded = new BufferedImage(128, 128, 2);
         Graphics2D g2 = rounded.createGraphics();
         g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         g2.setClip(new Float(0.0F, 0.0F, 128.0F, 128.0F, 18.0F, 18.0F));
         g2.drawImage(src, 0, 0, 128, 128, null);
         g2.dispose();
         NativeImage nativeImage = new NativeImage(128, 128, true);

         for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
               nativeImage.setPixel(x, y, rounded.getRGB(x, y));
            }
         }

         Minecraft mc = Minecraft.getInstance();
         if (mc == null) {
            nativeImage.close();
            return;
         }

         mc.execute(() -> {
            if (expectedGen != this.generation) {
               nativeImage.close();
            } else {
               try {
                  TextureManager tm = mc.getTextureManager();

                  try {
                     tm.release(DYNAMIC_COVER_ID);
                  } catch (Throwable var6x) {
                  }

                  tm.register(DYNAMIC_COVER_ID, new DynamicTexture(DYNAMIC_COVER_ID::toString, nativeImage));
                  this.coverReady = true;
               } catch (Throwable t) {
                  nativeImage.close();
               }
            }
         });
      } catch (Throwable var9) {
      }
   }
}
