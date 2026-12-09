package dev.nocturne.client.module.utility;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Local real-world clock. */
public final class ClockModule extends TextHudModule {
	private final BoolSetting twentyFour = settings.bool("24h", true);
	private final BoolSetting seconds = settings.bool("seconds", false);
	private final BoolSetting date = settings.bool("date", false);
	private DateTimeFormatter formatter;

	public ClockModule() {
		super("clock", ModuleCategory.UTILITY, Icons.CLOCK, false, HudAnchor.BOTTOM_RIGHT, -4, -4);
		labelMode.set(LabelMode.VALUE_ONLY);
		twentyFour.onChange(v -> formatter = null);
		seconds.onChange(v -> formatter = null);
		date.onChange(v -> formatter = null);
	}

	private DateTimeFormatter formatter() {
		if (formatter == null) {
			String pattern = (twentyFour.value() ? "HH:mm" : "h:mm") + (seconds.value() ? ":ss" : "") + (twentyFour.value() ? "" : " a");
			if (date.value()) pattern = "dd/MM  " + pattern;
			formatter = DateTimeFormatter.ofPattern(pattern, Locale.ROOT);
		}
		return formatter;
	}

	@Override
	protected String computeValue(Minecraft mc) {
		return LocalDateTime.now().format(formatter());
	}

	@Override
	protected String previewValue() {
		return LocalDateTime.of(2026, 12, 6, 21, 30, 0).format(formatter());
	}
}
