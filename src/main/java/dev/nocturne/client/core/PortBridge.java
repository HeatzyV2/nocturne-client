package dev.nocturne.client.core;

import dev.nocturne.client.config.NocturneClientConfig;

/**
 * Keeps the modules ported from Nocturne Client 1.1 and Nocturne's own equivalents from stacking: while the
 * ported version of a feature is enabled, Nocturne's version steps aside. Any failure reads as "not enabled",
 * so Nocturne's own module keeps working.
 */
public final class PortBridge {
	private PortBridge() {
	}

	private static NocturneClientConfig config() {
		try {
			return NocturneClientConfig.getInstance();
		} catch (RuntimeException | LinkageError e) {
			return null;
		}
	}

	public static boolean blockOutline() {
		NocturneClientConfig c = config();
		return c != null && c.isBlockOutlineEnabled();
	}

	public static boolean crosshair() {
		NocturneClientConfig c = config();
		return c != null && c.isCrosshairEnabled();
	}

	public static boolean knife() {
		NocturneClientConfig c = config();
		return c != null && c.isCustomKnifeEnabled();
	}
}
