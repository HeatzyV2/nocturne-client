package fr.nocturneclient.verify;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ProofVerifierTest {
	// Signed by Node with the backend's exact message format (launcher/backend/src/routes/attest.ts).
	static final String KEY = "MCowBQYDK2VwAyEADg8ZiK3LxnMaDzjkCl872t+kqBCXdi1A3R1T8y2R7Vg=";
	static final String SIG = "HKI3avNB5DyhzrPAEz3OvP8IOG+ceM5Jzr9joNdJg15CpXHrgwjkAMrJfhnmHWwvcFFiJnFpympMuhU9rcikBQ==";
	static final UUID PLAYER = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef");
	static final String NONCE = "ab".repeat(16);
	static final long EXP = 1_900_000_000_000L;

	@Test
	void acceptsBackendSignatureThroughTheWire() throws Exception {
		ByteArrayOutputStream raw = new ByteArrayOutputStream();
		new DataOutputStream(raw).writeLong(EXP);
		ProofVerifier.writeString(raw, SIG);
		ProofVerifier.writeString(raw, "1.0.2");
		ProofVerifier.Proof proof = ProofVerifier.decodeProof(raw.toByteArray());
		assertEquals("1.0.2", proof.version());
		assertTrue(new ProofVerifier(KEY).verify(PLAYER, NONCE, proof, EXP - 30_000));
	}

	@Test
	void rejectsWrongPlayerNonceExpiryOrEmpty() throws Exception {
		ProofVerifier v = new ProofVerifier(KEY);
		ProofVerifier.Proof proof = new ProofVerifier.Proof(EXP, SIG, "x");
		assertFalse(v.verify(UUID.randomUUID(), NONCE, proof, EXP - 30_000), "other player");
		assertFalse(v.verify(PLAYER, "cd".repeat(16), proof, EXP - 30_000), "other nonce");
		assertFalse(v.verify(PLAYER, NONCE, proof, EXP + 1), "expired");
		assertFalse(v.verify(PLAYER, NONCE, proof, EXP - ProofVerifier.MAX_LIFETIME_MS - 1), "lifetime too long");
		assertFalse(v.verify(PLAYER, NONCE, new ProofVerifier.Proof(EXP, "", "x"), EXP - 30_000), "empty");
		assertFalse(v.verify(PLAYER, NONCE, new ProofVerifier.Proof(EXP, "not base64!", "x"), EXP - 30_000), "garbage");
	}

	@Test
	void challengeIsVarIntPrefixedUtf8() {
		byte[] b = ProofVerifier.encodeChallenge(NONCE);
		assertEquals(33, b.length);
		assertEquals(32, b[0]);
	}
}
