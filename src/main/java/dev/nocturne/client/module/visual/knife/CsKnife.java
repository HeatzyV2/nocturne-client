package dev.nocturne.client.module.visual.knife;

/** The CS knives (Lumen models): each one is a CS2 mesh with its own clips, loaded from {@code knives/<asset>.ckm}. */
public enum CsKnife {
	KARAMBIT("karambit", "karambit"),
	BUTTERFLY("butterfly", "butterfly"),
	BAYONET("bayonet", "bayonet"),
	BOWIE("bowie", "bowie"),
	CLASSIC("classic", "css"),
	M9_BAYONET("m9", "m9"),
	FLIP("flip", "flip"),
	GUT("gut", "gut"),
	HUNTSMAN("huntsman", "tactical"),
	FALCHION("falchion", "falchion"),
	SHADOW_DAGGERS("shadow", "push"),
	NAVAJA("navaja", "navaja"),
	STILETTO("stiletto", "stiletto"),
	URSUS("ursus", "ursus"),
	TALON("talon", "talon"),
	SKELETON("skeleton", "skeleton"),
	NOMAD("nomad", "canis"),
	PARACORD("paracord", "cord"),
	SURVIVAL("survival", "outdoor"),
	KUKRI("kukri", "kukri"),
	DEFAULT_CT("default_ct", "default_ct"),
	DEFAULT_T("default_t", "default_t");

	/** File name of the mesh and textures. */
	public final String asset;
	/** Name of the sound cue bank in {@code audio-cues.json}. */
	public final String cues;

	CsKnife(String asset, String cues) {
		this.asset = asset;
		this.cues = cues;
	}
}
