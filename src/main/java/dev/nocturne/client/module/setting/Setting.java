package dev.nocturne.client.module.setting;

import com.google.gson.JsonElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * A typed, observable, serialisable value.
 *
 * <p>Settings never trust their input: {@link #set(Object)} always passes through {@link #sanitize(Object)}
 * and {@link #read(JsonElement)} silently keeps the current value when the JSON is malformed. This is what
 * guarantees that an imported profile can never put the client in an invalid state.</p>
 */
public abstract class Setting<T> {
	private final String id;
	private final T defaultValue;
	private T value;
	private final List<Consumer<T>> listeners = new ArrayList<>(1);
	private BooleanSupplier visibility = () -> true;
	private boolean hidden;
	private String translationKey;

	protected Setting(String id, T defaultValue) {
		this.id = Objects.requireNonNull(id);
		this.defaultValue = Objects.requireNonNull(defaultValue);
		this.value = defaultValue;
	}

	public final String id() {
		return id;
	}

	public final T get() {
		return value;
	}

	public final T defaultValue() {
		return defaultValue;
	}

	public final void set(T newValue) {
		if (newValue == null) return;
		T sanitized = sanitize(newValue);
		if (Objects.equals(sanitized, value)) return;
		value = sanitized;
		for (int i = 0; i < listeners.size(); i++) listeners.get(i).accept(sanitized);
	}

	public final void reset() {
		set(defaultValue);
	}

	public final boolean isDefault() {
		return Objects.equals(value, defaultValue);
	}

	public final Setting<T> onChange(Consumer<T> listener) {
		listeners.add(listener);
		return this;
	}

	/** Only show this setting in the UI when the supplier returns true. */
	public final Setting<T> visibleWhen(BooleanSupplier supplier) {
		this.visibility = supplier;
		return this;
	}

	public final boolean isVisible() {
		return !hidden && visibility.getAsBoolean();
	}

	/** Persisted, but never shown as a generic control (edited by a dedicated UI such as the HUD editor). */
	public final Setting<T> hidden() {
		this.hidden = true;
		return this;
	}

	public final boolean isHidden() {
		return hidden;
	}

	public final void setTranslationKey(String key) {
		this.translationKey = key;
	}

	public final String translationKey() {
		return translationKey;
	}

	protected T sanitize(T candidate) {
		return candidate;
	}

	public abstract JsonElement write();

	/** Reads a value; malformed input is ignored and the current value is kept. */
	public final void read(JsonElement element) {
		if (element == null || element.isJsonNull()) return;
		try {
			T parsed = parse(element);
			if (parsed != null) set(parsed);
		} catch (RuntimeException ignored) {
			// Invalid type or format: keep the current value.
		}
	}

	protected abstract T parse(JsonElement element);
}
