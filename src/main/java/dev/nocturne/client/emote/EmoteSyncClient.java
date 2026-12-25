package dev.nocturne.client.emote;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.online.Backend;
import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Shares emotes with the other players of the same server. With the Nocturne online service (the launcher
 * passes -Dnocturne.api), emotes go through the Nocturne backend: signed in, so nobody can play an emote under
 * someone else's name. Without it, the public MQTT brokers and ntfy.sh are used as before.
 */
public final class EmoteSyncClient {
   private static final String[] MQTT_BROKERS = new String[]{"broker.emqx.io", "test.mosquitto.org"};
   private static final int MQTT_PORT = 1883;
   private static final String NTFY_BASE = "https://ntfy.sh/";
   private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6L)).build();
   private final ExecutorService sendPool = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "Nocturne-EmoteSync-Send");
      t.setDaemon(true);
      return t;
   });
   private volatile String activeTopic;
   private volatile boolean running;
   private volatile boolean mqttConnected;
   private volatile boolean ntfyConnected;
   private volatile long ntfyBackoffUntilMs = 0L;
   private final Object mqttWriteLock = new Object();
   private volatile Socket mqttSocket;
   private volatile OutputStream mqttOut;
   private Thread mqttThread;
   private Thread mqttPingThread;
   private Thread ntfyThread;
   private Thread backendThread;
   private volatile boolean backendMode;
   private volatile boolean backendConnected;
   private volatile boolean warnedSignedOut;

   public void connectForServer(String serverKey, EmoteSyncClient.RemoteEmoteListener listener) {
      this.disconnect();
      String topic = "nocturne_emotes_" + shortHash(serverKey != null && !serverKey.isBlank() ? serverKey : "local");
      this.activeTopic = topic;
      this.running = true;
      if (useBackend()) {
         this.backendMode = true;
         this.backendThread = new Thread(() -> this.backendListenLoop(topic, listener), "Nocturne-EmoteSync-Backend");
         this.backendThread.setDaemon(true);
         this.backendThread.start();
         return;
      }
      this.backendMode = false;
      this.mqttThread = new Thread(() -> this.mqttLoop(topic, listener), "Nocturne-EmoteSync-MQTT");
      this.mqttThread.setDaemon(true);
      this.mqttThread.start();
      this.mqttPingThread = new Thread(() -> this.mqttPingLoop(topic), "Nocturne-EmoteSync-Ping");
      this.mqttPingThread.setDaemon(true);
      this.mqttPingThread.start();
      this.ntfyThread = new Thread(() -> this.ntfyListenLoop(topic, listener), "Nocturne-EmoteSync-SSE");
      this.ntfyThread.setDaemon(true);
      this.ntfyThread.start();
   }

   public void disconnect() {
      this.running = false;
      this.mqttConnected = false;
      this.ntfyConnected = false;
      this.backendConnected = false;
      this.activeTopic = null;
      this.closeMqttSocket();
      interruptThread(this.backendThread);
      this.backendThread = null;
      interruptThread(this.mqttThread);
      interruptThread(this.mqttPingThread);
      interruptThread(this.ntfyThread);
      this.mqttThread = null;
      this.mqttPingThread = null;
      this.ntfyThread = null;
   }

   public boolean isConnected() {
      return this.backendConnected || this.mqttConnected || this.ntfyConnected;
   }

   public void broadcast(UUID playerUuid, String playerName, EmoteType emote, boolean outcomeFlag) {
      String topic = this.activeTopic;
      if (topic != null && playerUuid != null && emote != null) {
         String safeName = (playerName != null ? playerName : "").replace("\\", "").replace("\"", "");
         String payload = "{\"u\":\"" + playerUuid + "\",\"n\":\"" + safeName + "\",\"e\":\"" + emote.getId() + "\",\"b\":" + outcomeFlag + "}";
         if (this.backendMode) {
            String room = topic.substring(topic.lastIndexOf('_') + 1);
            JsonObject body = new JsonObject();
            body.addProperty("room", room);
            body.addProperty("emote", emote.getId());
            body.addProperty("flag", outcomeFlag);
            this.sendPool.execute(() -> {
               Backend.Response r = Backend.post("/api/emotes/play", body, true);
               if (r.status() / 100 != 2 && r.status() != 429) {
                  NocturneClientMod.LOGGER.warn("[Nocturne Emotes] Emote not shared (HTTP {}): {}", r.status(), r.body());
               }
            });
            return;
         }
         this.sendPool.execute(() -> {
            this.publishMqtt(topic, payload);
            if (System.currentTimeMillis() >= this.ntfyBackoffUntilMs) {
               this.publishNtfyLegacy(topic, payload);
            }
         });
      }
   }

   /** Two-player emotes only exist through the signed-in service: on a public broker anyone could fake them. */
   void sendDuo(EmoteType type, UUID to, String action, java.util.function.Consumer<Backend.Response> done) {
      String topic = this.activeTopic;
      if (topic == null || !this.backendMode) {
         done.accept(new Backend.Response(404, ""));
         return;
      }
      JsonObject body = new JsonObject();
      body.addProperty("room", topic.substring(topic.lastIndexOf('_') + 1));
      body.addProperty("emote", type.getId());
      body.addProperty("to", to.toString().replace("-", ""));
      body.addProperty("action", action);
      this.sendPool.execute(() -> {
         Backend.Response r = Backend.post("/api/emotes/duo", body, true);
         net.minecraft.client.Minecraft.getInstance().execute(() -> done.accept(r));
      });
   }

   /** True when the event was about a two-player emote. */
   private static boolean parseDuo(String json) {
      try {
         JsonObject o = JsonParser.parseString(json).getAsJsonObject();
         if (!o.has("k")) return false;
         String kind = o.get("k").getAsString(), name = o.get("n").getAsString();
         UUID inviter = parseUuid(o.get("u").getAsString()), target = parseUuid(o.get("t").getAsString());
         EmoteType type = EmoteType.fromId(o.get("e").getAsString());
         int roll = o.has("r") ? Math.floorMod(o.get("r").getAsInt(), 9) : 0;
         net.minecraft.client.Minecraft.getInstance().execute(() -> DuoEmotes.receive(kind, inviter, name, type, target, roll));
         return true;
      } catch (RuntimeException e) {
         return true;
      }
   }

   private static boolean useBackend() {
      return Backend.enabled() && Hooks.online != null && Hooks.online.emoteSync();
   }

   /** Server-sent events from the Nocturne backend for this room; reconnects with a backoff. */
   private void backendListenLoop(String topic, EmoteSyncClient.RemoteEmoteListener listener) {
      String room = topic.substring(topic.lastIndexOf('_') + 1);
      long backoff = 3000L;
      while (this.running && topic.equals(this.activeTopic)) {
         try {
            HttpRequest.Builder b = Backend.authorized("/api/emotes/stream?room=" + room);
            if (b == null) {
               if (!warnedSignedOut) {
                  warnedSignedOut = true;
                  NocturneClientMod.LOGGER.warn("[Nocturne Emotes] Not signed in to the Nocturne online service (offline account?): emotes are not shared");
               }
               this.backendConnected = false;
               Thread.sleep(15000L);
               continue;
            }
            HttpRequest req = b.timeout(Duration.ofMinutes(10L)).header("Accept", "text/event-stream").GET().build();
            HttpResponse<InputStream> resp = this.http.send(req, BodyHandlers.ofInputStream());
            if (resp.statusCode() != 200) {
               resp.body().close();
               this.backendConnected = false;
               if (resp.statusCode() == 401) Backend.dropSession();
            } else {
               this.backendConnected = true;
               backoff = 3000L;
               NocturneClientMod.LOGGER.info("[Nocturne Emotes] Synced through the Nocturne online service (room {})", room);
               String line;
               try (BufferedReader reader = new BufferedReader(new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
                  while (this.running && topic.equals(this.activeTopic) && (line = reader.readLine()) != null) {
                     if (line.startsWith("data:")) {
                        String json = line.substring(5).trim();
                        if (json.startsWith("{") && !parseDuo(json)) parsePayloadJson(json, listener);
                     }
                  }
               }
            }
         } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable t) {
            NocturneClientMod.LOGGER.debug("[Nocturne Emotes] Backend stream: {}", t.getMessage());
         }
         this.backendConnected = false;
         if (this.running && topic.equals(this.activeTopic)) {
            try {
               Thread.sleep(backoff);
            } catch (InterruptedException ie) {
               Thread.currentThread().interrupt();
               break;
            }
            backoff = Math.min(60000L, backoff * 2L);
         }
      }
      this.backendConnected = false;
   }

   /** UUID with or without dashes (the backend sends them without). */
   private static UUID parseUuid(String raw) {
      String s = raw.trim();
      if (s.length() == 32) {
         s = s.substring(0, 8) + "-" + s.substring(8, 12) + "-" + s.substring(12, 16) + "-" + s.substring(16, 20) + "-" + s.substring(20);
      }
      return UUID.fromString(s);
   }

   private void mqttLoop(String topic, EmoteSyncClient.RemoteEmoteListener listener) {
      int brokerIdx = 0;

      while (this.running && topic.equals(this.activeTopic)) {
         String host = MQTT_BROKERS[brokerIdx % MQTT_BROKERS.length];
         brokerIdx++;

         try {
            Socket sock = new Socket();
            sock.connect(new InetSocketAddress(host, 1883), 5000);
            sock.setSoTimeout(65000);
            sock.setTcpNoDelay(true);
            OutputStream out = sock.getOutputStream();
            DataInputStream in = new DataInputStream(new BufferedInputStream(sock.getInputStream()));
            String clientId = "vc_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
            sendMqttConnect(out, clientId, 60);
            int b0 = in.readUnsignedByte();
            int remLen = readMqttVarInt(in);
            byte[] ack = new byte[remLen];
            in.readFully(ack);
            if ((b0 & 240) != 32 || ack.length < 2 || ack[1] != 0) {
               sock.close();
               Thread.sleep(3000L);
               continue;
            }

            synchronized (this.mqttWriteLock) {
               this.mqttSocket = sock;
               this.mqttOut = out;
            }

            sendMqttSubscribe(out, 1, "nocturne/emotes/" + topic);
            this.mqttConnected = true;
            NocturneClientMod.LOGGER.info("[Nocturne Emotes] Real-time MQTT sync connected ({})", host);

            while (this.running && topic.equals(this.activeTopic) && !sock.isClosed()) {
               int header = in.readUnsignedByte();
               int pktLen = readMqttVarInt(in);
               byte[] body = new byte[pktLen];
               in.readFully(body);
               int pktType = header >> 4 & 15;
               if (pktType == 3 && body.length >= 2) {
                  int tLen = (body[0] & 255) << 8 | body[1] & 255;
                  int qos = header >> 1 & 3;
                  int payloadOffset = 2 + tLen + (qos > 0 ? 2 : 0);
                  if (payloadOffset < body.length) {
                     String msg = new String(body, payloadOffset, body.length - payloadOffset, StandardCharsets.UTF_8);
                     parsePayloadJson(msg, listener);
                  }
               }
            }
         } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable t) {
            NocturneClientMod.LOGGER.debug("[Nocturne Emotes] MQTT reconnect ({}): {}", host, t.getMessage());
         } finally {
            this.mqttConnected = false;
            this.closeMqttSocket();
         }

         if (this.running && topic.equals(this.activeTopic)) {
            try {
               Thread.sleep(3000L);
            } catch (InterruptedException ie) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      this.mqttConnected = false;
   }

   private void mqttPingLoop(String topic) {
      while (this.running && topic.equals(this.activeTopic)) {
         try {
            Thread.sleep(25000L);
            if (this.running && topic.equals(this.activeTopic)) {
               synchronized (this.mqttWriteLock) {
                  if (this.mqttOut != null && this.mqttConnected) {
                     this.mqttOut.write(new byte[]{-64, 0});
                     this.mqttOut.flush();
                  }
                  continue;
               }
            }
            break;
         } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable ignored) {
            this.closeMqttSocket();
         }
      }
   }

   private void publishMqtt(String topic, String payload) {
      synchronized (this.mqttWriteLock) {
         if (this.mqttOut != null && this.mqttConnected) {
            try {
               String fullTopic = "nocturne/emotes/" + topic;
               byte[] tBytes = fullTopic.getBytes(StandardCharsets.UTF_8);
               byte[] pBytes = payload.getBytes(StandardCharsets.UTF_8);
               ByteArrayOutputStream baos = new ByteArrayOutputStream(2 + tBytes.length + pBytes.length);
               baos.write(tBytes.length >> 8 & 0xFF);
               baos.write(tBytes.length & 0xFF);
               baos.write(tBytes);
               baos.write(pBytes);
               byte[] body = baos.toByteArray();
               ByteArrayOutputStream pkt = new ByteArrayOutputStream(5 + body.length);
               pkt.write(48);
               writeMqttVarInt(pkt, body.length);
               pkt.write(body);
               this.mqttOut.write(pkt.toByteArray());
               this.mqttOut.flush();
            } catch (Throwable t) {
               NocturneClientMod.LOGGER.debug("[Nocturne Emotes] MQTT publish error: {}", t.getMessage());
               this.closeMqttSocket();
            }
         }
      }
   }

   private static void sendMqttConnect(OutputStream out, String clientId, int keepAliveSec) throws Exception {
      byte[] cid = clientId.getBytes(StandardCharsets.UTF_8);
      ByteArrayOutputStream body = new ByteArrayOutputStream(12 + cid.length);
      body.write(new byte[]{0, 4, 77, 81, 84, 84, 4, 2, (byte)(keepAliveSec >> 8 & 0xFF), (byte)(keepAliveSec & 0xFF)});
      body.write(cid.length >> 8 & 0xFF);
      body.write(cid.length & 0xFF);
      body.write(cid);
      ByteArrayOutputStream pkt = new ByteArrayOutputStream(5 + body.size());
      pkt.write(16);
      writeMqttVarInt(pkt, body.size());
      pkt.write(body.toByteArray());
      out.write(pkt.toByteArray());
      out.flush();
   }

   private static void sendMqttSubscribe(OutputStream out, int packetId, String topicFilter) throws Exception {
      byte[] tBytes = topicFilter.getBytes(StandardCharsets.UTF_8);
      ByteArrayOutputStream body = new ByteArrayOutputStream(5 + tBytes.length);
      body.write(packetId >> 8 & 0xFF);
      body.write(packetId & 0xFF);
      body.write(tBytes.length >> 8 & 0xFF);
      body.write(tBytes.length & 0xFF);
      body.write(tBytes);
      body.write(0);
      ByteArrayOutputStream pkt = new ByteArrayOutputStream(5 + body.size());
      pkt.write(130);
      writeMqttVarInt(pkt, body.size());
      pkt.write(body.toByteArray());
      out.write(pkt.toByteArray());
      out.flush();
   }

   private static void writeMqttVarInt(OutputStream out, int value) throws Exception {
      int x = value;

      do {
         int encoded = x % 128;
         x /= 128;
         if (x > 0) {
            encoded |= 128;
         }

         out.write(encoded);
      } while (x > 0);
   }

   private static int readMqttVarInt(DataInputStream in) throws Exception {
      int mult = 1;
      int val = 0;

      int b;
      do {
         b = in.readUnsignedByte();
         val += (b & 127) * mult;
         mult *= 128;
      } while ((b & 128) != 0);

      return val;
   }

   private void closeMqttSocket() {
      synchronized (this.mqttWriteLock) {
         this.mqttConnected = false;
         this.mqttOut = null;
         Socket s = this.mqttSocket;
         this.mqttSocket = null;
         if (s != null) {
            try {
               s.close();
            } catch (Throwable var5) {
            }
         }
      }
   }

   private void publishNtfyLegacy(String topic, String payload) {
      try {
         HttpRequest req = HttpRequest.newBuilder()
            .uri(URI.create("https://ntfy.sh/" + topic))
            .timeout(Duration.ofSeconds(4L))
            .header("Content-Type", "text/plain; charset=utf-8")
            .POST(BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
            .build();
         HttpResponse<Void> resp = this.http.send(req, BodyHandlers.discarding());
         if (resp.statusCode() == 429) {
            this.ntfyBackoffUntilMs = System.currentTimeMillis() + 600000L;
         }
      } catch (Throwable var5) {
      }
   }

   private void ntfyListenLoop(String topic, EmoteSyncClient.RemoteEmoteListener listener) {
      while (this.running && topic.equals(this.activeTopic)) {
         try {
            HttpRequest req = HttpRequest.newBuilder()
               .uri(URI.create("https://ntfy.sh/" + topic + "/sse?since=15s"))
               .timeout(Duration.ofMinutes(5L))
               .header("Accept", "text/event-stream")
               .GET()
               .build();
            HttpResponse<InputStream> resp = this.http.send(req, BodyHandlers.ofInputStream());
            if (resp.statusCode() != 200) {
               this.ntfyConnected = false;
               Thread.sleep(6000L);
            } else {
               this.ntfyConnected = true;

               String line;
               try (BufferedReader reader = new BufferedReader(new InputStreamReader(resp.body(), StandardCharsets.UTF_8))) {
                  while (this.running && topic.equals(this.activeTopic) && (line = reader.readLine()) != null) {
                     if (line.startsWith("data:")) {
                        String jsonStr = line.substring(5).trim();
                        if (!jsonStr.isEmpty()) {
                           parseNtfyEnvelope(jsonStr, listener);
                        }
                     }
                  }
               }
            }
         } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable t) {
            this.ntfyConnected = false;

            try {
               Thread.sleep(5000L);
            } catch (InterruptedException ie) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      this.ntfyConnected = false;
   }

   private static void parseNtfyEnvelope(String raw, EmoteSyncClient.RemoteEmoteListener listener) {
      try {
         JsonObject env = JsonParser.parseString(raw).getAsJsonObject();
         if (!env.has("message")) {
            return;
         }

         parsePayloadJson(env.get("message").getAsString(), listener);
      } catch (Throwable var3) {
      }
   }

   private static void parsePayloadJson(String msg, EmoteSyncClient.RemoteEmoteListener listener) {
      try {
         JsonObject body = JsonParser.parseString(msg).getAsJsonObject();
         if (!body.has("u") || !body.has("e")) {
            return;
         }

         UUID uuid = parseUuid(body.get("u").getAsString());
         String name = body.has("n") && !body.get("n").isJsonNull() ? body.get("n").getAsString() : "";
         EmoteType type = EmoteType.fromId(body.get("e").getAsString());
         boolean flag = body.has("b") && body.get("b").getAsBoolean();
         listener.onRemoteEmote(uuid, name, type, flag);
      } catch (Throwable var7) {
      }
   }

   private static void interruptThread(Thread t) {
      if (t != null) {
         t.interrupt();
      }
   }

   private static String shortHash(String input) {
      try {
         MessageDigest md = MessageDigest.getInstance("SHA-256");
         byte[] dig = md.digest(input.toLowerCase().trim().getBytes(StandardCharsets.UTF_8));
         StringBuilder sb = new StringBuilder(16);

         for (int i = 0; i < 8; i++) {
            sb.append(String.format("%02x", dig[i] & 255));
         }

         return sb.toString();
      } catch (Exception e) {
         return Integer.toHexString(input.hashCode());
      }
   }

   @FunctionalInterface
   public interface RemoteEmoteListener {
      void onRemoteEmote(UUID var1, String var2, EmoteType var3, boolean var4);
   }
}
