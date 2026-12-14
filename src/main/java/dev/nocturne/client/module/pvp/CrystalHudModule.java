package dev.nocturne.client.module.pvp;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/** How many End Crystals you can see nearby, and how far the closest is. */
public final class CrystalHudModule extends TextHudModule {
	private final NumberSetting range = settings.number("range", 16, 4, 48, 2).unit(" m");

	public CrystalHudModule() {
		super("crystal_hud", ModuleCategory.CRYSTAL_PVP, Icons.TARGET, false, HudAnchor.TOP_LEFT, 4, 146);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		if (mc.player == null || mc.level == null) return "0";
		int count = 0;
		double nearest = Double.MAX_VALUE;
		for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(range.value()))) {
			double distance = crystal.distanceTo(mc.player);
			if (distance > range.value() || !Sight.entity(mc, crystal)) continue;
			count++;
			nearest = Math.min(nearest, distance);
		}
		return count == 0 ? "0" : count + "  " + String.format(Locale.ROOT, "%.1f m", nearest);
	}

	@Override
	protected String previewValue() {
		return "2  3.4 m";
	}
}
