package dev.nocturne.client.modrinth;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import dev.nocturne.client.core.Nocturne;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * Resource packs from Modrinth (api.modrinth.com, public API, no account): search, download into the game's
 * resourcepacks folder (checked against the SHA-1 Modrinth publishes) and enable. Nothing about the player is sent.
 * Network work runs off the render thread; callers get futures.
 */
public final class ModrinthPacks {
	public record Hit(String id, String slug, String title, String author, String description, String iconUrl, long downloads) {
	}

	public record Page(List<Hit> hits, int total) {
	}

	public enum Sort {
		RELEVANCE("relevance"), DOWNLOADS("downloads"), FOLLOWS("follows"), NEWEST("newest"), UPDATED("updated");

		final String index;

		Sort(String index) {
			this.index = index;
		}
	}

	private static final String API = "https://api.modrinth.com/v2";
	private static final long MAX_PACK_BYTES = 512L * 1024 * 1024;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static ModrinthPacks instance;

	private final HttpClient http = HttpClient.newBuilder()
			.connectTimeout(Duration.ofSeconds(8))
			.followRedirects(HttpClient.Redirect.NORMAL)
			.build();
	private final String userAgent;
	/** Modrinth project id → file name in the resourcepacks folder, for packs installed from here. */
	private final Map<String, String> installed = new LinkedHashMap<>();
	private final Path installedFile;

	private ModrinthPacks() {
		String version;
		try {
			version = Nocturne.get().version();
		} catch (Throwable t) {
			version = "dev";
		}
		userAgent = "NocturneClient/" + version + " (resource pack browser)";
		installedFile = Minecraft.getInstance().gameDirectory.toPath().resolve("nocturne").resolve("modrinth-packs.json");
		loadInstalled();
	}

	public static synchronized ModrinthPacks get() {
		if (instance == null) instance = new ModrinthPacks();
		return instance;
	}

	public static String gameVersion() {
		return SharedConstants.getCurrentVersion().name();
	}

	// ------------------------------------------------------------------ search

	public CompletableFuture<Page> search(String query, Sort sort, boolean thisVersionOnly, int offset, int limit) {
		StringBuilder facets = new StringBuilder("[[\"project_type:resourcepack\"]");
		if (thisVersionOnly) facets.append(",[\"versions:").append(gameVersion()).append("\"]");
		facets.append(']');
		String url = API + "/search?limit=" + limit + "&offset=" + offset
				+ "&index=" + (query.isBlank() && sort == Sort.RELEVANCE ? Sort.DOWNLOADS.index : sort.index)
				+ "&facets=" + enc(facets.toString())
				+ (query.isBlank() ? "" : "&query=" + enc(query.trim()));
		return getJson(url).thenApply(json -> {
			JsonObject root = json.getAsJsonObject();
			List<Hit> hits = new ArrayList<>();
			for (JsonElement e : root.getAsJsonArray("hits")) {
				JsonObject o = e.getAsJsonObject();
				hits.add(new Hit(str(o, "project_id"), str(o, "slug"), str(o, "title"), str(o, "author"), str(o, "description"),
						str(o, "icon_url"), o.has("downloads") ? o.get("downloads").getAsLong() : 0));
			}
			int total = root.has("total_hits") ? root.get("total_hits").getAsInt() : hits.size();
			return new Page(hits, total);
		});
	}

	// ------------------------------------------------------------------ install

	/**
	 * Downloads the newest version of a pack (for this game version when it has one) and returns the file name it was
	 * saved under in the resourcepacks folder.
	 */
	public CompletableFuture<String> download(Hit hit) {
		String base = API + "/project/" + enc(hit.id()) + "/version";
		return getJson(base + "?game_versions=" + enc("[\"" + gameVersion() + "\"]"))
				.thenCompose(json -> json.getAsJsonArray().isEmpty() ? getJson(base) : CompletableFuture.completedFuture(json))
				.thenApplyAsync(json -> {
					JsonArray versions = json.getAsJsonArray();
					if (versions.isEmpty()) throw new IllegalStateException("no version");
					JsonArray files = versions.get(0).getAsJsonObject().getAsJsonArray("files");
					JsonObject file = null;
					for (JsonElement e : files) {
						JsonObject f = e.getAsJsonObject();
						if (file == null || (f.has("primary") && f.get("primary").getAsBoolean())) file = f;
					}
					if (file == null) throw new IllegalStateException("no file");
					try {
						return save(hit, file);
					} catch (IOException e) {
						throw new IllegalStateException(e);
					}
				});
	}

	private String save(Hit hit, JsonObject file) throws IOException {
		String url = str(file, "url");
		URI uri = URI.create(url);
		if (!"https".equals(uri.getScheme()) || uri.getHost() == null || !uri.getHost().endsWith("modrinth.com")) {
			throw new IOException("unexpected download host");
		}
		if (file.has("size") && file.get("size").getAsLong() > MAX_PACK_BYTES) throw new IOException("pack too large");
		String name = safeName(str(file, "filename"));
		if (!name.toLowerCase(Locale.ROOT).endsWith(".zip")) name += ".zip";
		Path dir = Minecraft.getInstance().getResourcePackDirectory();
		Files.createDirectories(dir);
		Path target = dir.resolve(name).normalize();
		if (!target.getParent().equals(dir.normalize())) throw new IOException("bad file name");
		Path temp = Files.createTempFile(dir, "nocturne-", ".part");
		try {
			HttpResponse<InputStream> response = http.send(request(url), HttpResponse.BodyHandlers.ofInputStream());
			if (response.statusCode() != 200) throw new IOException("HTTP " + response.statusCode());
			MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
			long total = 0;
			try (InputStream in = response.body(); var out = Files.newOutputStream(temp)) {
				byte[] buffer = new byte[64 * 1024];
				int n;
				while ((n = in.read(buffer)) > 0) {
					total += n;
					if (total > MAX_PACK_BYTES) throw new IOException("pack too large");
					sha1.update(buffer, 0, n);
					out.write(buffer, 0, n);
				}
			}
			JsonObject hashes = file.has("hashes") ? file.getAsJsonObject("hashes") : null;
			if (hashes != null && hashes.has("sha1")) {
				String expected = hashes.get("sha1").getAsString();
				if (!HexFormat.of().formatHex(sha1.digest()).equalsIgnoreCase(expected)) throw new IOException("checksum mismatch");
			}
			Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IOException(e);
		} catch (java.security.NoSuchAlgorithmException e) {
			throw new IOException(e);
		} finally {
			Files.deleteIfExists(temp);
		}
		synchronized (installed) {
			installed.put(hit.id(), name);
		}
		saveInstalled();
		return name;
	}

	/** File name of a pack installed from here, if the file is still there. */
	public String installedFile(String projectId) {
		String name;
		synchronized (installed) {
			name = installed.get(projectId);
		}
		if (name == null) return null;
		return Files.isRegularFile(Minecraft.getInstance().getResourcePackDirectory().resolve(name)) ? name : null;
	}

	// ------------------------------------------------------------------ enable (render thread)

	public static String packId(String fileName) {
		return "file/" + fileName;
	}

	public static boolean isEnabled(String fileName) {
		return Minecraft.getInstance().getResourcePackRepository().getSelectedIds().contains(packId(fileName));
	}

	/** Turns the pack on (on top of the others) or off, then reloads resources. Render thread only. */
	public static boolean setEnabled(String fileName, boolean enabled) {
		Minecraft mc = Minecraft.getInstance();
		PackRepository repository = mc.getResourcePackRepository();
		repository.reload();
		String id = packId(fileName);
		boolean changed = enabled ? repository.addPack(id) : repository.removePack(id);
		if (changed) mc.options.updateResourcePacks(repository);
		return enabled ? repository.getSelectedIds().contains(id) : changed;
	}

	// ------------------------------------------------------------------ helpers

	private HttpRequest request(String url) {
		return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("User-Agent", userAgent).GET().build();
	}

	private CompletableFuture<JsonElement> getJson(String url) {
		return http.sendAsync(request(url), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)).thenApply(response -> {
			if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
			return JsonParser.parseString(response.body());
		});
	}

	/** Fetches raw bytes (pack icons). */
	CompletableFuture<byte[]> bytes(String url) {
		return http.sendAsync(request(url), HttpResponse.BodyHandlers.ofByteArray()).thenApply(response -> {
			if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
			return response.body();
		});
	}

	private static String enc(String s) {
		return URLEncoder.encode(s, StandardCharsets.UTF_8);
	}

	private static String str(JsonObject o, String key) {
		JsonElement e = o.get(key);
		return e == null || e.isJsonNull() ? "" : e.getAsString();
	}

	private static String safeName(String name) {
		String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
		while (cleaned.startsWith(".")) cleaned = cleaned.substring(1);
		if (cleaned.isEmpty()) cleaned = "modrinth-pack";
		return cleaned.length() > 120 ? cleaned.substring(cleaned.length() - 120) : cleaned;
	}

	private void loadInstalled() {
		try {
			if (!Files.isRegularFile(installedFile)) return;
			Map<String, String> map = GSON.fromJson(Files.readString(installedFile), new TypeToken<Map<String, String>>() {
			}.getType());
			if (map == null) return;
			for (var entry : map.entrySet()) {
				if (entry.getKey() != null && entry.getValue() != null) installed.put(entry.getKey(), safeName(entry.getValue()));
			}
		} catch (Exception e) {
			Nocturne.LOG.warn("Could not read the Modrinth pack list", e);
		}
	}

	private void saveInstalled() {
		try {
			Files.createDirectories(installedFile.getParent());
			String json;
			synchronized (installed) {
				json = GSON.toJson(installed);
			}
			Files.writeString(installedFile, json);
		} catch (IOException e) {
			Nocturne.LOG.warn("Could not save the Modrinth pack list", e);
		}
	}
}
