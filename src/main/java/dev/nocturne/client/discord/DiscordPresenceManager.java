package dev.nocturne.client.discord;

import com.google.gson.JsonObject;
import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.config.NocturneClientConfig;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

public final class DiscordPresenceManager {
   private static final DiscordPresenceManager INSTANCE = new DiscordPresenceManager();
   public static final String DEFAULT_APP_ID = "1578767597724377133";
   private static final int OP_HANDSHAKE = 0;
   private static final int OP_FRAME = 1;
   private static final int OP_CLOSE = 2;
   private static final long REASSERT_INTERVAL_MS = 15000L;
   private final long sessionStartEpochSec = System.currentTimeMillis() / 1000L;
   private volatile boolean started = false;
   private volatile boolean connected = false;
   private volatile String lastSentState = "";
   private volatile long lastSentAtMs = 0L;
   private volatile boolean forceUpdate = false;

   private DiscordPresenceManager() {
   }

   public static DiscordPresenceManager getInstance() {
      return INSTANCE;
   }

   public boolean isConnected() {
      return this.connected;
   }

   public void requestImmediateUpdate() {
      this.forceUpdate = true;
   }

   public synchronized void start() {
      if (!this.started && isWindows()) {
         this.started = true;
         Thread worker = new Thread(this::ipcLoop, "Nocturne-DiscordRPC");
         worker.setDaemon(true);
         worker.start();
      }
   }

   private static boolean isWindows() {
      return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
   }

   private void ipcLoop() {
      RandomAccessFile pipe = null;

      while (!Thread.currentThread().isInterrupted()) {
         try {
            NocturneClientConfig cfg = NocturneClientConfig.getInstance();
            if (!cfg.isDiscordPresenceEnabled()) {
               if (pipe != null) {
                  this.clearActivity(pipe);
                  closeQuietly(pipe);
                  pipe = null;
               }

               this.connected = false;
               this.lastSentState = "";
               Thread.sleep(1000L);
            } else {
               if (pipe == null) {
                  pipe = this.openDiscordPipe(cfg.getDiscordAppId());
                  if (pipe == null) {
                     this.connected = false;
                     Thread.sleep(2500L);
                     continue;
                  }

                  this.connected = true;
                  this.lastSentState = "";
                  this.lastSentAtMs = 0L;
                  this.forceUpdate = true;
                  NocturneClientMod.LOGGER.info("[Nocturne DiscordRPC] Connected to local Discord client.");
               }

               String statusLine = resolveStateText(cfg);
               String sig = statusLine + "|" + cfg.isDiscordShowElapsedTime();
               long nowMs = System.currentTimeMillis();
               boolean periodicReassert = nowMs - this.lastSentAtMs >= 15000L;
               if (this.forceUpdate || periodicReassert || !sig.equals(this.lastSentState)) {
                  this.sendActivity(pipe, statusLine, cfg.isDiscordShowElapsedTime());
                  this.lastSentState = sig;
                  this.lastSentAtMs = nowMs;
                  this.forceUpdate = false;
               }

               Thread.sleep(2000L);
            }
         } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            break;
         } catch (Throwable t) {
            closeQuietly(pipe);
            pipe = null;
            this.connected = false;

            try {
               Thread.sleep(2500L);
            } catch (InterruptedException ie) {
               Thread.currentThread().interrupt();
               break;
            }
         }
      }

      if (pipe != null) {
         this.clearActivity(pipe);
         closeQuietly(pipe);
      }
   }

   private RandomAccessFile openDiscordPipe(String appId) {
      for (int i = 0; i < 10; i++) {
         String path = "\\\\.\\pipe\\discord-ipc-" + i;
         RandomAccessFile raf = null;

         try {
            raf = new RandomAccessFile(path, "rw");
            JsonObject handshake = new JsonObject();
            handshake.addProperty("v", 1);
            handshake.addProperty("client_id", appId);
            writePacket(raf, 0, handshake.toString());
            int[] opOut = new int[1];
            String reply = readPacket(raf, opOut);
            if (opOut[0] == 1 && reply != null && reply.contains("READY")) {
               return raf;
            }

            closeQuietly(raf);
         } catch (Throwable ignored) {
            closeQuietly(raf);
         }
      }

      return null;
   }

   private void sendActivity(RandomAccessFile pipe, String stateText, boolean showElapsed) throws IOException {
      JsonObject activity = new JsonObject();
      activity.addProperty("name", "Nocturne Client");
      activity.addProperty("type", 0);
      activity.addProperty("instance", true);
      activity.addProperty("details", "Playing Nocturne Client");
      if (stateText != null && !stateText.isEmpty()) {
         activity.addProperty("state", stateText);
      }

      if (showElapsed) {
         JsonObject timestamps = new JsonObject();
         timestamps.addProperty("start", this.sessionStartEpochSec);
         activity.add("timestamps", timestamps);
      }

      JsonObject assets = new JsonObject();
      assets.addProperty("large_image", "nocturne_logo");
      assets.addProperty("large_text", "Nocturne Client");
      activity.add("assets", assets);
      JsonObject args = new JsonObject();
      args.addProperty("pid", ProcessHandle.current().pid());
      args.add("activity", activity);
      JsonObject payload = new JsonObject();
      payload.addProperty("cmd", "SET_ACTIVITY");
      payload.add("args", args);
      payload.addProperty("nonce", UUID.randomUUID().toString());
      writePacket(pipe, 1, payload.toString());
      readPacket(pipe, new int[1]);
   }

   private void clearActivity(RandomAccessFile pipe) {
      try {
         JsonObject args = new JsonObject();
         args.addProperty("pid", ProcessHandle.current().pid());
         args.add("activity", null);
         JsonObject payload = new JsonObject();
         payload.addProperty("cmd", "SET_ACTIVITY");
         payload.add("args", args);
         payload.addProperty("nonce", UUID.randomUUID().toString());
         writePacket(pipe, 1, payload.toString());
         writePacket(pipe, 2, "{}");
      } catch (Throwable var4) {
      }
   }

   private static String resolveStateText(NocturneClientConfig cfg) {
      if (!cfg.isDiscordShowStatus()) {
         return "Nocturne Client v1.1";
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.level == null) {
         return "In Main Menu";
      }

      if (mc.isLocalServer()) {
         return "Singleplayer";
      }

      ServerData info = mc.getCurrentServer();
      return info != null && info.ip != null && !info.ip.isBlank() ? "Multiplayer • " + info.ip : "In Multiplayer";
   }

   private static void writePacket(RandomAccessFile pipe, int opcode, String json) throws IOException {
      byte[] data = json.getBytes(StandardCharsets.UTF_8);
      ByteBuffer buf = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
      buf.putInt(opcode);
      buf.putInt(data.length);
      buf.put(data);
      pipe.write(buf.array());
   }

   private static String readPacket(RandomAccessFile pipe, int[] opcodeOut) throws IOException {
      byte[] header = new byte[8];
      pipe.readFully(header);
      ByteBuffer hb = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
      int op = hb.getInt();
      int len = hb.getInt();
      if (opcodeOut != null && opcodeOut.length > 0) {
         opcodeOut[0] = op;
      }

      if (len > 0 && len <= 131072) {
         byte[] body = new byte[len];
         pipe.readFully(body);
         return new String(body, StandardCharsets.UTF_8);
      } else {
         return "";
      }
   }

   private static void closeQuietly(RandomAccessFile pipe) {
      if (pipe != null) {
         try {
            pipe.close();
         } catch (Throwable var2) {
         }
      }
   }
}
