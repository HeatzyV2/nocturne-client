package dev.nocturne.client.module.visual.knife;

/** Colour variants of the CS knives: the factory texture, then the 13 Lumen finishes ({@code knives/finishes/<knife>-<n>.png}). */
public enum KnifeSkin {
	FACTORY,
	AMETHYST_MARBLE,
	BLACKOUT,
	SOLAR_FADE,
	DAMASCUS,
	CARBON_WEAVE,
	CRIMSON_WEB,
	AURORA,
	PORCELAIN,
	CIRCUIT,
	OBSIDIAN_GOLD,
	ICE_FRACTURE,
	BRONZE_PATINA,
	EMBER;

	public String texture(CsKnife knife) {
		return this == FACTORY ? "knives/" + knife.asset + "-color.png" : "knives/finishes/" + knife.asset + "-" + ordinal() + ".png";
	}
}
