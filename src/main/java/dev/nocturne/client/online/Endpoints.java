package dev.nocturne.client.online;

import dev.nocturne.client.core.Nocturne;

/**
 * Where the Nocturne online service lives: {@link #DEFAULT_API} unless {@code -Dnocturne.api=<url>} (set by the
 * Nocturne launcher) or the {@code NOCTURNE_API} environment variable says otherwise. {@code off} switches
 * everything online off and the mod works fully offline; so does turning off the Nocturne Online module.
 */
public final class Endpoints {
	public static final String DEFAULT_API = "https://api.nocturneclient.fr";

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
		if (v == null || v.isBlank()) v = DEFAULT_API;
		if ("off".equalsIgnoreCase(v.trim())) {
			Nocturne.LOG.info("Nocturne online service off (nocturne.api=off)");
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
