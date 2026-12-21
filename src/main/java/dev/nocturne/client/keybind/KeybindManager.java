package dev.nocturne.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.core.event.KeyInputEvent;
import dev.nocturne.client.core.event.MouseInputEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.Setting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Centralised keybinds: dispatches presses to Nocturne actions, answers "is this bind held", and reports
 * conflicts with other Nocturne binds and with Minecraft's controls.
 *
 * <p>Input is only observed (through two tiny mixins); Minecraft keeps receiving every key normally, so normal
 * controls are never blocked. Nocturne binds only fire while no screen is open, so typing in chat never toggles a
 * module.</p>
 */
public final class KeybindManager {
	private final KeybindRegistry registry = new KeybindRegistry();

	public KeybindManager(EventBus bus) {
		registry.setExternal(this::vanillaControlsUsing);
		bus.subscribe(KeyInputEvent.class, this::onKey);
		bus.subscribe(MouseInputEvent.class, this::onMouse);
	}

	private java.util.function.Consumer<Module> toggleFeedback = m -> {
	};

	/** Called after a module was toggled by its key (in game, never from a screen). */
	public void setToggleFeedback(java.util.function.Consumer<Module> feedback) {
		this.toggleFeedback = feedback;
	}

	private final List<VanillaKeyBridge> vanillaMirrors = new ArrayList<>();

	/** Also shows {@code setting} in Minecraft's Controls screen, under the "Nocturne" category. Call at client init. */
	public void mirrorInControls(String name, KeySetting setting) {
		vanillaMirrors.add(new VanillaKeyBridge(name, setting));
	}

	/** After the game options and the active profile are loaded. */
	public void syncControls() {
		for (VanillaKeyBridge mirror : vanillaMirrors) mirror.syncFromSetting();
	}

	public void tick() {
		for (int i = 0; i < vanillaMirrors.size(); i++) vanillaMirrors.get(i).tick();
	}

	public KeybindRegistry registry() {
		return registry;
	}

	public void registerGlobal(String id, String labelKey, KeySetting setting, Runnable action) {
		registry.register(id, labelKey, "nocturne.keybinds.group.client", setting, action);
	}

	/** Registers a module's toggle bind and every key setting it declares (e.g. the zoom key). */
	public void registerModule(Module module) {
		String group = module.category().translationKey();
		if (module.isToggleable()) {
			registry.register(module.id() + ".toggle", module.nameKey(), group, module.toggleKey(), () -> {
				module.toggle();
				toggleFeedback.accept(module);
			});
		}
		for (Setting<?> setting : module.settings().all()) {
			if (setting instanceof KeySetting key) {
				registry.register(module.id() + "." + key.id(), key.translationKey(), group, key, null);
			}
		}
	}

	private void onKey(KeyInputEvent event) {
		if (event.screenOpen() || event.action() != GLFW.GLFW_PRESS) return;
		dispatch(Bind.key(event.key()));
	}

	private void onMouse(MouseInputEvent event) {
		if (event.screenOpen() || event.action() != GLFW.GLFW_PRESS) return;
		// Left and right click are never offered as binds; they belong to the game.
		if (event.button() <= 1) return;
		dispatch(Bind.mouse(event.button()));
	}

	private void dispatch(Bind bind) {
		List<KeybindRegistry.Entry> entries = registry.matching(bind);
		for (KeybindRegistry.Entry entry : entries) {
			if (entry.onPress() != null) entry.onPress().run();
		}
	}

	/** True while the physical key/button is held and no screen is open. */
	public boolean isHeld(Bind bind) {
		Minecraft mc = Minecraft.getInstance();
		if (!bind.isBound() || mc.screen != null) return false;
		long window = mc.getWindow().handle();
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.isKeyDown(mc.getWindow(), bind.code());
			case MOUSE -> GLFW.glfwGetMouseButton(window, bind.code()) == GLFW.GLFW_PRESS;
			case NONE -> false;
		};
	}

	public static InputConstants.Key toKey(Bind bind) {
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.Type.KEYSYM.getOrCreate(bind.code());
			case MOUSE -> InputConstants.Type.MOUSE.getOrCreate(bind.code());
			case NONE -> InputConstants.UNKNOWN;
		};
	}

	/** Human readable key name in the game's language ("Right Shift", "Mouse Button 4"). */
	public static String displayName(Bind bind) {
		if (!bind.isBound()) return "";
		return toKey(bind).getDisplayName().getString();
	}

	/** {@link KeybindRegistry#conflictCount()} for badges drawn every frame: counted at most four times a second. */
	public int recentConflictCount() {
		long now = System.nanoTime();
		if (conflicts < 0 || now - conflictsAt > 250_000_000L) {
			conflicts = registry.conflictCount();
			conflictsAt = now;
		}
		return conflicts;
	}

	private int conflicts = -1;
	private long conflictsAt;

	private List<String> vanillaControlsUsing(Bind bind) {
		List<String> list = new ArrayList<>();
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.options == null || !bind.isBound()) return list;
		InputConstants.Key key = toKey(bind);
		for (KeyMapping mapping : mc.options.keyMappings) {
			if (mapping.isUnbound() || mapping.getName().startsWith(VanillaKeyBridge.PREFIX)) continue;
			if (InputConstants.getKey(mapping.saveString()).equals(key)) list.add(mapping.getName());
		}
		return list;
	}
}
