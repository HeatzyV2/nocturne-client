package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

/** Clicks per second, left and/or right. */
public final class CpsModule extends TextHudModule {
	public enum Display { LEFT, LEFT_RIGHT, COMBINED }

	private final ClickTracker clicks;
	private final EnumSetting<Display> display = settings.choice("display", Display.LEFT_RIGHT);

	public CpsModule(ClickTracker clicks) {
		super("cps", ModuleCategory.COMBAT, Icons.MOUSE_CLICK, false, HudAnchor.TOP_LEFT, 4, 4);
		this.clicks = clicks;
	}

	@Override
	protected String computeValue(Minecraft mc) {
		int l = clicks.leftCps();
		int r = clicks.rightCps();
		return switch (display.value()) {
			case LEFT -> Integer.toString(l);
			case LEFT_RIGHT -> l + " │ " + r;
			case COMBINED -> Integer.toString(l + r);
		};
	}

	@Override
	protected String previewValue() {
		return display.value() == Display.LEFT_RIGHT ? "12 │ 4" : "12";
	}
}
