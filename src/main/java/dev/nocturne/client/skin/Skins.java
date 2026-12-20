package dev.nocturne.client.skin;

import com.google.common.collect.ImmutableMultimap;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.authlib.properties.PropertyMap;
import com.mojang.authlib.yggdrasil.ProfileResult;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.mixin.MinecraftSessionAccessor;
import dev.nocturne.client.mixin.PlayerInfoAccessor;
import dev.nocturne.client.online.SkinHeads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Util;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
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
import java.time.Duration;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Skins: the player's own library (config/nocturne/skins), downloads of existing skins, and changing the account's
 * skin through Minecraft's services API, the same call the launcher makes. After a change the new skin shows at once
 * for this client; other players see it when they next receive the profile (rejoining a server).
 */
public final class Skins {
	/** Skin pixels, ARGB, row by row; always 64×64 (legacy 64×32 skins are converted). */
	public record Image(int[] argb, boolean slim) {
		public static final int SIZE = 64;
	}

	public record Saved(Path file, String name, boolean slim) {
	}

	public static final class SkinException extends RuntimeException {
		public final String key;

		public SkinException(String key, String detail) {
			super(detail);
			this.key = key;
		}
	}

	private static final String SLIM_SUFFIX = ".slim.png";
	private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
			.followRedirects(HttpClient.Redirect.NORMAL).build();

	private Skins() {
	}

	/** The game runs with a Microsoft session (offline sessions have no services token). */
	public static boolean canUpload() {
		User user = Minecraft.getInstance().getUser();
		return user.getAccessToken() != null && user.getAccessToken().length() >= 20;
	}

	// ------------------------------------------------------------------ library

	public static Path dir() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("config/nocturne/skins");
	}

	public static List<Saved> list() {
		List<Saved> out = new ArrayList<>();
		try (Stream<Path> files = Files.list(dir())) {
			files.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).sorted().forEach(p -> {
				String file = p.getFileName().toString();
				boolean slim = file.toLowerCase(Locale.ROOT).endsWith(SLIM_SUFFIX);
				out.add(new Saved(p, file.substring(0, file.length() - (slim ? SLIM_SUFFIX.length() : 4)), slim));
			});
		} catch (IOException ignored) {
			// No library yet.
		}
		return out;
	}

	/** Saves under a file-safe version of the name, replacing a skin of the same name. */
	public static Saved save(String name, Image image) throws IOException {
		String safe = name.trim().replaceAll("[^A-Za-z0-9 _.-]", "").replaceAll("\\.+$", "").trim();
		if (safe.isEmpty()) safe = "skin";
		if (safe.length() > 40) safe = safe.substring(0, 40);
		Files.createDirectories(dir());
		Files.deleteIfExists(dir().resolve(safe + ".png"));
		Files.deleteIfExists(dir().resolve(safe + SLIM_SUFFIX));
		Path file = dir().resolve(safe + (image.slim() ? SLIM_SUFFIX : ".png"));
		Files.write(file, encode(image));
		return new Saved(file, safe, image.slim());
	}

	public static Image load(Saved saved) throws IOException {
		return decode(Files.readAllBytes(saved.file()), saved.slim());
	}

	// ------------------------------------------------------------------ downloads

	/** The skin this session wears now (the default skin when it has none). Runs off the render thread. */
	public static CompletableFuture<Image> current() {
		Minecraft mc = Minecraft.getInstance();
		UUID id = mc.getUser().getProfileId();
		return CompletableFuture.supplyAsync(() -> byUuid(id), Util.nonCriticalIoPool());
	}

	/** The skin of any Java player by name. */
	public static CompletableFuture<Image> byName(String name) {
		return CompletableFuture.supplyAsync(() -> {
			if (!NAME.matcher(name).matches()) throw new SkinException("nocturne.skins.error.name", name);
			JsonObject answer = get("https://api.mojang.com/users/profiles/minecraft/" + URLEncoder.encode(name, StandardCharsets.UTF_8));
			if (answer == null || !answer.has("id")) throw new SkinException("nocturne.skins.error.not_found", name);
			String raw = answer.get("id").getAsString();
			return byUuid(UUID.fromString(raw.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5")));
		}, Util.nonCriticalIoPool());
	}

	private static Image byUuid(UUID id) {
		try {
			String key = id.toString().replace("-", "");
			String url = SkinHeads.skinUrl(key);
			if (url == null) return defaultSkin(id);
			byte[] png = SkinHeads.download(url);
			if (png == null) throw new SkinException("nocturne.skins.error.network", url);
			return decode(png, slimOf(key));
		} catch (SkinException e) {
			throw e;
		} catch (Exception e) {
			throw new SkinException("nocturne.skins.error.network", e.toString());
		}
	}

	/** Whether the profile's skin metadata says slim; the session server is asked once more for it. */
	private static boolean slimOf(String key) {
		JsonObject profile = get("https://sessionserver.mojang.com/session/minecraft/profile/" + key);
		if (profile == null || !profile.has("properties")) return false;
		for (JsonElement p : profile.getAsJsonArray("properties")) {
			JsonObject prop = p.getAsJsonObject();
			if (!"textures".equals(prop.get("name").getAsString())) continue;
			String json = new String(Base64.getDecoder().decode(prop.get("value").getAsString()), StandardCharsets.UTF_8);
			JsonObject skin = JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("textures").getAsJsonObject("SKIN");
			return skin != null && skin.has("metadata") && "slim".equals(skin.getAsJsonObject("metadata").get("model").getAsString());
		}
		return false;
	}

	/** Steve, from the game's own assets (players without a custom skin). */
	public static Image defaultSkin(UUID id) {
		boolean slim = false;
		String path = "/assets/minecraft/textures/entity/player/wide/steve.png";
		try (InputStream in = Minecraft.class.getResourceAsStream(path)) {
			if (in == null) throw new IOException(path);
			return decode(in.readAllBytes(), slim);
		} catch (IOException e) {
			return new Image(new int[Image.SIZE * Image.SIZE], slim);
		}
	}

	// ------------------------------------------------------------------ upload

	/** Makes this skin the account's skin. Runs off the render thread; the new skin is applied locally once accepted. */
	public static CompletableFuture<Void> upload(Image image) {
		if (!canUpload()) return CompletableFuture.failedFuture(new SkinException("nocturne.skins.error.offline", "offline session"));
		Minecraft mc = Minecraft.getInstance();
		String token = mc.getUser().getAccessToken();
		return CompletableFuture.supplyAsync(() -> {
			byte[] png = encode(image);
			String boundary = "----Nocturne" + UUID.randomUUID().toString().replace("-", "");
			ByteArrayOutputStream body = new ByteArrayOutputStream();
			write(body, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"variant\"\r\n\r\n" + (image.slim() ? "slim" : "classic") + "\r\n");
			write(body, "--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"skin.png\"\r\nContent-Type: image/png\r\n\r\n");
			body.writeBytes(png);
			write(body, "\r\n--" + boundary + "--\r\n");
			HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.minecraftservices.com/minecraft/profile/skins"))
					.timeout(Duration.ofSeconds(30))
					.header("Authorization", "Bearer " + token)
					.header("Content-Type", "multipart/form-data; boundary=" + boundary)
					.POST(HttpRequest.BodyPublishers.ofByteArray(body.toByteArray())).build();
			try {
				HttpResponse<String> r = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
				if (r.statusCode() == 401) throw new SkinException("nocturne.skins.error.expired", "HTTP 401");
				if (r.statusCode() == 429) throw new SkinException("nocturne.skins.error.rate", "HTTP 429");
				if (r.statusCode() / 100 != 2) throw new SkinException("nocturne.skins.error.rejected", "HTTP " + r.statusCode() + " " + r.body());
				return JsonParser.parseString(r.body()).getAsJsonObject();
			} catch (IOException e) {
				throw new SkinException("nocturne.skins.error.network", e.toString());
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				throw new SkinException("nocturne.skins.error.network", e.toString());
			}
		}, Util.nonCriticalIoPool()).thenAcceptAsync(Skins::applyLocally, mc);
	}

	/**
	 * Shows the new skin in this client right away. The services answer lists the profile's skins and capes; they are
	 * packed into an unsigned textures property, which the game accepts for the local player.
	 */
	private static void applyLocally(JsonObject answer) {
		Minecraft mc = Minecraft.getInstance();
		JsonObject textures = new JsonObject();
		JsonObject skin = active(answer.getAsJsonArray("skins"));
		if (skin == null) return;
		JsonObject skinTexture = new JsonObject();
		skinTexture.addProperty("url", skin.get("url").getAsString());
		if ("SLIM".equalsIgnoreCase(skin.get("variant").getAsString())) {
			JsonObject meta = new JsonObject();
			meta.addProperty("model", "slim");
			skinTexture.add("metadata", meta);
		}
		textures.add("SKIN", skinTexture);
		JsonObject cape = active(answer.getAsJsonArray("capes"));
		if (cape != null) {
			JsonObject capeTexture = new JsonObject();
			capeTexture.addProperty("url", cape.get("url").getAsString());
			textures.add("CAPE", capeTexture);
		}
		UUID id = mc.getUser().getProfileId();
		JsonObject payload = new JsonObject();
		payload.addProperty("timestamp", System.currentTimeMillis());
		payload.addProperty("profileId", id.toString().replace("-", ""));
		payload.addProperty("profileName", mc.getUser().getName());
		payload.add("textures", textures);
		String packed = Base64.getEncoder().encodeToString(payload.toString().getBytes(StandardCharsets.UTF_8));
		GameProfile profile = new GameProfile(id, mc.getUser().getName(),
				new PropertyMap(ImmutableMultimap.of("textures", new Property("textures", packed))));

		((MinecraftSessionAccessor) mc).nocturne$setProfileFuture(CompletableFuture.completedFuture(new ProfileResult(profile)));
		if (mc.getConnection() != null) {
			PlayerInfo info = mc.getConnection().getPlayerInfo(id);
			if (info != null) ((PlayerInfoAccessor) info).nocturne$setSkinLookup(mc.getSkinManager().createLookup(profile, false));
		}
		Nocturne.LOG.info("Skin changed ({})", skin.get("variant").getAsString());
	}

	private static JsonObject active(JsonArray list) {
		if (list == null) return null;
		for (JsonElement e : list) {
			JsonObject o = e.getAsJsonObject();
			if (o.has("state") && "ACTIVE".equals(o.get("state").getAsString()) && o.has("url")) return o;
		}
		return null;
	}

	// ------------------------------------------------------------------ PNG

	public static byte[] encode(Image image) {
		BufferedImage out = new BufferedImage(Image.SIZE, Image.SIZE, BufferedImage.TYPE_INT_ARGB);
		out.setRGB(0, 0, Image.SIZE, Image.SIZE, image.argb(), 0, Image.SIZE);
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try {
			ImageIO.write(out, "png", bytes);
		} catch (IOException e) {
			throw new SkinException("nocturne.skins.error.file", e.toString());
		}
		return bytes.toByteArray();
	}

	/** Reads a 64×64 or legacy 64×32 skin (scaled HD skins are refused: Minecraft accepts only 64 wide). */
	public static Image decode(byte[] png, boolean slim) throws SkinException {
		BufferedImage in;
		try {
			in = ImageIO.read(new ByteArrayInputStream(png));
		} catch (IOException e) {
			in = null;
		}
		if (in == null || in.getWidth() != 64 || (in.getHeight() != 64 && in.getHeight() != 32)) {
			throw new SkinException("nocturne.skins.error.format", in == null ? "unreadable" : in.getWidth() + "x" + in.getHeight());
		}
		int[] argb = new int[Image.SIZE * Image.SIZE];
		in.getRGB(0, 0, 64, in.getHeight(), argb, 0, 64);
		if (in.getHeight() == 32) legacy(argb);
		return new Image(argb, slim);
	}

	/** Legacy skins had one leg and one arm: the game mirrors them for the left side, so the editor does too. */
	private static void legacy(int[] p) {
		copyMirrored(p, 0, 16, 16, 48);  // right leg -> left leg
		copyMirrored(p, 40, 16, 32, 48); // right arm -> left arm
	}

	/** Copies a 16×16 limb block, mirroring each face horizontally the way the game does for legacy skins. */
	private static void copyMirrored(int[] p, int sx, int sy, int dx, int dy) {
		// Faces of a 4×12×4 limb: top/bottom in the first 4 rows, sides in the 12 below.
		int[][] faces = {{4, 0, 4, 4}, {8, 0, 4, 4}, {0, 4, 4, 12}, {4, 4, 4, 12}, {8, 4, 4, 12}, {12, 4, 4, 12}};
		int[][] target = {{4, 0}, {8, 0}, {8, 4}, {4, 4}, {0, 4}, {12, 4}};
		for (int f = 0; f < faces.length; f++) {
			int[] s = faces[f];
			for (int y = 0; y < s[3]; y++) {
				for (int x = 0; x < s[2]; x++) {
					p[(dy + target[f][1] + y) * 64 + dx + target[f][0] + s[2] - 1 - x] = p[(sy + s[1] + y) * 64 + sx + s[0] + x];
				}
			}
		}
	}

	private static void write(ByteArrayOutputStream out, String s) {
		out.writeBytes(s.getBytes(StandardCharsets.UTF_8));
	}

	private static JsonObject get(String url) {
		try {
			HttpResponse<String> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
					.header("User-Agent", "NocturneClient").GET().build(), HttpResponse.BodyHandlers.ofString());
			if (r.statusCode() == 204 || r.statusCode() == 404) return null;
			if (r.statusCode() != 200) throw new SkinException("nocturne.skins.error.network", "HTTP " + r.statusCode());
			return JsonParser.parseString(r.body()).getAsJsonObject();
		} catch (IOException e) {
			throw new SkinException("nocturne.skins.error.network", e.toString());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new SkinException("nocturne.skins.error.network", e.toString());
		}
	}
}
