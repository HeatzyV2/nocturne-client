package dev.nocturne.client.account;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.ProfileResult;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import com.mojang.util.UndashedUuid;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.mixin.MinecraftSessionAccessor;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.core.UUIDUtil;
import net.minecraft.util.Util;

/**
 * Saved Minecraft accounts (Microsoft and offline) and switching between them without restarting the game.
 *
 * <p>Microsoft sign-in uses the device code flow of the official Minecraft client id: the player types a code on
 * microsoft.com/link, the game never sees the password. Only the Microsoft refresh token is stored, in
 * {@code config/nocturne/accounts.json}; the Minecraft access token is rebuilt from it on every switch.</p>
 */
public final class Accounts {
	public enum Type { MICROSOFT, OFFLINE }

	public record Account(Type type, String name, UUID uuid, String refreshToken) {
	}

	public record DeviceCode(String userCode, String verificationUri) {
	}

	/** A failure the player can read: {@code key} is a lang key, {@code detail} an optional raw detail. */
	public static final class AccountException extends RuntimeException {
		public final String key;

		AccountException(String key, String detail) {
			super(detail == null ? key : key + ": " + detail);
			this.key = key;
		}
	}

	private static final String CLIENT_ID = "00000000402b5328";
	private static final String SCOPE = "service::user.auth.xboxlive.com::MBI_SSL";
	private static final String LIVE = "https://login.live.com/";
	private static final Pattern OFFLINE_NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	private static final List<Account> ACCOUNTS = new CopyOnWriteArrayList<>();
	private static boolean loaded;

	private Accounts() {
	}

	public static synchronized List<Account> list() {
		if (!loaded) {
			loaded = true;
			ACCOUNTS.addAll(read());
		}
		return List.copyOf(ACCOUNTS);
	}

	public static boolean validOfflineName(String name) {
		return name != null && OFFLINE_NAME.matcher(name).matches();
	}

	/** The saved Microsoft account of the player currently signed in, if any: needed to reload the session. */
	public static Optional<Account> currentMicrosoft() {
		UUID current = Minecraft.getInstance().getUser().getProfileId();
		return list().stream().filter(a -> a.type() == Type.MICROSOFT && a.uuid().equals(current)).findFirst();
	}

	public static boolean isCurrent(Account account) {
		User user = Minecraft.getInstance().getUser();
		return account.uuid().equals(user.getProfileId()) && account.name().equalsIgnoreCase(user.getName());
	}

	public static synchronized void remove(Account account) {
		list();
		ACCOUNTS.removeIf(a -> a.uuid().equals(account.uuid()) && a.type() == account.type());
		write();
	}

	/** Adds (or updates) an offline account and switches to it. Main thread. */
	public static void useOffline(String name) {
		if (!validOfflineName(name)) throw new AccountException("nocturne.accounts.error.name", null);
		Account account = new Account(Type.OFFLINE, name, UUIDUtil.createOfflinePlayerUUID(name), null);
		save(account);
		applyOffline(account);
	}

	/** Signs a new Microsoft account in with a device code, saves it and switches to it. */
	public static CompletableFuture<Account> addMicrosoft(Consumer<DeviceCode> onCode) {
		return CompletableFuture.supplyAsync(() -> {
			JsonObject code = form(LIVE + "oauth20_connect.srf", Map.of("client_id", CLIENT_ID, "scope", SCOPE, "response_type", "device_code"));
			if (!code.has("device_code")) throw new AccountException("nocturne.accounts.error.microsoft", describe(code));
			onCode.accept(new DeviceCode(code.get("user_code").getAsString(), code.get("verification_uri").getAsString()));
			long interval = Math.max(2, code.has("interval") ? code.get("interval").getAsLong() : 5) * 1000L;
			long deadline = System.currentTimeMillis() + (code.has("expires_in") ? code.get("expires_in").getAsLong() : 900) * 1000L;
			while (System.currentTimeMillis() < deadline) {
				sleep(interval);
				JsonObject token = form(LIVE + "oauth20_token.srf", Map.of("client_id", CLIENT_ID,
						"grant_type", "urn:ietf:params:oauth:grant-type:device_code", "device_code", code.get("device_code").getAsString()));
				if (token.has("access_token")) return signIn(token);
				String error = token.has("error") ? token.get("error").getAsString() : "";
				if (error.equals("slow_down")) interval += 5000L;
				else if (!error.equals("authorization_pending")) throw new AccountException("nocturne.accounts.error.microsoft", describe(token));
			}
			throw new AccountException("nocturne.accounts.error.expired", null);
		}, Util.nonCriticalIoPool());
	}

	/** Switches to a saved account; Microsoft accounts get a fresh token first. */
	public static CompletableFuture<Account> switchTo(Account account) {
		if (account.type() == Type.OFFLINE) {
			return CompletableFuture.supplyAsync(() -> {
				applyOffline(account);
				return account;
			}, Minecraft.getInstance());
		}
		return CompletableFuture.supplyAsync(() -> {
			JsonObject token = form(LIVE + "oauth20_token.srf", Map.of("client_id", CLIENT_ID, "scope", SCOPE,
					"grant_type", "refresh_token", "redirect_uri", LIVE + "oauth20_desktop.srf", "refresh_token", account.refreshToken()));
			if (!token.has("access_token")) throw new AccountException("nocturne.accounts.error.expired", describe(token));
			return signIn(token);
		}, Util.nonCriticalIoPool());
	}

	// ------------------------------------------------------------------ Microsoft → Minecraft

	/** Xbox Live, XSTS, then Minecraft services; saves the account and applies the session. */
	private static Account signIn(JsonObject msToken) {
		JsonObject xbl = new JsonObject();
		JsonObject xblProps = new JsonObject();
		xblProps.addProperty("AuthMethod", "RPS");
		xblProps.addProperty("SiteName", "user.auth.xboxlive.com");
		xblProps.addProperty("RpsTicket", msToken.get("access_token").getAsString());
		xbl.add("Properties", xblProps);
		xbl.addProperty("RelyingParty", "http://auth.xboxlive.com");
		xbl.addProperty("TokenType", "JWT");
		JsonObject xblAnswer = json("https://user.auth.xboxlive.com/user/authenticate", xbl, null);
		if (!xblAnswer.has("Token")) throw new AccountException("nocturne.accounts.error.xbox", describe(xblAnswer));

		JsonObject xsts = new JsonObject();
		JsonObject xstsProps = new JsonObject();
		xstsProps.addProperty("SandboxId", "RETAIL");
		JsonArray tokens = new JsonArray();
		tokens.add(xblAnswer.get("Token").getAsString());
		xstsProps.add("UserTokens", tokens);
		xsts.add("Properties", xstsProps);
		xsts.addProperty("RelyingParty", "rp://api.minecraftservices.com/");
		xsts.addProperty("TokenType", "JWT");
		JsonObject xstsAnswer = json("https://xsts.auth.xboxlive.com/xsts/authorize", xsts, null);
		if (!xstsAnswer.has("Token")) {
			// 2148916233: no Xbox profile yet; 2148916238: child account without family consent.
			String xerr = xstsAnswer.has("XErr") ? xstsAnswer.get("XErr").getAsString() : "";
			throw new AccountException(xerr.equals("2148916233") ? "nocturne.accounts.error.no_xbox"
					: xerr.equals("2148916238") ? "nocturne.accounts.error.child" : "nocturne.accounts.error.xbox", describe(xstsAnswer));
		}
		String uhs = xstsAnswer.getAsJsonObject("DisplayClaims").getAsJsonArray("xui").get(0).getAsJsonObject().get("uhs").getAsString();

		JsonObject mc = new JsonObject();
		mc.addProperty("identityToken", "XBL3.0 x=" + uhs + ";" + xstsAnswer.get("Token").getAsString());
		JsonObject mcAnswer = json("https://api.minecraftservices.com/authentication/login_with_xbox", mc, null);
		if (!mcAnswer.has("access_token")) throw new AccountException("nocturne.accounts.error.minecraft", describe(mcAnswer));
		String access = mcAnswer.get("access_token").getAsString();

		JsonObject profile = json("https://api.minecraftservices.com/minecraft/profile", null, access);
		if (!profile.has("id") || !profile.has("name")) throw new AccountException("nocturne.accounts.error.no_minecraft", describe(profile));
		UUID uuid = UndashedUuid.fromStringLenient(profile.get("id").getAsString());
		String name = profile.get("name").getAsString();
		String refresh = msToken.has("refresh_token") ? msToken.get("refresh_token").getAsString() : null;
		Account account = new Account(Type.MICROSOFT, name, uuid, refresh);
		if (refresh != null) save(account);
		applyMicrosoft(new User(name, uuid, access, Optional.empty(), Optional.of(CLIENT_ID)));
		return account;
	}

	// ------------------------------------------------------------------ session swap

	private static void applyOffline(Account account) {
		apply(new User(account.name(), account.uuid(), "0", Optional.empty(), Optional.empty()), UserApiService.OFFLINE,
				ProfileKeyPairManager.EMPTY_KEY_MANAGER, null);
	}

	/** Runs off the render thread: building the user API service may touch the network. */
	private static void applyMicrosoft(User user) {
		Minecraft mc = Minecraft.getInstance();
		UserApiService api = new YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(user.getAccessToken());
		ProfileKeyPairManager keys = ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath());
		// Fetched here, off the render thread: the main menu joins this future to draw the skin.
		ProfileResult profile = mc.services().sessionService().fetchProfile(user.getProfileId(), true);
		mc.submit(() -> apply(user, api, keys, profile)).join();
	}

	/** Replaces every piece of the game that captured the old session at startup and matters for playing. */
	private static void apply(User user, UserApiService api, ProfileKeyPairManager keys, ProfileResult profile) {
		Minecraft mc = Minecraft.getInstance();
		MinecraftSessionAccessor access = (MinecraftSessionAccessor) mc;
		access.nocturne$setUser(user);
		access.nocturne$setUserApiService(api);
		access.nocturne$setProfileKeyPairManager(keys);
		access.nocturne$setReportingContext(ReportingContext.create(ReportEnvironment.local(), api));
		access.nocturne$setProfileFuture(CompletableFuture.completedFuture(profile));
		access.nocturne$setUserPropertiesFuture(CompletableFuture.supplyAsync(() -> {
			try {
				return api.fetchProperties();
			} catch (Exception e) {
				return UserApiService.OFFLINE_PROPERTIES;
			}
		}, Util.nonCriticalIoPool()));
		Nocturne.LOG.info("Switched account to {}", user.getName());
	}

	// ------------------------------------------------------------------ HTTP

	private static JsonObject form(String url, Map<String, String> fields) {
		String body = fields.entrySet().stream()
				.map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
				.collect(Collectors.joining("&"));
		return send(HttpRequest.newBuilder(URI.create(url)).header("Content-Type", "application/x-www-form-urlencoded")
				.POST(HttpRequest.BodyPublishers.ofString(body)));
	}

	private static JsonObject json(String url, JsonObject body, String bearer) {
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url)).header("Accept", "application/json");
		if (bearer != null) b.header("Authorization", "Bearer " + bearer);
		if (body == null) b.GET();
		else b.header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body.toString()));
		return send(b);
	}

	/** The JSON answer whatever the status (errors carry their reason in it); an empty object when there is none. */
	private static JsonObject send(HttpRequest.Builder request) {
		try {
			HttpResponse<String> r = HTTP.send(request.timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
			JsonElement parsed = r.body() == null || r.body().isBlank() ? null : JsonParser.parseString(r.body());
			JsonObject out = parsed != null && parsed.isJsonObject() ? parsed.getAsJsonObject() : new JsonObject();
			out.addProperty("_status", r.statusCode());
			return out;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new AccountException("nocturne.accounts.error.network", null);
		} catch (IOException | RuntimeException e) {
			throw new AccountException("nocturne.accounts.error.network", e.getClass().getSimpleName());
		}
	}

	private static String describe(JsonObject answer) {
		for (String k : new String[] {"error_description", "errorMessage", "error", "Message", "XErr"}) {
			if (answer.has(k) && answer.get(k).isJsonPrimitive()) return answer.get(k).getAsString();
		}
		return "HTTP " + (answer.has("_status") ? answer.get("_status").getAsInt() : 0);
	}

	private static void sleep(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new AccountException("nocturne.accounts.error.network", null);
		}
	}

	// ------------------------------------------------------------------ storage

	private static Path file() {
		return Nocturne.get().root().resolve("accounts.json");
	}

	private static synchronized void save(Account account) {
		list();
		ACCOUNTS.removeIf(a -> a.uuid().equals(account.uuid()) && a.type() == account.type());
		ACCOUNTS.add(account);
		write();
	}

	private static List<Account> read() {
		List<Account> out = new ArrayList<>();
		Path file = file();
		if (!Files.isRegularFile(file)) return out;
		try {
			JsonArray array = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("accounts");
			for (JsonElement e : array) {
				try {
					JsonObject o = e.getAsJsonObject();
					Type type = Type.valueOf(o.get("type").getAsString());
					String name = o.get("name").getAsString();
					String refresh = o.has("refresh") ? o.get("refresh").getAsString() : null;
					if (type == Type.OFFLINE && !validOfflineName(name)) continue;
					if (type == Type.MICROSOFT && (refresh == null || refresh.isBlank())) continue;
					out.add(new Account(type, name, UUID.fromString(o.get("uuid").getAsString()), refresh));
				} catch (RuntimeException ignored) {
					// one bad entry must not cost the others
				}
			}
		} catch (IOException | RuntimeException e) {
			Nocturne.LOG.warn("Ignoring unreadable accounts.json", e);
		}
		return out;
	}

	private static void write() {
		JsonArray array = new JsonArray();
		for (Account a : ACCOUNTS) {
			JsonObject o = new JsonObject();
			o.addProperty("type", a.type().name());
			o.addProperty("name", a.name());
			o.addProperty("uuid", a.uuid().toString());
			if (a.refreshToken() != null) o.addProperty("refresh", a.refreshToken());
			array.add(o);
		}
		JsonObject root = new JsonObject();
		root.add("accounts", array);
		Path file = file();
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling("accounts.json.tmp");
			Files.writeString(tmp, root.toString(), StandardCharsets.UTF_8);
			try {
				// Refresh tokens sign the player in: keep them readable by this user only where the OS allows it.
				Files.setPosixFilePermissions(tmp, PosixFilePermissions.fromString("rw-------"));
			} catch (UnsupportedOperationException | IOException ignored) {
			}
			Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (IOException e) {
			Nocturne.LOG.warn("Could not save accounts.json", e);
		}
	}
}
