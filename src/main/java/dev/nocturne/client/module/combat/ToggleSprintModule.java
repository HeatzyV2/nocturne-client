package dev.nocturne.client.module.combat;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.core.event.KeyInputEvent;
import dev.nocturne.client.core.event.MouseInputEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Toggle sprint: a press of the sprint key latches sprinting on, the next press releases it. It behaves exactly
 * like holding the sprint key, so the game (and the server) still decide whether sprinting is possible: hunger,
 * sneaking, blindness, item use and server rules all apply unchanged.
 */
public final class ToggleSprintModule extends TextHudModule {
	private boolean toggled;

	public ToggleSprintModule() {
		super("toggle_sprint", ModuleCategory.COMBAT, Icons.ZAP, false, HudAnchor.BOTTOM_LEFT, 4, -4);
	}

	@Override
	protected void onEnable() {
		on(KeyInputEvent.class, e -> {
			if (e.isPress() && !e.screenOpen() && matches(InputConstants.Type.KEYSYM.getOrCreate(e.key()))) flip();
		});
		on(MouseInputEvent.class, e -> {
			if (e.isPress() && !e.screenOpen() && matches(InputConstants.Type.MOUSE.getOrCreate(e.button()))) flip();
		});
		on(TickEvent.class, e -> apply(e.client));
	}

	@Override
	protected void onDisable() {
		if (toggled) release(Minecraft.getInstance());
		toggled = false;
	}

	private boolean vanillaToggleActive(Minecraft mc) {
		return mc.options.toggleSprint().get();
	}

	private boolean matches(InputConstants.Key key) {
		Minecraft mc = Minecraft.getInstance();
		if (vanillaToggleActive(mc)) return false;
		KeyMapping sprint = mc.options.keySprint;
		return !sprint.isUnbound() && InputConstants.getKey(sprint.saveString()).equals(key);
	}

	private void flip() {
		toggled = !toggled;
		if (!toggled) release(Minecraft.getInstance());
	}

	private void apply(Minecraft mc) {
		if (mc.player == null) {
			toggled = false;
			return;
		}
		if (toggled && !vanillaToggleActive(mc)) mc.options.keySprint.setDown(true);
	}

	private static void release(Minecraft mc) {
		if (mc.options == null) return;
		KeyMapping sprint = mc.options.keySprint;
		InputConstants.Key key = InputConstants.getKey(sprint.saveString());
		boolean physical = key.getType() == InputConstants.Type.KEYSYM && InputConstants.isKeyDown(mc.getWindow(), key.getValue());
		sprint.setDown(physical);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		if (vanillaToggleActive(mc)) return Lang.t("nocturne.hud.sprint.vanilla");
		if (toggled) return Lang.t("nocturne.hud.sprint.toggled");
		if (mc.player != null && mc.player.isSprinting()) return Lang.t("nocturne.hud.sprint.held");
		return "";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return !value().isEmpty();
	}

	@Override
	protected String previewValue() {
		return Lang.t("nocturne.hud.sprint.toggled");
	}
}
