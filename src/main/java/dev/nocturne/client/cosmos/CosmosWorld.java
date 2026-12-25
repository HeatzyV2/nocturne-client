package dev.nocturne.client.cosmos;

import dev.nocturne.client.ui.Icons;

/** The planets of the Nocturne menu, brought into the game. Each one is a sky, a material and a way to finish someone. */
public enum CosmosWorld {
	GALAXY(7, 0xFFFF8FC8, 0xFF8C7BFF, Finisher.BLACK_HOLE, Icons.SPARKLES),
	LAVA(6, 0xFFFF6A2A, 0xFFFFC850, Finisher.METEOR, Icons.FLAME),
	CRYSTAL(8, 0xFFC987FF, 0xFF9AD4FF, Finisher.SUPERNOVA, Icons.SPARKLES),
	OBSIDIAN(9, 0xFF9A55FF, 0xFFFFB24A, Finisher.BLACK_HOLE, Icons.TARGET),
	HOLOGRAM(10, 0xFF45D8FF, 0xFFB4F8FF, Finisher.CONSTELLATION, Icons.MONITOR);

	/** Number of this planet in {@code planet.fsh}. */
	public final int kind;
	public final int color, light;
	/** The execution this planet comes with. */
	public final Finisher finisher;
	public final char icon;

	CosmosWorld(int kind, int color, int light, Finisher finisher, char icon) {
		this.kind = kind;
		this.color = color;
		this.light = light;
		this.finisher = finisher;
		this.icon = icon;
	}

	/** {@code planet.fsh} leaves room around the globe for the rings of these two. */
	public float extent() {
		return this == GALAXY || this == HOLOGRAM ? 2f : 1.25f;
	}

	public String id() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

	/** Reads what another player shared; null when it is not a planet. */
	public static CosmosWorld byId(String id) {
		for (CosmosWorld world : values()) if (world.id().equals(id)) return world;
		return null;
	}
}
