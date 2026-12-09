package dev.nocturne.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.module.setting.KeySetting;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Mirrors a Nocturne key setting as a regular entry of Minecraft's Controls screen (Options → Controls → Key Binds,
 * category "Nocturne"). Either side can be edited: a change made in Controls is copied into the Nocturne setting
 * on the next tick, and a change made in Nocturne (or by loading a profile) is copied into Controls.
 *
 * <p>The Nocturne setting stays the one that is dispatched and saved in profiles; the vanilla mapping is only a
 * second place to edit it, so the key never fires twice.</p>
 */
public final class VanillaKeyBridge {
	/** Prefix of every mapping registered here; excluded from vanilla conflict detection (they are mirrors). */
	public static final String PREFIX = "key.nocturne.";
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nocturne", "nocturne"));

	private final KeySetting setting;
	private final KeyMapping mapping;
	private String lastVanilla;
	private boolean pushing;

	/** Must be called during client initialisation, before the game options are loaded. */
	public VanillaKeyBridge(String name, KeySetting setting) {
		this.setting = setting;
		InputConstants.Key initial = KeybindManager.toKey(setting.defaultValue());
		this.mapping = KeyBindingHelper.registerKeyBinding(new KeyMapping(PREFIX + name, initial.getType(), initial.getValue(), CATEGORY));
		setting.onChange(this::pushToVanilla);
	}

	public KeyMapping mapping() {
		return mapping;
	}

	/** At startup the profile's value wins over options.txt, so every profile keeps its own key. */
	public void syncFromSetting() {
		pushToVanilla(setting.bind());
	}

	/** Each client tick: adopt edits made in the Controls screen, and drop vanilla's click counter. */
	public void tick() {
		while (mapping.consumeClick()) {
			// Opening is handled by Nocturne's own dispatch; vanilla clicks are discarded.
		}
		String current = mapping.saveString();
		if (current.equals(lastVanilla)) return;
		lastVanilla = current;
		Bind bind = fromKey(InputConstants.getKey(current));
		if (!bind.equals(setting.bind())) setting.set(bind);
		// Keys Nocturne cannot use (left/right click) are reflected back so both sides always agree.
		if (!KeybindManager.toKey(bind).equals(InputConstants.getKey(current))) pushToVanilla(bind);
	}

	private void pushToVanilla(Bind bind) {
		if (pushing) return;
		Minecraft mc = Minecraft.getInstance();
		InputConstants.Key key = KeybindManager.toKey(bind);
		if (mc == null || mc.options == null || InputConstants.getKey(mapping.saveString()).equals(key)) {
			lastVanilla = mapping.saveString();
			return;
		}
		pushing = true;
		try {
			mapping.setKey(key);
			KeyMapping.resetMapping();
			mc.options.save(); // only on an actual change, never per frame
			lastVanilla = mapping.saveString();
		} finally {
			pushing = false;
		}
	}

	static Bind fromKey(InputConstants.Key key) {
		if (key == null || key.equals(InputConstants.UNKNOWN)) return Bind.NONE;
		return switch (key.getType()) {
			case KEYSYM -> Bind.parse("key:" + key.getValue());
			// Left and right click belong to the game and are never Nocturne binds.
			case MOUSE -> key.getValue() >= 2 ? Bind.parse("mouse:" + key.getValue()) : Bind.NONE;
			case SCANCODE -> Bind.NONE;
		};
	}
}
