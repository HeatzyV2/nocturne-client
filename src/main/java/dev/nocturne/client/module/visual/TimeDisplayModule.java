package dev.nocturne.client.module.visual;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

import java.time.LocalTime;

/** World time (in-game clock, with day counter) or local time. */
public final class TimeDisplayModule extends TextHudModule {
	public enum Source { WORLD, LOCAL }

	private final EnumSetting<Source> source = settings.choice("source", Source.WORLD);
	private final BoolSetting twentyFour = settings.bool("24h", true);
	private final BoolSetting showDay = settings.bool("show_day", true);

	public TimeDisplayModule() {
		super("time_display", ModuleCategory.VISUAL, Icons.MOON, false, HudAnchor.TOP_RIGHT, -4, 18);
		showDay.visibleWhen(() -> source.value() == Source.WORLD);
	}

	/** Converts a world day time (0 = 06:00) to minutes since midnight. */
	public static int worldMinutes(long dayTime) {
		long t = Math.floorMod(dayTime, 24000L);
		return (int) (((t / 1000 + 6) % 24) * 60 + (t % 1000) * 60 / 1000);
	}

	private String clock(int minutes) {
		int h = minutes / 60;
		int m = minutes % 60;
		if (twentyFour.value()) return String.format(java.util.Locale.ROOT, "%02d:%02d", h, m);
		return String.format(java.util.Locale.ROOT, "%d:%02d %s", h % 12 == 0 ? 12 : h % 12, m, h < 12 ? "AM" : "PM");
	}

	@Override
	protected String computeValue(Minecraft mc) {
		if (source.value() == Source.LOCAL || mc.level == null) {
			LocalTime now = LocalTime.now();
			return clock(now.getHour() * 60 + now.getMinute());
		}
		long dayTime = mc.level.getDayTime();
		String time = clock(worldMinutes(dayTime));
		return showDay.value() ? time + "  " + Lang.t("nocturne.hud.day", dayTime / 24000L + 1) : time;
	}

	@Override
	protected String previewValue() {
		return clock(21 * 60 + 30);
	}
}
