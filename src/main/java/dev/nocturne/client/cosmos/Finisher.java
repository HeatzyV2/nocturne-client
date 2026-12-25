package dev.nocturne.client.cosmos;

/** How someone you killed leaves. Times in seconds; the short one is for fights with several players. */
public enum Finisher {
	BLACK_HOLE(1.25f, 0.65f),
	SUPERNOVA(1.15f, 0.6f),
	CONSTELLATION(1.7f, 0.7f),
	METEOR(1.2f, 0.7f);

	public final float seconds, shortSeconds;

	Finisher(float seconds, float shortSeconds) {
		this.seconds = seconds;
		this.shortSeconds = shortSeconds;
	}
}
