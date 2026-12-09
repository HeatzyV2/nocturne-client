package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Name label size, background and visibility distance. Only affects how names already sent to the client are drawn. */
public final class NametagsModule extends Module {
	private final NumberSetting scale = settings.number("scale", 1.0, 0.5, 2.0, 0.05);
	private final BoolSetting customBackground = settings.bool("custom_background", true);
	private final NumberSetting backgroundOpacity = settings.number("background_opacity", 0.15, 0.0, 1.0, 0.05);
	private final NumberSetting distance = settings.number("distance", 64, 8, 128, 4).unit(" m");
	private final BoolSetting showOwn = settings.bool("show_own", false);

	public NametagsModule() {
		super("nametags", ModuleCategory.VISUAL, Icons.TAG, false);
		backgroundOpacity.visibleWhen(customBackground::value);
	}

	public float scale() {
		return isEnabled() ? scale.floatValue() : 1f;
	}

	public float backgroundOpacity(float vanilla) {
		return isEnabled() && customBackground.value() ? backgroundOpacity.floatValue() : vanilla;
	}

	public double maxDistanceSq(double vanilla) {
		if (!isEnabled()) return vanilla;
		double d = distance.value();
		return d * d;
	}

	public boolean showOwn() {
		return isEnabled() && showOwn.value();
	}
}
