package dev.nocturne.client.module.ported;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.screen.EmoteWheelScreen;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Emotes (ported from Nocturne 1.1), chosen on a radial wheel: hold the wheel key, point at an emote, release.
 * Sneaking stops the emote; /emote still works.
 */
public final class EmotesModule extends Module {
	private final KeySetting wheelKey = settings.key("wheel_key", Bind.key(GLFW.GLFW_KEY_B), KeySetting.Mode.HOLD);
	private final BoolSetting holdToChoose = settings.bool("hold_to_choose", true);
	private final BoolSetting sneakToStop = settings.bool("sneak_to_stop", true);
	private final BoolSetting wheelie = settings.bool("wheelie", true);
	private boolean wasDown;

	public EmotesModule() {
		super("emotes", ModuleCategory.VISUAL, Icons.ACTIVITY, true);
		dev.nocturne.client.emote.dance.Dances.register();
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setEmoteSneakToStop(sneakToStop.value());
			c.setEmoteWheelieEnabled(wheelie.value());
			if (!isEnabled()) EmoteManager.getInstance().setLocalEmote(EmoteType.NONE);
		});
	}

	@Override
	protected void onEnable() {
		wasDown = true; // ignore a key already held when the module turns on
		on(TickEvent.class, e -> tick(e.client));
	}

	private void tick(Minecraft mc) {
		Bind bind = wheelKey.bind();
		boolean down = mc != null && isDown(mc, bind);
		if (down && !wasDown && mc.screen == null && mc.player != null) {
			mc.setScreen(new EmoteWheelScreen(this::play, holdToChoose.value() ? bind : Bind.NONE));
		}
		wasDown = down;
	}

	private void play(EmoteType type) {
		EmoteManager.getInstance().setLocalEmote(type);
	}

	private static boolean isDown(Minecraft mc, Bind bind) {
		if (!bind.isBound()) return false;
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.isKeyDown(mc.getWindow(), bind.code());
			case MOUSE -> GLFW.glfwGetMouseButton(mc.getWindow().handle(), bind.code()) == GLFW.GLFW_PRESS;
			case NONE -> false;
		};
	}
}
