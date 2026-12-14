package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;

/** Writes the distance above each End Crystal you can see. Hidden by walls like any block. */
public final class CrystalRangeModule extends Module {
	private final NumberSetting range = settings.number("range", 12, 4, 32, 1).unit(" m");
	private final NumberSetting scale = settings.number("label_scale", 1, 0.5, 2, 0.1).unit("x");
	private final ColorSetting color = settings.color("color", 0xFFF0EFF7, false);
	private List<EndCrystal> seen = List.of();

	public CrystalRangeModule() {
		super("crystal_range", ModuleCategory.CRYSTAL_PVP, Icons.MOVE, false);
		PvpFx.onWorld((buffers, pose) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!isEnabled() || mc.player == null) return;
			for (EndCrystal crystal : seen) {
				if (crystal.isRemoved() || Hooks.crystalOptimizer.isHidden(crystal)) continue;
				double distance = mc.player.getEyePosition().distanceTo(crystal.getBoundingBox().getCenter());
				PvpFx.label(buffers, pose, crystal.position().add(0, 2.5, 0), String.format(Locale.ROOT, "%.1f", distance), color.argb(), scale.floatValue());
			}
		});
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> {
			Minecraft mc = e.client;
			List<EndCrystal> next = new ArrayList<>();
			if (mc.player != null && mc.level != null) {
				for (EndCrystal crystal : mc.level.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(range.value()))) {
					if (crystal.distanceTo(mc.player) <= range.value() && Sight.entity(mc, crystal)) next.add(crystal);
				}
			}
			seen = next;
		});
	}

	@Override
	protected void onDisable() {
		seen = List.of();
	}
}
