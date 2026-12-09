package dev.nocturne.client.module.utility.media;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.core.Nocturne;
import net.fabricmc.loader.api.FabricLoader;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.Locale;

/**
 * Reads what Spotify (or another player) is playing from the Windows media session, through the read-only helper
 * script bundled in {@code assets/nocturne/media/now_playing.ps1}. The script runs in a hidden PowerShell process
 * that only prints JSON lines; it never controls playback and exits with the game. Nothing is sent anywhere.
 * Other operating systems are not supported: the module then simply shows nothing.
 */
public final class NowPlayingService {
	/** One reading. Times are epoch milliseconds; art pixels are ARGB, already decoded off the render thread. */
	public record Track(String app, String title, String artist, String album, boolean playing,
						long positionMs, long durationMs, long updatedAt) {
		/** Position now, extrapolated while playing. */
		public long positionNow() {
			long p = positionMs;
			if (playing && updatedAt > 0) p += Math.max(0, System.currentTimeMillis() - updatedAt);
			return durationMs > 0 ? Math.min(p, durationMs) : p;
		}
	}

	public record Art(int width, int height, int[] argb, String key) {
	}

	private static final int MAX_ART = 256;

	private volatile Track track;
	private volatile Art art;
	private volatile String status = "";
	private Process process;
	private Thread reader;
	private volatile boolean running;

	public static boolean supported() {
		return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
	}

	public Track track() {
		return track;
	}

	public Art art() {
		return art;
	}

	public String status() {
		return status;
	}

	public synchronized void start() {
		if (running || !supported()) return;
		running = true;
		reader = new Thread(this::run, "Nocturne now playing");
		reader.setDaemon(true);
		reader.start();
	}

	public synchronized void stop() {
		running = false;
		if (process != null) process.destroy();
		process = null;
		track = null;
		art = null;
	}

	private void run() {
		long backoff = 2000;
		while (running) {
			try {
				Path script = extractScript();
				ProcessBuilder builder = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass",
						"-WindowStyle", "Hidden", "-File", script.toString(), "-ParentPid", Long.toString(ProcessHandle.current().pid()));
				builder.redirectErrorStream(false);
				builder.redirectError(ProcessBuilder.Redirect.DISCARD);
				Process p = builder.start();
				synchronized (this) {
					if (!running) {
						p.destroy();
						return;
					}
					process = p;
				}
				p.getOutputStream().close();
				status = "";
				try (BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
					String line;
					while (running && (line = in.readLine()) != null) {
						if (line.length() > 4_000_000) continue;
						read(line.startsWith("﻿") ? line.substring(1) : line);
						backoff = 2000;
					}
				}
				p.destroy();
			} catch (IOException | RuntimeException e) {
				status = e.getClass().getSimpleName();
				Nocturne.LOG.warn("Now playing helper stopped: {}", e.toString());
			}
			if (!running) return;
			try {
				Thread.sleep(backoff);
			} catch (InterruptedException e) {
				return;
			}
			backoff = Math.min(backoff * 2, 30_000);
		}
	}

	private void read(String line) {
		JsonObject o;
		try {
			o = JsonParser.parseString(line).getAsJsonObject();
		} catch (RuntimeException e) {
			return;
		}
		if (!o.has("active") || !o.get("active").getAsBoolean()) {
			track = null;
			return;
		}
		Track t = new Track(str(o, "app"), str(o, "title"), str(o, "artist"), str(o, "album"),
				o.has("playing") && o.get("playing").getAsBoolean(),
				num(o, "position"), num(o, "duration"), num(o, "updated"));
		Track previous = track;
		track = t;
		if (o.has("art")) {
			art = decode(o.get("art").getAsString(), t.title() + "|" + t.artist() + "|" + t.album());
		} else if (previous != null && !(previous.title() + previous.artist() + previous.album()).equals(t.title() + t.artist() + t.album())) {
			art = null;
		}
	}

	private static Art decode(String base64, String key) {
		try {
			BufferedImage image = ImageIO.read(new ByteArrayInputStream(Base64.getDecoder().decode(base64)));
			if (image == null) return null;
			int size = Math.min(MAX_ART, Math.min(image.getWidth(), image.getHeight()));
			// centre crop to a square, scaled down
			int side = Math.min(image.getWidth(), image.getHeight());
			int ox = (image.getWidth() - side) / 2, oy = (image.getHeight() - side) / 2;
			BufferedImage square = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
			var g = square.createGraphics();
			g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.drawImage(image, 0, 0, size, size, ox, oy, ox + side, oy + side, null);
			g.dispose();
			int[] px = square.getRGB(0, 0, size, size, null, 0, size);
			roundCorners(px, size, size * 0.16f);
			return new Art(size, size, px, key);
		} catch (IOException | IllegalArgumentException e) {
			return null;
		}
	}

	/** Anti-aliased rounded corners baked into the alpha channel. */
	private static void roundCorners(int[] px, int size, float radius) {
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				float cx = Math.clamp(x + 0.5f, radius, size - radius), cy = Math.clamp(y + 0.5f, radius, size - radius);
				float dx = x + 0.5f - cx, dy = y + 0.5f - cy;
				float d = (float) Math.sqrt(dx * dx + dy * dy) - radius;
				float coverage = Math.clamp(0.5f - d, 0f, 1f);
				if (coverage >= 1f) continue;
				int i = y * size + x;
				int a = Math.round(((px[i] >>> 24) & 0xFF) * coverage);
				px[i] = (a << 24) | (px[i] & 0xFFFFFF);
			}
		}
	}

	private static Path extractScript() throws IOException {
		Path dir = FabricLoader.getInstance().getConfigDir().resolve("nocturne").resolve("media");
		Files.createDirectories(dir);
		Path target = dir.resolve("now_playing.ps1");
		try (InputStream in = NowPlayingService.class.getResourceAsStream("/assets/nocturne/media/now_playing.ps1")) {
			if (in == null) throw new IOException("helper script missing from the mod");
			Path temp = dir.resolve("now_playing.ps1.tmp");
			Files.copy(in, temp, StandardCopyOption.REPLACE_EXISTING);
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		}
		return target;
	}

	private static String str(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
	}

	private static long num(JsonObject o, String key) {
		try {
			return o.has(key) ? o.get(key).getAsLong() : 0L;
		} catch (RuntimeException e) {
			return 0L;
		}
	}
}
