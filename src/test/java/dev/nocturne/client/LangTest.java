package dev.nocturne.client;

import dev.nocturne.client.i18n.Lang;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class LangTest {
	@Test
	void frenchCoversEveryEnglishKey() {
		assertTrue(Lang.englishSize() > 100);
		assertEquals(Set.of(), Lang.missingFrench());
	}

	@Test
	void everyLiteralKeyInTheSourcesExists() throws IOException {
		Pattern literal = Pattern.compile("\"(nocturne\\.[a-z0-9_.]*[a-z0-9_])\"");
		try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
			for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
				Matcher m = literal.matcher(Files.readString(file));
				while (m.find()) {
					String key = m.group(1);
					// Prefixes used to build keys ("nocturne.module." + id) are not keys themselves.
					boolean prefix = key.equals("nocturne") || Files.readString(file).contains("\"" + key + ".\"");
					if (!prefix && !key.endsWith(".")) assertTrue(Lang.has(key) || isGroupPrefix(key), key + " in " + file);
				}
			}
		}
	}

	private static boolean isGroupPrefix(String key) {
		// SettingGroup translation prefixes such as "nocturne.hud", the self-test system properties and the online service address.
		return Set.of("nocturne.hud", "nocturne.appearance", "nocturne.preferences", "nocturne.uitest", "nocturne.worldtest", "nocturne.perftest", "nocturne.api").contains(key);
	}

	@Test
	void formattingIsSafe() {
		Lang.select(Lang.Language.FRENCH, "fr_fr");
		assertEquals("Profil « A » chargé", Lang.t("nocturne.profile.loaded", "A"));
		assertEquals("missing.key", Lang.t("missing.key"));
		Lang.select(Lang.Language.ENGLISH, "en_us");
		assertEquals("Profile “A” loaded", Lang.t("nocturne.profile.loaded", "A"));
	}
}
