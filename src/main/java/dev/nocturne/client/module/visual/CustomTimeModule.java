package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Shows a chosen time of day, on this screen only (see VisualTimeMixin). */
public final class CustomTimeModule extends Module {
	public final NumberSetting hour = settings.number("hour", 12, 0, 23, 1);

	/** World ticks for a clock hour: tick 0 is 06:00. */
	public static long ticks(int hour) {
		return Math.floorMod(hour - 6, 24) * 1000L;
	}

	public CustomTimeModule() {
		super("custom_time", ModuleCategory.VISUAL, Icons.CLOCK, false);
	}
}
