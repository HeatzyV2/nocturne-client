package dev.nocturne.client.module.visual.knife;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.MouseInputEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * CS Knives: a sword held in first person becomes one of the Lumen CS knives (real CS2 models with their original
 * draw, inspect, slash and stab animations, held by your own arm), in one of 14 colour variants. Purely visual: the
 * item, its reach and its damage are unchanged, and other players still see the sword.
 */
public final class CsKnivesModule extends Module {
	public final EnumSetting<CsKnife> knife = settings.choice("knife", CsKnife.KARAMBIT);
	public final EnumSetting<KnifeSkin> skin = settings.choice("skin", KnifeSkin.FACTORY);
	public final KeySetting inspectKey = settings.key("inspect_key", Bind.key(GLFW.GLFW_KEY_G), KeySetting.Mode.HOLD);
	private final NumberSetting size = settings.number("size", 1.0, 0.85, 1.15, 0.01);
	private final NumberSetting speed = settings.number("speed", 1.0, 0.5, 1.5, 0.05);
	private final BoolSetting sounds = settings.bool("sounds", true);
	private final NumberSetting volume = settings.number("volume", 0.7, 0.0, 1.0, 0.05);
	private final BoolSetting trail = settings.bool("trail", false);
	private final ColorSetting trailColor = settings.color("trail_color", 0xFFB58CFF, false);
	private final NumberSetting trailLife = settings.number("trail_life", 0.2, 0.06, 0.34, 0.01);

	private final KnifeEngine engine = new KnifeEngine(this);
	private boolean keyWasDown;

	public CsKnivesModule() {
		super("cs_knives", ModuleCategory.VISUAL, Icons.SWORD, false);
		volume.visibleWhen(sounds::value);
		trailColor.visibleWhen(trail::value);
		trailLife.visibleWhen(trail::value);
		// The Nocturne 1.1 3D knives are replaced by these: keep them off so both never draw at once.
		dev.nocturne.client.module.ported.PortedSync.bind(this, () ->
				dev.nocturne.client.config.NocturneClientConfig.getInstance().setCustomKnifeEnabled(false));
	}

	@Override
	protected void onEnable() {
		keyWasDown = true;
		on(TickEvent.class, e -> tick(e.client));
		on(MouseInputEvent.class, e -> {
			if (!e.isPress() || e.screenOpen() || Minecraft.getInstance().screen != null) return;
			if (e.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) engine.attack(false);
			else if (e.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) engine.attack(true);
		});
	}

	@Override
	protected void onDisable() {
		engine.close();
	}

	private void tick(Minecraft mc) {
		boolean down = mc.player != null && mc.screen == null && Nocturne.get().keybinds().isHeld(inspectKey.bind());
		if (down != keyWasDown) engine.inspectKey(down);
		keyWasDown = down;
		engine.tick();
	}

	/** Starts an inspection now (the inspect key does the same). */
	public void inspectNow() {
		engine.inspect();
	}

	/** Whether the knife replaces the main hand right now: a sword, in first person, in game. */
	boolean eligible() {
		Minecraft mc = Minecraft.getInstance();
		if (!isEnabled() || mc.player == null || mc.level == null) return false;
		if (mc.player.isSpectator() || mc.player.isSleeping() || mc.options.hideGui) return false;
		if (!mc.options.getCameraType().isFirstPerson()) return false;
		return mc.player.getMainHandItem().is(ItemTags.SWORDS);
	}

	/** Called in place of the first-person main hand. Returns false to let vanilla draw it. */
	public boolean render(AbstractClientPlayer player, ItemStack stack, PoseStack poseStack, SubmitNodeCollector collector, int light) {
		if (stack == null || stack.isEmpty() || !stack.is(ItemTags.SWORDS) || !eligible()) return false;
		return engine.render(player, poseStack, collector, light);
	}

	float size() {
		return size.floatValue();
	}

	double speed() {
		return speed.value();
	}

	boolean sounds() {
		return sounds.value();
	}

	float volume() {
		return volume.floatValue();
	}

	boolean trail() {
		return trail.value();
	}

	int trailColor() {
		return trailColor.argb() & 0xFFFFFF;
	}

	float trailLife() {
		return trailLife.floatValue();
	}
}
