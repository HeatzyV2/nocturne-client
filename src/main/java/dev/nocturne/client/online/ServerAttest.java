package dev.nocturne.client.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.nocturne.client.core.Nocturne;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Proves to a server plugin that this is the real Nocturne mod on a Mojang-verified account.
 * The server sends {@code nocturne:challenge} (a fresh hex nonce); we ask the Nocturne backend to sign it
 * ({@code POST /api/attest}) and answer {@code nocturne:proof}. The plugin checks the Ed25519 signature with the
 * backend's public key. An empty signature means "Nocturne, but unverified" (offline account, backend down).
 */
public final class ServerAttest {
	private static final Pattern NONCE = Pattern.compile("[0-9a-f]{32,128}");
	/** A hostile server must not turn us into a backend hammer. */
	private static final long MIN_GAP_MS = 5_000L;
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Nocturne-Attest");
		t.setDaemon(true);
		return t;
	});
	private static volatile long last;

	public record Challenge(String nonce) implements CustomPacketPayload {
		public static final Type<Challenge> TYPE = new Type<>(Identifier.fromNamespaceAndPath("nocturne", "challenge"));
		public static final StreamCodec<FriendlyByteBuf, Challenge> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Challenge::nonce, Challenge::new);

		@Override
		public Type<Challenge> type() {
			return TYPE;
		}
	}

	public record Proof(long exp, String sig, String version) implements CustomPacketPayload {
		public static final Type<Proof> TYPE = new Type<>(Identifier.fromNamespaceAndPath("nocturne", "proof"));
		public static final StreamCodec<FriendlyByteBuf, Proof> CODEC = StreamCodec.composite(
				ByteBufCodecs.LONG, Proof::exp, ByteBufCodecs.STRING_UTF8, Proof::sig, ByteBufCodecs.STRING_UTF8, Proof::version, Proof::new);

		@Override
		public Type<Proof> type() {
			return TYPE;
		}
	}

	private ServerAttest() {
	}

	public static void register() {
		try {
			PayloadTypeRegistry.playS2C().register(Challenge.TYPE, Challenge.CODEC);
			PayloadTypeRegistry.playC2S().register(Proof.TYPE, Proof.CODEC);
			ClientPlayNetworking.registerGlobalReceiver(Challenge.TYPE, (payload, context) -> onChallenge(payload.nonce()));
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Nocturne server verification unavailable: {}", e.toString());
		}
	}

	private static void onChallenge(String nonce) {
		long now = System.currentTimeMillis();
		if (!NONCE.matcher(nonce).matches() || now - last < MIN_GAP_MS) return;
		last = now;
		IO.execute(() -> {
			long exp = 0;
			String sig = "";
			try {
				JsonObject body = new JsonObject();
				body.addProperty("nonce", nonce);
				Backend.Response r = Backend.post("/api/attest", body, true);
				JsonElement j = r.ok() ? r.json() : null;
				if (j != null && j.isJsonObject()) {
					exp = j.getAsJsonObject().get("exp").getAsLong();
					sig = j.getAsJsonObject().get("sig").getAsString();
				} else {
					Nocturne.LOG.info("Nocturne server verification refused (HTTP {})", r.status());
				}
			} catch (RuntimeException e) {
				Nocturne.LOG.debug("Nocturne server verification: {}", e.toString());
			}
			Proof proof = new Proof(exp, sig, Nocturne.get() == null ? "dev" : Nocturne.get().version());
			Minecraft mc = Minecraft.getInstance();
			mc.execute(() -> {
				if (mc.getConnection() != null) ClientPlayNetworking.send(proof);
			});
		});
	}
}
