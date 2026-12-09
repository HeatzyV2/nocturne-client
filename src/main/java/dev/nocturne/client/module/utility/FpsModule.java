package dev.nocturne.client.module.utility;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

/** Frames per second, as measured by Minecraft (updated once per second). */
public final class FpsModule extends TextHudModule {
	public FpsModule() {
		super("fps", ModuleCategory.UTILITY, Icons.GAUGE, true, HudAnchor.TOP_RIGHT, -4, 4);
		labelMode.set(LabelMode.VALUE_FIRST);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		return Integer.toString(mc.getFps());
	}

	@Override
	protected String previewValue() {
		return "240";
	}
}
