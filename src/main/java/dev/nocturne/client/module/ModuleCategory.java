package dev.nocturne.client.module;

import java.util.Locale;

public enum ModuleCategory {
	COMBAT,
	VISUAL,
	UTILITY,
	CRYSTAL_PVP,
	ANCHOR_PVP;

	public String translationKey() {
		return "nocturne.category." + name().toLowerCase(Locale.ROOT);
	}
}
