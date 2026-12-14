package dev.nocturne.client.update;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModOrigin;
import net.minecraft.client.Minecraft;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Downloads a newer Nocturne Client jar from the GitHub releases next to the running one, checks its SHA-256 against
 * the digest GitHub publishes, and swaps the jars once the game has closed (see {@link JarSwapper}): the running jar
 * stays locked until then, and two Nocturne jars in mods/ would stop Fabric from starting.
 */
public final class AutoUpdater {
	private static final String LATEST = "https://api.github.com/repos/HeatzyV2/nocturne-client/releases/latest";
	private static final String DOWNLOAD_PREFIX = "https://github.com/HeatzyV2/nocturne-client/releases/download/";
	private static final Pattern JAR = Pattern.compile("nocturne-client-(\\d+(?:\\.\\d+)*)\\+1\\.21\\.11\\.jar");
	/** The name the Nocturne launcher gives the jar; the launcher keeps that one up to date itself. */
	private static final String LAUNCHER_JAR = "nocturne-client.jar";
	private static final AtomicBoolean STARTED = new AtomicBoolean();

	private AutoUpdater() {
	}

	/** Starts one background check per game session. */
	public static void checkOnce() {
		if (!STARTED.compareAndSet(false, true)) return;
		Thread thread = new Thread(AutoUpdater::run, "Nocturne auto update");
		thread.setDaemon(true);
		thread.start();
	}

	private static void run() {
		try {
			FabricLoader loader = FabricLoader.getInstance();
			if (loader.isDevelopmentEnvironment()) return;
			ModContainer mod = loader.getModContainer(Nocturne.MOD_ID).orElse(null);
			if (mod == null || mod.getOrigin().getKind() != ModOrigin.Kind.PATH) return;
			Path current = mod.getOrigin().getPaths().getFirst().toAbsolutePath();
			String fileName = current.getFileName().toString();
			if (!Files.isRegularFile(current) || !fileName.endsWith(".jar") || fileName.equals(LAUNCHER_JAR)) return;
			String version = mod.getMetadata().getVersion().getFriendlyString();

			HttpClient http = HttpClient.newBuilder()
					.followRedirects(HttpClient.Redirect.NORMAL)
					.connectTimeout(Duration.ofSeconds(10))
					.build();
			HttpResponse<String> response = http.send(request(LATEST).header("Accept", "application/vnd.github+json").build(),
					HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200) {
				Nocturne.LOG.warn("Auto update: release lookup returned HTTP {}", response.statusCode());
				return;
			}
			JsonObject release = JsonParser.parseString(response.body()).getAsJsonObject();
			if (release.has("draft") && release.get("draft").getAsBoolean()) return;
			if (release.has("prerelease") && release.get("prerelease").getAsBoolean()) return;

			for (JsonElement element : release.getAsJsonArray("assets")) {
				JsonObject asset = element.getAsJsonObject();
				String name = asset.get("name").getAsString();
				Matcher match = JAR.matcher(name);
				if (!match.matches() || compareVersions(match.group(1), version) <= 0) continue;
				String url = asset.get("browser_download_url").getAsString();
				String digest = asset.has("digest") && !asset.get("digest").isJsonNull() ? asset.get("digest").getAsString() : "";
				if (!url.startsWith(DOWNLOAD_PREFIX) || !digest.startsWith("sha256:")) {
					Nocturne.LOG.warn("Auto update: {} has no usable download link or checksum, skipped", name);
					return;
				}
				download(http, url, digest.substring("sha256:".length()), current, current.resolveSibling(name), match.group(1));
				return;
			}
		} catch (Exception e) {
			Nocturne.LOG.warn("Auto update failed", e);
		}
	}

	private static void download(HttpClient http, String url, String sha256, Path current, Path target, String newVersion)
			throws Exception {
		// Fabric only loads *.jar, so the download waits as .part until the game has closed.
		Path part = target.resolveSibling(target.getFileName() + ".part");
		HttpResponse<Path> response = http.send(request(url).build(), HttpResponse.BodyHandlers.ofFile(part,
				StandardOpenOption.CREATE, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING));
		if (response.statusCode() != 200 || !sha256.equalsIgnoreCase(sha256(part))) {
			Files.deleteIfExists(part);
			Nocturne.LOG.warn("Auto update: download of {} failed (HTTP {} or wrong checksum)", target.getFileName(), response.statusCode());
			return;
		}
		Runtime.getRuntime().addShutdownHook(new Thread(() -> JarSwapper.launch(current, part, target), "Nocturne update swap"));
		Nocturne.LOG.info("Auto update: Nocturne Client {} downloaded, installed when the game closes", newVersion);
		Minecraft.getInstance().execute(() -> {
			Nocturne nocturne = Nocturne.get();
			if (nocturne != null) {
				nocturne.notifications().push(Lang.t("nocturne.module.auto_update"),
						Lang.t("nocturne.auto_update.ready", newVersion), Icons.DOWNLOAD, Theme.SUCCESS);
			}
		});
	}

	private static HttpRequest.Builder request(String url) {
		return HttpRequest.newBuilder(URI.create(url))
				.timeout(Duration.ofMinutes(5))
				.header("User-Agent", "Nocturne-Client");
	}

	private static String sha256(Path file) throws Exception {
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		try (InputStream in = Files.newInputStream(file)) {
			byte[] buffer = new byte[1 << 16];
			for (int n; (n = in.read(buffer)) > 0; ) digest.update(buffer, 0, n);
		}
		return HexFormat.of().formatHex(digest.digest());
	}

	/** Compares dotted versions number by number; anything after '+' (the Minecraft version) is ignored. */
	static int compareVersions(String a, String b) {
		List<Integer> x = parts(a), y = parts(b);
		for (int i = 0; i < Math.max(x.size(), y.size()); i++) {
			int c = Integer.compare(i < x.size() ? x.get(i) : 0, i < y.size() ? y.get(i) : 0);
			if (c != 0) return c;
		}
		return 0;
	}

	private static List<Integer> parts(String version) {
		List<Integer> out = new ArrayList<>();
		for (String part : version.split("\\+", 2)[0].split("\\.")) {
			try {
				out.add(Integer.parseInt(part.trim()));
			} catch (NumberFormatException e) {
				out.add(0);
			}
		}
		return out;
	}
}
