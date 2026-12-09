package dev.nocturne.client.module;

import dev.nocturne.client.core.EventBus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/** Registry of all modules. Owns their lifecycle and forwards state changes to interested services. */
public final class ModuleManager implements Module.ModuleListener {
	private final EventBus bus;
	private final Map<String, Module> modules = new LinkedHashMap<>();
	private final List<Module.ModuleListener> listeners = new CopyOnWriteArrayList<>();

	public ModuleManager(EventBus bus) {
		this.bus = bus;
	}

	public <M extends Module> M register(M module) {
		if (modules.containsKey(module.id())) throw new IllegalStateException("Duplicate module id " + module.id());
		module.attach(bus, this);
		modules.put(module.id(), module);
		return module;
	}

	public void addListener(Module.ModuleListener listener) {
		listeners.add(listener);
	}

	public Module get(String id) {
		return modules.get(id);
	}

	@SuppressWarnings("unchecked")
	public <M extends Module> M get(Class<M> type) {
		for (Module module : modules.values()) if (type.isInstance(module)) return (M) module;
		throw new IllegalArgumentException("No module of type " + type.getName());
	}

	public List<Module> all() {
		return Collections.unmodifiableList(new ArrayList<>(modules.values()));
	}

	public List<Module> byCategory(ModuleCategory category) {
		List<Module> list = new ArrayList<>();
		for (Module module : modules.values()) if (module.category() == category) list.add(module);
		return list;
	}

	public List<Module> favorites() {
		List<Module> list = new ArrayList<>();
		for (Module module : modules.values()) if (module.isFavorite()) list.add(module);
		return list;
	}

	/** Most recently toggled modules, newest first. */
	public List<Module> recent(int limit) {
		List<Module> list = new ArrayList<>();
		for (Module module : modules.values()) if (module.lastToggled() > 0) list.add(module);
		list.sort(Comparator.comparingLong(Module::lastToggled).reversed());
		return list.size() > limit ? list.subList(0, limit) : list;
	}

	public int enabledCount() {
		int n = 0;
		for (Module module : modules.values()) if (module.isToggleable() && module.isEnabled()) n++;
		return n;
	}

	public int toggleableCount() {
		int n = 0;
		for (Module module : modules.values()) if (module.isToggleable()) n++;
		return n;
	}

	/**
	 * Search by localised name and description. {@code translator} turns a translation key into display text so
	 * the search works in the selected language.
	 */
	public List<Module> search(String query, Function<String, String> translator) {
		String q = query.trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) return all();
		List<Module> nameMatches = new ArrayList<>();
		List<Module> descMatches = new ArrayList<>();
		for (Module module : modules.values()) {
			String name = translator.apply(module.nameKey()).toLowerCase(Locale.ROOT);
			if (name.contains(q) || module.id().contains(q)) nameMatches.add(module);
			else if (translator.apply(module.descriptionKey()).toLowerCase(Locale.ROOT).contains(q)) descMatches.add(module);
		}
		nameMatches.sort(Comparator.comparing((Module m) -> !translator.apply(m.nameKey()).toLowerCase(Locale.ROOT).startsWith(q)));
		nameMatches.addAll(descMatches);
		return nameMatches;
	}

	/** Disable every module (used on shutdown and before applying a profile). */
	public void disableAll() {
		for (Module module : modules.values()) {
			try {
				module.setEnabled(false);
			} catch (RuntimeException ignored) {
				// A failing onDisable must never block the others.
			}
		}
	}

	@Override
	public void onToggled(Module module) {
		for (Module.ModuleListener listener : listeners) listener.onToggled(module);
	}

	@Override
	public void onSettingsChanged(Module module) {
		for (Module.ModuleListener listener : listeners) listener.onSettingsChanged(module);
	}
}
