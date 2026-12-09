package dev.nocturne.client.ui.typography;

/** Interface typefaces bundled with Nocturne (both SIL Open Font License 1.1). */
public enum FontFamily {
	GEIST("geist"),
	INTER("inter");

	final String prefix;

	FontFamily(String prefix) {
		this.prefix = prefix;
	}
}
