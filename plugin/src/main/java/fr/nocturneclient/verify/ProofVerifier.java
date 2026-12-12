package fr.nocturneclient.verify;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/** Wire format and Ed25519 check of the Nocturne proof, kept free of Bukkit so it can be unit-tested. */
public final class ProofVerifier {
	/** A proof may not claim to live longer than this (the backend issues 60 s). */
	static final long MAX_LIFETIME_MS = 120_000L;
	private static final SecureRandom RNG = new SecureRandom();

	private final PublicKey key;

	public ProofVerifier(String base64Spki) throws GeneralSecurityException {
		key = KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(base64Spki.trim())));
	}

	public record Proof(long exp, String sig, String version) {
	}

	public static String newNonce() {
		byte[] b = new byte[32];
		RNG.nextBytes(b);
		return HexFormat.of().formatHex(b);
	}

	/** Must match the backend's attestMessage() byte for byte. */
	static byte[] message(UUID player, String nonce, long exp) {
		String uuid = player.toString().replace("-", "").toLowerCase();
		return ("nocturne-attest:v1\n" + uuid + "\n" + nonce + "\n" + exp).getBytes(StandardCharsets.UTF_8);
	}

	public boolean verify(UUID player, String nonce, Proof proof, long now) {
		if (proof.sig().isEmpty() || proof.exp() < now || proof.exp() > now + MAX_LIFETIME_MS) return false;
		try {
			Signature s = Signature.getInstance("Ed25519");
			s.initVerify(key);
			s.update(message(player, nonce, proof.exp()));
			return s.verify(Base64.getDecoder().decode(proof.sig()));
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			return false;
		}
	}

	// Minecraft wire format: strings are VarInt length + UTF-8, longs are 8 bytes big-endian.

	public static byte[] encodeChallenge(String nonce) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		writeString(out, nonce);
		return out.toByteArray();
	}

	public static Proof decodeProof(byte[] data) throws IOException {
		DataInputStream in = new DataInputStream(new ByteArrayInputStream(data));
		long exp = in.readLong();
		return new Proof(exp, readString(in, 512), readString(in, 64));
	}

	static void writeString(ByteArrayOutputStream out, String s) {
		byte[] b = s.getBytes(StandardCharsets.UTF_8);
		int v = b.length;
		while ((v & ~0x7F) != 0) {
			out.write((v & 0x7F) | 0x80);
			v >>>= 7;
		}
		out.write(v);
		out.writeBytes(b);
	}

	static String readString(DataInputStream in, int maxBytes) throws IOException {
		int len = 0;
		for (int shift = 0; ; shift += 7) {
			if (shift > 28) throw new IOException("VarInt too long");
			int b = in.readUnsignedByte();
			len |= (b & 0x7F) << shift;
			if ((b & 0x80) == 0) break;
		}
		if (len < 0 || len > maxBytes) throw new IOException("string too long: " + len);
		return new String(in.readNBytes(len), StandardCharsets.UTF_8);
	}
}
