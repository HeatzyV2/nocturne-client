package dev.nocturne.client.module;

import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.SettingGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Base class of every Nocturne feature.
 *
 * <p>A module declares its settings in its constructor, and subscribes to events in {@link #onEnable()} through
 * {@link #on(Class, Consumer)}. Every subscription made that way is closed automatically when the module is
 * disabled, so a disabled module costs nothing and leaves no listener behind.</p>
 */
public abstract class Module {
	private final String id;
	private final ModuleCategory category;
	private final char icon;
	private final boolean defaultEnabled;
	protected final SettingGroup settings;
	private final KeySetting toggleKey;

	private final List<EventBus.Subscription> subscriptions = new ArrayList<>();
	private EventBus bus;
	private ModuleListener listener = ModuleListener.NONE;
	private boolean enabled;
	private boolean favorite;
	private long lastToggled;

	protected Module(String id, ModuleCategory category, char icon, boolean defaultEnabled) {
		this.id = id;
		this.category = category;
		this.icon = icon;
		this.defaultEnabled = defaultEnabled;
		this.settings = new SettingGroup("nocturne.module." + id);
		this.toggleKey = new KeySetting("toggle_key", Bind.NONE, KeySetting.Mode.TOGGLE);
		this.toggleKey.setTranslationKey("nocturne.keybind.toggle");
		this.toggleKey.onChange(b -> listener.onSettingsChanged(this));
	}

	// ---------------------------------------------------------------- identity

	public final String id() {
		return id;
	}

	public final ModuleCategory category() {
		return category;
	}

	public final char icon() {
		return icon;
	}

	public final String nameKey() {
		return "nocturne.module." + id;
	}

	public final String descriptionKey() {
		return "nocturne.module." + id + ".desc";
	}

	public final SettingGroup settings() {
		return settings;
	}

	public final KeySetting toggleKey() {
		return toggleKey;
	}

	/** Tools (e.g. the screenshot manager) are not switched on and off. */
	public boolean isToggleable() {
		return true;
	}

	public final boolean defaultEnabled() {
		return defaultEnabled;
	}

	// ---------------------------------------------------------------- state

	public final boolean isEnabled() {
		return enabled;
	}

	public final void toggle() {
		setEnabled(!enabled);
	}

	public final void setEnabled(boolean value) {
		if (!isToggleable() || value == enabled) return;
		enabled = value;
		lastToggled = System.currentTimeMillis();
		if (value) {
			try {
				onEnable();
			} catch (RuntimeException e) {
				enabled = false;
				closeSubscriptions();
				throw e;
			}
		} else {
			closeSubscriptions();
			onDisable();
		}
		listener.onToggled(this);
	}

	public final boolean isFavorite() {
		return favorite;
	}

	public final void setFavorite(boolean favorite) {
		if (this.favorite == favorite) return;
		this.favorite = favorite;
		listener.onSettingsChanged(this);
	}

	public final long lastToggled() {
		return lastToggled;
	}

	// ---------------------------------------------------------------- lifecycle

	protected void onEnable() {
	}

	protected void onDisable() {
	}

	/** Subscribe for as long as the module is enabled. Only call from {@link #onEnable()}. */
	protected final <E> void on(Class<E> type, Consumer<? super E> handler) {
		if (bus == null) throw new IllegalStateException("Module " + id + " is not registered");
		subscriptions.add(bus.subscribe(type, handler));
	}

	private void closeSubscriptions() {
		for (EventBus.Subscription subscription : subscriptions) subscription.close();
		subscriptions.clear();
	}

	final void attach(EventBus bus, ModuleListener listener) {
		this.bus = bus;
		this.listener = listener;
		settings.setChangeListener(() -> listener.onSettingsChanged(this));
		onAttach(() -> listener.onSettingsChanged(this));
	}

	/** Lets subclasses report changes of setting groups they own besides {@link #settings()}. */
	protected void onAttach(Runnable settingsChanged) {
	}

	public final int activeSubscriptions() {
		return subscriptions.size();
	}

	public interface ModuleListener {
		ModuleListener NONE = new ModuleListener() {
			@Override
			public void onToggled(Module module) {
			}

			@Override
			public void onSettingsChanged(Module module) {
			}
		};

		void onToggled(Module module);

		void onSettingsChanged(Module module);
	}
}
