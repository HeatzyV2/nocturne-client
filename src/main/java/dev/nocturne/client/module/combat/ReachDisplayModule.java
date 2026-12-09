package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;

import java.util.Locale;

/** Distance of your last confirmed hit, measured like the server does (eyes to the target's hitbox). */
public final class ReachDisplayModule extends TextHudModule {
	private final NumberSetting decimals = settings.number("decimals", 2, 0, 3, 1);
	private final NumberSetting timeout = settings.number("timeout", 3, 1, 15, 0.5).unit(" s");
	private boolean active;

	public ReachDisplayModule() {
		super("reach_display", ModuleCategory.COMBAT, Icons.ARROW_RIGHT, false, HudAnchor.TOP_LEFT, 4, 32);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		CombatTracker t = CombatTracker.get();
		active = t.lastReach() >= 0 && System.currentTimeMillis() - t.lastConfirmedHit() <= timeout.value() * 1000;
		return active ? String.format(Locale.ROOT, "%." + decimals.intValue() + "f m", t.lastReach()) : "";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return active;
	}

	@Override
	protected String previewValue() {
		active = true;
		return String.format(Locale.ROOT, "%." + decimals.intValue() + "f m", 2.87);
	}
}
