package dev.nocturne.client.core;

import dev.nocturne.client.config.ConfigManager;
import dev.nocturne.client.config.ProfileCodec;
import dev.nocturne.client.hud.HudManager;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.KeybindManager;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.Modules;
import dev.nocturne.client.module.setting.SettingGroup;
import dev.nocturne.client.profile.ProfileManager;
import dev.nocturne.client.ui.Notifications;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The client's composition root. Services are created here, explicitly wired, and exposed through accessors.
 * {@link #get()} exists only for the few entry points Minecraft calls into (mixins, the HUD layer).
 */
public final class Nocturne {
	public static final String MOD_ID = "nocturne";
	public static final Logger LOG = LoggerFactory.getLogger("Nocturne");
	private static Nocturne instance;

	private final String version;
	private final Path root;
	private final EventBus bus = new EventBus();
	private final Appearance appearance = new Appearance();
	private final Preferences preferences = new Preferences();
	private final ModuleManager modules = new ModuleManager(bus);
	private final KeybindManager keybinds = new KeybindManager(bus);
	private final HudManager hud = new HudManager(modules, appearance);
	private final Notifications notifications = new Notifications();
	private final ProfileManager profiles;
	private final ConfigManager config;
	private final LastSession lastSession;

	Nocturne(String version) {
		this.version = version;
		this.root = FabricLoader.getInstance().getConfigDir().resolve(MOD_ID);
		Map<String, SettingGroup> groups = new LinkedHashMap<>();
		groups.put("appearance", appearance);
		groups.put("preferences", preferences);
		ProfileCodec codec = new ProfileCodec(modules, groups, version);
		this.profiles = new ProfileManager(root, codec, LOG::warn);
		this.config = new ConfigManager(profiles, LOG::warn);
		this.lastSession = new LastSession(root);
	}

	public static Nocturne get() {
		return instance;
	}

	static void install(Nocturne nocturne) {
		instance = nocturne;
	}

	void initialize() {
		Modules.registerAll(modules);
		for (Module module : modules.all()) keybinds.registerModule(module);
		hud.initialize();

		modules.addListener(new Module.ModuleListener() {
			@Override
			public void onToggled(Module module) {
				config.markDirty();
			}

			@Override
			public void onSettingsChanged(Module module) {
				config.markDirty();
			}
		});
		appearance.setChangeListener(config::markDirty);
		preferences.setChangeListener(config::markDirty);
		preferences.language.onChange(lang -> applyLanguage());
		preferences.autoSave.onChange(config::setAutoSave);
		keybinds.mirrorInControls("open", preferences.clickGuiKey);
		keybinds.mirrorInControls("hud_editor", preferences.hudEditorKey);
		keybinds.setToggleFeedback(module -> notifications.push(Lang.t(module.nameKey()),
				Lang.t(module.isEnabled() ? "nocturne.state.enabled" : "nocturne.state.disabled"), module.icon(),
				module.isEnabled() ? Theme.accent() : Theme.TEXT_SECONDARY));

	}

	/** Called once Minecraft has fully started: loads the active profile and starts the enabled modules. */
	void start() {
		// Defaults first, so a first launch (no profile yet) starts the modules that are on by default.
		for (Module module : modules.all()) if (module.defaultEnabled()) safeEnable(module);
		config.runSuspended(() -> {
			try {
				ProfileManager.Result result = profiles.initialize();
				if (!result.success()) LOG.warn("Profile startup: {} ({})", result.messageKey(), result.argument());
			} catch (RuntimeException e) {
				LOG.error("Unexpected error while loading the configuration; defaults are used", e);
			}
		});
		appearance.applyAll();
		config.setAutoSave(preferences.autoSave.value());
		applyLanguage();
		keybinds.syncControls();
		reportMissingTranslations();
	}

	/** Development aid: names every visible setting without a label, once, in the log. */
	private void reportMissingTranslations() {
		java.util.List<String> missing = new java.util.ArrayList<>();
		java.util.List<SettingGroup> groups = new java.util.ArrayList<>(java.util.List.of(appearance, preferences));
		for (Module module : modules.all()) {
			if (!Lang.has(module.nameKey())) missing.add(module.nameKey());
			if (!Lang.has(module.descriptionKey())) missing.add(module.descriptionKey());
			groups.add(module.settings());
			if (module instanceof dev.nocturne.client.hud.HudModule hud) groups.add(hud.hud().settings);
		}
		for (SettingGroup group : groups) {
			for (var setting : group.all()) {
				if (setting.isHidden()) continue;
				if (!Lang.has(setting.translationKey()) && !Lang.has("nocturne.setting." + setting.id())) missing.add(setting.translationKey());
				if (setting instanceof dev.nocturne.client.module.setting.EnumSetting<?> e) {
					for (Object v : e.values()) {
						String key = dev.nocturne.client.module.setting.EnumSetting.labelKey((Enum<?>) v);
						if (!Lang.has(key) && !missing.contains(key)) missing.add(key);
					}
				}
			}
		}
		if (!missing.isEmpty()) LOG.warn("Missing translations: {}", missing);
		else LOG.info("Translations complete ({} keys)", Lang.englishSize());
	}

	private static void safeEnable(Module module) {
		try {
			module.setEnabled(true);
		} catch (RuntimeException e) {
			LOG.error("Module {} failed to enable", module.id(), e);
		}
	}

	public void applyLanguage() {
		Minecraft mc = Minecraft.getInstance();
		String game = mc != null && mc.options != null ? mc.options.languageCode : "en_us";
		Lang.select(preferences.language.value(), game);
	}

	/** Load a profile with dirty-tracking suspended, then re-apply cached appearance values. */
	public ProfileManager.Result loadProfile(String name) {
		ProfileManager.Result[] result = new ProfileManager.Result[1];
		config.runSuspended(() -> result[0] = profiles.load(name));
		appearance.applyAll();
		applyLanguage();
		return result[0];
	}

	public void shutdown() {
		config.flush();
		dev.nocturne.client.cosmos.Constellation.get().save(true);
		modules.disableAll();
	}

	public String version() {
		return version;
	}

	/** Where the player last played, for the main menu's resume card. */
	public LastSession lastSession() {
		return lastSession;
	}

	public Path root() {
		return root;
	}

	public EventBus bus() {
		return bus;
	}

	public Appearance appearance() {
		return appearance;
	}

	public Preferences preferences() {
		return preferences;
	}

	public ModuleManager modules() {
		return modules;
	}

	public KeybindManager keybinds() {
		return keybinds;
	}

	public HudManager hud() {
		return hud;
	}

	public Notifications notifications() {
		return notifications;
	}

	public ProfileManager profiles() {
		return profiles;
	}

	public ConfigManager config() {
		return config;
	}
}
