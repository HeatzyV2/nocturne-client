package dev.nocturne.client.module.combat;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.mixin.OverlayTextureAccessor;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * Recolours the damage tint applied to entities when they are hurt, and optionally shortens how long it shows.
 * Works by repainting the 16x16 overlay texture the vanilla renderer already uses; disabling restores the exact
 * vanilla pixels. Purely visual: it reflects the hurt animation the client already received from the server.
 */
public final class HitColorModule extends Module {
	/** Vanilla overlay colour (ARGB 0xB2FF0000, see OverlayTexture). */
	private static final int VANILLA = 0xB2FF0000;

	private final ColorSetting color = settings.color("color", 0xFFF27A8A, false);
	private final NumberSetting intensity = settings.number("intensity", 0.7, 0.1, 1.0, 0.05);
	private final NumberSetting duration = settings.number("duration", 10, 1, 10, 1).unit(" ticks");
	private final BoolSetting onDeath = settings.bool("on_death", true);

	public HitColorModule() {
		super("hit_color", ModuleCategory.COMBAT, Icons.DROPLETS, false);
		color.onChange(v -> repaintIfEnabled());
		intensity.onChange(v -> repaintIfEnabled());
	}

	@Override
	protected void onEnable() {
		paint(overlayColor());
	}

	@Override
	protected void onDisable() {
		paint(VANILLA);
	}

	private void repaintIfEnabled() {
		if (isEnabled()) paint(overlayColor());
	}

	private int overlayColor() {
		int alpha = Math.round(intensity.floatValue() * 255);
		return (alpha << 24) | (color.argb() & 0xFFFFFF);
	}

	/** Rows 0-7 of the overlay texture hold the hurt colour; rows 8-15 (white flash) are left untouched. */
	private static void paint(int argb) {
		Minecraft mc = Minecraft.getInstance();
		if (mc == null || mc.gameRenderer == null) return;
		DynamicTexture texture = ((OverlayTextureAccessor) mc.gameRenderer.overlayTexture()).nocturne$texture();
		NativeImage pixels = texture.getPixels();
		if (pixels == null) return;
		for (int y = 0; y < 8; y++) for (int x = 0; x < 16; x++) pixels.setPixel(x, y, argb);
		texture.upload();
	}

	/** hurtTime counts down from 10 to 0 after a hit. */
	public boolean showOverlay(int hurtTime, int deathTime) {
		if (deathTime > 0) return onDeath.value();
		return hurtTime > 10 - duration.intValue();
	}
}
