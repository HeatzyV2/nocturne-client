package dev.nocturne.client.module.visual;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/** Hold-to-zoom with smooth transition, scroll adjustment, reduced sensitivity and optional cinematic camera. */
public final class ZoomModule extends Module {
	public final KeySetting key = settings.key("zoom_key", Bind.key(GLFW.GLFW_KEY_C), KeySetting.Mode.HOLD);
	private final NumberSetting factor = settings.number("factor", 4, 1.5, 15, 0.5).unit("×");
	private final BoolSetting smooth = settings.bool("smooth", true);
	private final BoolSetting scroll = settings.bool("scroll_adjust", true);
	private final BoolSetting reduceSensitivity = settings.bool("reduce_sensitivity", true);
	private final BoolSetting cinematic = settings.bool("cinematic", false);

	private boolean held;
	private float scrollMultiplier = 1f;
	private float current = 1f;
	private long lastNanos = System.nanoTime();
	private boolean cinematicApplied;
	private boolean previousSmoothCamera;

	public ZoomModule() {
		super("zoom", ModuleCategory.VISUAL, Icons.ZOOM_IN, true);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	@Override
	protected void onDisable() {
		held = false;
		current = 1f;
		scrollMultiplier = 1f;
		restoreCinematic(Minecraft.getInstance());
	}

	private void tick(Minecraft mc) {
		boolean wasHeld = held;
		held = mc.player != null && Nocturne.get().keybinds().isHeld(key.bind());
		if (!held && wasHeld) scrollMultiplier = 1f;
		if (cinematic.value() && held && !cinematicApplied) {
			previousSmoothCamera = mc.options.smoothCamera;
			mc.options.smoothCamera = true;
			cinematicApplied = true;
		} else if (!held) {
			restoreCinematic(mc);
		}
	}

	private void restoreCinematic(Minecraft mc) {
		if (cinematicApplied && mc != null && mc.options != null) {
			mc.options.smoothCamera = previousSmoothCamera;
			cinematicApplied = false;
		}
	}

	public boolean isZooming() {
		return isEnabled() && held;
	}

	/** Field of view divisor for this frame; 1 when not zooming. Frame-rate independent smoothing. */
	public float fovDivisor(float partialTick) {
		long now = System.nanoTime();
		float dt = Math.min(0.1f, (now - lastNanos) / 1e9f);
		lastNanos = now;
		float target = isZooming() ? factor.floatValue() * scrollMultiplier : 1f;
		if (!smooth.value() || !isEnabled()) current = target;
		else current += (target - current) * (1f - (float) Math.exp(-18f * dt));
		if (Math.abs(current - target) < 0.001f) current = target;
		return current;
	}

	/** Returns true when the scroll was used to adjust the zoom (and must not change the hotbar slot). */
	public boolean onScroll(double amount) {
		if (!isZooming() || !scroll.value() || amount == 0) return false;
		scrollMultiplier = Math.max(0.5f, Math.min(4f, scrollMultiplier * (amount > 0 ? 1.15f : 1 / 1.15f)));
		return true;
	}

	public double sensitivityFactor() {
		if (!reduceSensitivity.value() || current <= 1.001f) return 1.0;
		return 1.0 / current;
	}
}
