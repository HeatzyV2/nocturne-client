package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

/** Counts down from your last hit dealt or taken, for servers that tag you in combat. */
public final class CombatTimerModule extends TextHudModule {
	private final NumberSetting duration = settings.number("duration", 15, 5, 60, 1).unit(" s");
	private boolean active;

	public CombatTimerModule() {
		super("combat_timer", ModuleCategory.COMBAT, Icons.TIMER, false, HudAnchor.TOP_CENTER, 0, 30);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		long last = CombatTracker.get().lastCombat();
		long left = last == 0 ? 0 : (long) (duration.value() * 1000) - (System.currentTimeMillis() - last);
		active = left > 0;
		return active ? (left + 999) / 1000 + "s" : "";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return active;
	}

	@Override
	protected String previewValue() {
		active = true;
		return "12s";
	}
}
