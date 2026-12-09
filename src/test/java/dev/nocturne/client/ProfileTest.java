package dev.nocturne.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.nocturne.client.config.ConfigMigration;
import dev.nocturne.client.config.ProfileCodec;
import dev.nocturne.client.config.ProfileFormat;
import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.setting.SettingGroup;
import dev.nocturne.client.profile.ProfileManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class ProfileTest {
	@TempDir
	Path root;
	ModuleManager modules;
	TestModules.Sample sample;
	SettingGroup prefs;
	ProfileManager profiles;
	final List<String> log = new ArrayList<>();

	@BeforeEach
	void setUp() {
		modules = new ModuleManager(new EventBus());
		sample = modules.register(new TestModules.Sample("sample"));
		prefs = new SettingGroup("prefs");
		prefs.bool("notifications", true);
		profiles = new ProfileManager(root, new ProfileCodec(modules, Map.of("preferences", prefs), "test"), log::add);
	}

	@Test
	void firstLaunchCreatesDefault() {
		assertTrue(profiles.initialize().success());
		assertEquals(ProfileManager.DEFAULT_PROFILE, profiles.active());
		assertTrue(Files.exists(root.resolve("profiles/Default.json")));
	}

	@Test
	void saveAndLoadRestoresState() {
		profiles.initialize();
		sample.setEnabled(true);
		sample.amount.set(9.0);
		assertTrue(profiles.saveActive().success());
		assertTrue(profiles.create("PvP").success());
		assertTrue(profiles.load("PvP").success());
		assertFalse(sample.isEnabled(), "a new profile starts from defaults");
		assertEquals(5, sample.amount.value());
		assertTrue(profiles.load("Default").success());
		assertTrue(sample.isEnabled());
		assertEquals(9, sample.amount.value());
	}

	@Test
	void renameDuplicateDelete() {
		profiles.initialize();
		assertTrue(profiles.create("Alpha").success());
		assertFalse(profiles.create("alpha").success(), "names are case-insensitive");
		assertFalse(profiles.create("../evil").success(), "path characters are rejected");
		assertTrue(profiles.rename("Alpha", "Beta").success());
		assertTrue(profiles.names().contains("Beta"));
		ProfileManager.Result copy = profiles.duplicate("Beta");
		assertTrue(copy.success());
		assertEquals("Beta copy", copy.argument());
		assertTrue(profiles.delete("Beta").success());
		assertFalse(profiles.names().contains("Beta"));
		profiles.delete("Beta copy");
		assertFalse(profiles.delete(profiles.active()).success(), "the last profile cannot be deleted");
	}

	@Test
	void exportImportRoundTrip() throws IOException {
		profiles.initialize();
		sample.amount.set(2.0);
		Path out = root.resolve("export/shared.json");
		assertTrue(profiles.export("Default", out).success());
		ProfileManager.Result imported = profiles.importFile(out);
		assertTrue(imported.success());
		assertEquals("Default 2", imported.argument());
		sample.amount.set(8.0);
		profiles.load("Default 2");
		assertEquals(2, sample.amount.value());
	}

	@Test
	void importRejectsGarbageAndOversizedFiles() throws IOException {
		profiles.initialize();
		Path junk = root.resolve("junk.json");
		Files.writeString(junk, "{ this is not json");
		assertFalse(profiles.importFile(junk).success());
		Path wrong = root.resolve("wrong.json");
		Files.writeString(wrong, "{\"format\":\"something-else\",\"schema\":1}");
		assertFalse(profiles.importFile(wrong).success());
		Path big = root.resolve("big.json");
		Files.writeString(big, "{\"format\":\"nocturne-profile\",\"pad\":\"" + "x".repeat((int) ProfileFormat.MAX_FILE_BYTES) + "\"}");
		assertFalse(profiles.importFile(big).success());
	}

	@Test
	void corruptProfileIsQuarantinedAndDefaultsApply() throws IOException {
		profiles.initialize();
		sample.amount.set(9.0);
		profiles.saveActive();
		Files.writeString(root.resolve("profiles/Default.json"), "{broken");
		ProfileManager fresh = new ProfileManager(root, new ProfileCodec(modules, Map.of("preferences", prefs), "test"), log::add);
		assertDoesNotThrow(fresh::initialize);
		assertEquals(5, sample.amount.value());
		try (Stream<Path> files = Files.list(root.resolve("profiles"))) {
			assertTrue(files.anyMatch(p -> p.getFileName().toString().contains(".corrupt-")));
		}
	}

	@Test
	void namesAreValidatedAndSanitized() {
		assertTrue(ProfileFormat.isValidName("Ranked 1v1"));
		assertFalse(ProfileFormat.isValidName(" padded"));
		assertFalse(ProfileFormat.isValidName("a/b"));
		assertFalse(ProfileFormat.isValidName(".hidden"));
		assertFalse(ProfileFormat.isValidName("x".repeat(ProfileFormat.MAX_NAME_LENGTH + 1)));
		assertEquals("evil", ProfileFormat.sanitizeName("../evil"));
		assertEquals("Profile", ProfileFormat.sanitizeName("///"));
	}

	@Test
	void migrationFromSchemaZero() {
		JsonObject old = JsonParser.parseString("""
				{"format":"nocturne-profile","enabled_modules":["sample"],"module_settings":{"sample":{"amount":3}}}
				""").getAsJsonObject();
		JsonObject migrated = ConfigMigration.migrate(old);
		assertEquals(ConfigMigration.CURRENT_SCHEMA, ConfigMigration.schemaOf(migrated));
		JsonObject entry = migrated.getAsJsonObject("modules").getAsJsonObject("sample");
		assertTrue(entry.get("enabled").getAsBoolean());
		assertEquals(3, entry.getAsJsonObject("settings").get("amount").getAsInt());
		assertFalse(migrated.has("enabled_modules"));
		assertFalse(old.has("modules"), "the input is not modified");
		JsonObject future = JsonParser.parseString("{\"schema\": 99}").getAsJsonObject();
		assertThrows(IllegalArgumentException.class, () -> ConfigMigration.migrate(future));
	}
}
