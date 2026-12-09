package dev.nocturne.client.module.ported;

import dev.nocturne.client.NocturneClientMod;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.setting.Setting;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Drives the features ported from Nocturne Client 1.1 from Nocturne's own modules. Each bound module pushes its
 * state (enabled + settings) into the ported configuration whenever it is toggled or a setting changes, so the
 * ClickGUI is the only place these features are configured. A failing push is logged and never crashes the game.
 */
public final class PortedSync {
	private static final Map<Module, Runnable> BINDINGS = new LinkedHashMap<>();
	private static final Map<Module, Runnable> TICKS = new LinkedHashMap<>();
	private static boolean synced;

	private PortedSync() {
	}

	/** Call at the end of the module's constructor, after every setting is declared. */
	public static void bind(Module module, Runnable apply) {
		BINDINGS.put(module, apply);
		for (Setting<?> setting : module.settings().all()) setting.onChange(v -> run(module));
	}

	/** Optional per-tick work, only while the module is enabled. */
	public static void tick(Module module, Runnable tick) {
		TICKS.put(module, tick);
	}

	public static void install(ModuleManager manager) {
		manager.addListener(new Module.ModuleListener() {
			@Override
			public void onToggled(Module module) {
				run(module);
			}

			@Override
			public void onSettingsChanged(Module module) {
			}
		});
	}

	/** Every client tick: the first one pushes every module once (profile values, disabled modules included). */
	public static void onClientTick() {
		if (!synced) {
			synced = true;
			for (Module module : BINDINGS.keySet()) run(module);
		}
		for (Map.Entry<Module, Runnable> e : TICKS.entrySet()) {
			if (!e.getKey().isEnabled()) continue;
			try {
				e.getValue().run();
			} catch (RuntimeException | LinkageError ex) {
				NocturneClientMod.LOGGER.error("Ported module {} tick failed", e.getKey().id(), ex);
			}
		}
	}

	static void run(Module module) {
		Runnable apply = BINDINGS.get(module);
		if (apply == null) return;
		try {
			apply.run();
		} catch (RuntimeException | LinkageError e) {
			NocturneClientMod.LOGGER.error("Ported module {} could not apply its settings", module.id(), e);
		}
	}
}
