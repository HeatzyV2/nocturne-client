package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

/** A pulsing red edge around the screen (and an optional heartbeat) when your health gets low. */
public final class LowHealthModule extends Module {
	private static boolean registered;

	private final NumberSetting threshold = settings.number("threshold", 6, 1, 15, 0.5).unit(" ❤");
	private final NumberSetting intensity = settings.number("intensity", 0.6, 0.1, 1, 0.05);
	private final ColorSetting color = settings.color("color", 0xFFE0303C, false);
	private final BoolSetting heartbeat = settings.bool("heartbeat", true);

	private float level;
	private int beatTicks;

	public LowHealthModule() {
		super("low_health", ModuleCategory.COMBAT, Icons.ALERT, false);
		if (!registered) {
			registered = true;
			HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, "low_health"), this::render);
		}
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	@Override
	protected void onDisable() {
		level = 0;
	}

	private void tick(Minecraft mc) {
		if (mc == null || mc.player == null || mc.player.isCreative() || mc.player.isSpectator() || mc.player.isDeadOrDying()) {
			level = 0;
			return;
		}
		// Hearts: health is in half-hearts.
		float hearts = (mc.player.getHealth() + mc.player.getAbsorptionAmount()) / 2f;
		float limit = threshold.floatValue();
		level = hearts >= limit ? 0 : 1 - hearts / limit;
		if (level > 0 && heartbeat.value()) {
			if (--beatTicks <= 0) {
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 0.6f, 0.35f + 0.4f * level));
				beatTicks = Math.max(8, Math.round(24 - 14 * level));
			}
		} else {
			beatTicks = 0;
		}
	}

	private void render(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
		if (!isEnabled() || level <= 0) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui) return;
		double t = System.currentTimeMillis() / 1000.0;
		float pulse = 0.75f + 0.25f * (float) Math.sin(t * (4 + 6 * level));
		float alpha = Math.min(1, intensity.floatValue() * (0.35f + 0.65f * level) * pulse);
		int w = g.guiWidth();
		int h = g.guiHeight();
		int edge = Math.max(24, Math.min(w, h) / 6);
		int steps = 12;
		for (int i = 0; i < steps; i++) {
			float a = alpha * (1 - i / (float) steps) * (1 - i / (float) steps) / 3f;
			int c = Colors.withAlpha(color.argb(), a);
			int d = Math.round(edge * i / (float) steps);
			int n = Math.round(edge * (i + 1) / (float) steps);
			g.fill(0, d, w, n, c);
			g.fill(0, h - n, w, h - d, c);
			g.fill(d, n, n, h - n, c);
			g.fill(w - n, n, w - d, h - n, c);
		}
	}
}
