package dev.nocturne.client.online;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.core.Nocturne;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandler;
import java.net.http.HttpResponse.BodyHandlers;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

/**
 * HTTP client for the Nocturne online service ({@link Endpoints#api()}).
 *
 * <p>Signing in never sends the Minecraft access token to Nocturne: the game proves its session to Mojang
 * ("join" with a random server id), then the backend asks Mojang whether that player joined
 * ({@code POST /api/auth/minecraft}) and hands back its own token. Calls go through circuit breakers so a
 * dead backend is not hammered. Every method blocks: call them off the render thread.
 */
public final class Backend {
	static final Gson GSON = new Gson();
	static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).followRedirects(HttpClient.Redirect.NORMAL).build();
	private static final String MOJANG_SESSION = "https://sessionserver.mojang.com";
	private static final SecureRandom RNG = new SecureRandom();
	private static final CircuitBreaker AVAILABILITY = new CircuitBreaker("Nocturne backend", 2, 15_000L, 600_000L);
	/** Each sign-in costs a Mojang call: back off hard. */
	private static final CircuitBreaker SESSION = new CircuitBreaker("Nocturne sign-in", 1, 30_000L, 900_000L);

	private static volatile String token;
	private static volatile long tokenExp;
	private static volatile UUID tokenUuid;

	private Backend() {
	}

	public record Response(int status, String body) {
		public boolean ok() {
			return status / 100 == 2;
		}

		public JsonElement json() {
			try {
				return body == null || body.isBlank() ? null : JsonParser.parseString(body);
			} catch (RuntimeException e) {
				return null;
			}
		}
	}

	private static final Response NO_ANSWER = new Response(0, null);

	public static boolean enabled() {
		return Endpoints.enabled();
	}

	public static Response get(String path, boolean authenticated) {
		HttpResponse<String> r = send(authenticated, t -> base(path, t).GET().build(), BodyHandlers.ofString());
		return r == null ? NO_ANSWER : new Response(r.statusCode(), r.body());
	}

	public static Response post(String path, Object body, boolean authenticated) {
		String json = body instanceof JsonElement e ? e.toString() : GSON.toJson(body);
		HttpResponse<String> r = send(authenticated,
				t -> base(path, t).header("Content-Type", "application/json").POST(BodyPublishers.ofString(json)).build(),
				BodyHandlers.ofString());
		return r == null ? NO_ANSWER : new Response(r.statusCode(), r.body());
	}

	/** Raw bytes (textures); null when missing or unreachable. */
	public static byte[] getBytes(String path, boolean authenticated) {
		HttpResponse<byte[]> r = send(authenticated, t -> base(path, t).timeout(Duration.ofSeconds(20)).GET().build(), BodyHandlers.ofByteArray());
		return r != null && r.statusCode() / 100 == 2 ? r.body() : null;
	}

	/** A request to the backend with the current token, for callers that stream (emotes). Null when signed out. */
	public static HttpRequest.Builder authorized(String path) {
		String t = session();
		return t == null ? null : base(path, t);
	}

	private interface RequestFactory {
		HttpRequest build(String token);
	}

	private static HttpRequest.Builder base(String path, String bearer) {
		HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(Endpoints.api() + path)).timeout(Duration.ofSeconds(8));
		b.header("User-Agent", "NocturneClient");
		if (bearer != null) b.header("Authorization", "Bearer " + bearer);
		return b;
	}

	/** Sends with breaker bookkeeping; on 401 drops the session and retries once with a fresh token. */
	private static <T> HttpResponse<T> send(boolean authenticated, RequestFactory factory, BodyHandler<T> handler) {
		if (!enabled()) return null;
		for (int attempt = 0; attempt < 2; attempt++) {
			String t = null;
			if (authenticated) {
				t = session();
				if (t == null) return null;
			}
			if (!AVAILABILITY.allow()) return null;
			HttpResponse<T> r = raw(factory.build(t), handler);
			if (r == null) return null;
			if (r.statusCode() != 401 || !authenticated || attempt == 1) return r;
			dropSession();
		}
		return null;
	}

	private static <T> HttpResponse<T> raw(HttpRequest request, BodyHandler<T> handler) {
		try {
			HttpResponse<T> r = HTTP.send(request, handler);
			if (r.statusCode() / 100 == 5 || r.statusCode() == 429) AVAILABILITY.failure("HTTP " + r.statusCode());
			else AVAILABILITY.success();
			return r;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			AVAILABILITY.release();
			return null;
		} catch (Exception e) {
			AVAILABILITY.failure(e.getClass().getSimpleName());
			return null;
		}
	}

	public static synchronized void dropSession() {
		token = null;
		tokenUuid = null;
	}

	/** Whether a backend token is held for the current account (no network). */
	public static boolean signedIn() {
		User user = Minecraft.getInstance().getUser();
		return token != null && user != null && user.getProfileId().equals(tokenUuid) && System.currentTimeMillis() < tokenExp;
	}

	/** Backend token for the current Minecraft account, opened on demand. Null if unavailable. */
	public static synchronized String session() {
		if (!enabled()) return null;
		User user = Minecraft.getInstance().getUser();
		if (user == null) return null;
		UUID uuid = user.getProfileId();
		long now = System.currentTimeMillis();
		if (token != null && now < tokenExp - 60_000L && uuid.equals(tokenUuid)) return token;

		String access = user.getAccessToken();
		// Offline accounts ("0" or empty token) cannot prove anything to Mojang.
		if (access == null || access.isBlank() || access.length() < 20 || AVAILABILITY.isOpen() || !SESSION.allow()) return null;

		String serverId = HexFormat.of().formatHex(randomBytes());
		JsonObject join = new JsonObject();
		join.addProperty("accessToken", access);
		join.addProperty("selectedProfile", uuid.toString().replace("-", ""));
		join.addProperty("serverId", serverId);
		try {
			HttpResponse<Void> jr = HTTP.send(HttpRequest.newBuilder(URI.create(MOJANG_SESSION + "/session/minecraft/join"))
					.timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json")
					.POST(BodyPublishers.ofString(join.toString())).build(), BodyHandlers.discarding());
			if (jr.statusCode() / 100 != 2) {
				SESSION.failure("Mojang join HTTP " + jr.statusCode());
				return null;
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			SESSION.release();
			return null;
		} catch (Exception e) {
			SESSION.failure("Mojang join " + e.getClass().getSimpleName());
			return null;
		}

		JsonObject login = new JsonObject();
		login.addProperty("username", user.getName());
		login.addProperty("uuid", uuid.toString().replace("-", ""));
		login.addProperty("serverId", serverId);
		if (!AVAILABILITY.allow()) {
			SESSION.release();
			return null;
		}
		HttpResponse<String> lr = raw(base("/api/auth/minecraft", null).header("Content-Type", "application/json")
				.POST(BodyPublishers.ofString(login.toString())).build(), BodyHandlers.ofString());
		if (lr == null) {
			SESSION.failure("backend unreachable");
			return null;
		}
		if (lr.statusCode() / 100 != 2) {
			SESSION.failure("/api/auth/minecraft HTTP " + lr.statusCode());
			return null;
		}
		try {
			JsonObject j = JsonParser.parseString(lr.body()).getAsJsonObject();
			token = j.get("token").getAsString();
			tokenExp = j.has("expiresAt") ? j.get("expiresAt").getAsLong() : now + 3_600_000L;
			tokenUuid = uuid;
			SESSION.success();
			Nocturne.LOG.info("Signed in to the Nocturne online service");
			return token;
		} catch (RuntimeException e) {
			SESSION.failure("unreadable sign-in answer");
			return null;
		}
	}

	private static byte[] randomBytes() {
		byte[] b = new byte[20];
		RNG.nextBytes(b);
		return b;
	}
}
