package dev.nocturne.client.keybind;

import dev.nocturne.client.module.setting.KeySetting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Index of every Nocturne keybind and conflict detection between them (and, through
 * {@link ExternalBinds}, with Minecraft's own controls). Independent of Minecraft for unit testing.
 */
public final class KeybindRegistry {
	/** A registered bind: a stable id, the translation key of its label, and the setting that stores it. */
	public record Entry(String id, String labelKey, String groupKey, KeySetting setting, Runnable onPress) {
		public Bind bind() {
			return setting.get();
		}
	}

	/** A conflicting control, either another Nocturne bind or a Minecraft key mapping. */
	public record Conflict(String labelKey, boolean external) {
	}

	@FunctionalInterface
	public interface ExternalBinds {
		/** Translation keys of the external controls using this bind. */
		List<String> controlsUsing(Bind bind);
	}

	private final List<Entry> entries = new ArrayList<>();
	private ExternalBinds external = bind -> List.of();

	public Entry register(String id, String labelKey, String groupKey, KeySetting setting, Runnable onPress) {
		for (Entry e : entries) if (e.id().equals(id)) throw new IllegalStateException("Duplicate keybind " + id);
		Entry entry = new Entry(id, labelKey, groupKey, setting, onPress);
		entries.add(entry);
		return entry;
	}

	public void setExternal(ExternalBinds external) {
		this.external = Objects.requireNonNull(external);
	}

	public List<Entry> entries() {
		return Collections.unmodifiableList(entries);
	}

	/** Entries whose bind matches. Used for dispatch. */
	public List<Entry> matching(Bind bind) {
		List<Entry> list = new ArrayList<>(1);
		if (!bind.isBound()) return list;
		for (Entry entry : entries) if (entry.bind().equals(bind)) list.add(entry);
		return list;
	}

	public List<Conflict> conflictsOf(Entry entry) {
		List<Conflict> conflicts = new ArrayList<>();
		Bind bind = entry.bind();
		if (!bind.isBound()) return conflicts;
		for (Entry other : entries) {
			if (other != entry && other.bind().equals(bind)) conflicts.add(new Conflict(other.labelKey(), false));
		}
		for (String control : external.controlsUsing(bind)) conflicts.add(new Conflict(control, true));
		return conflicts;
	}

	/** Number of Nocturne binds that share their key with something else. */
	public int conflictCount() {
		int n = 0;
		for (Entry entry : entries) if (!conflictsOf(entry).isEmpty()) n++;
		return n;
	}

	/** All internal conflicts grouped by bind. */
	public Map<Bind, List<Entry>> internalConflicts() {
		Map<Bind, List<Entry>> byBind = new HashMap<>();
		for (Entry entry : entries) {
			if (entry.bind().isBound()) byBind.computeIfAbsent(entry.bind(), b -> new ArrayList<>()).add(entry);
		}
		byBind.values().removeIf(list -> list.size() < 2);
		return byBind;
	}
}
