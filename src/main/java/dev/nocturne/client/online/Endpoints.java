package dev.nocturne.client.online;

import dev.nocturne.client.core.Nocturne;

/**
 * Where the Nocturne online service lives. The Nocturne launcher passes it to the game with
 * {@code -Dnocturne.api=<url>}; a developer can also set the {@code NOCTURNE_API} environment variable.
 * Without either (or with {@code off}) everything online is switched off and the mod works fully offline.
 */
public final class Endpoints {
	private static volatile String api = resolve();

	private Endpoints() {
	}

	/** Backend base URL without trailing slash, or null when the online service is off. */
	public static String api() {
		return api;
	}

	public static boolean enabled() {
		return api != null;
	}

	/** Test support. */
	static void override(String url) {
		api = url;
	}

	private static String resolve() {
		String v = System.getProperty("nocturne.api");
		if (v == null || v.isBlank()) v = System.getenv("NOCTURNE_API");
		if (v == null || v.isBlank() || "off".equalsIgnoreCase(v.trim())) {
			Nocturne.LOG.info("Nocturne online service off (no -Dnocturne.api)");
			return null;
		}
		v = v.trim();
		while (v.endsWith("/")) v = v.substring(0, v.length() - 1);
		boolean local = v.startsWith("http://localhost") || v.startsWith("http://127.0.0.1");
		if (!v.startsWith("https://") && !local) {
			// Game tokens go through it: plain HTTP is only accepted on this machine.
			Nocturne.LOG.warn("Ignoring nocturne.api {}: https:// required", v);
			return null;
		}
		Nocturne.LOG.info("Nocturne online service: {}", v);
		return v;
	}
}
