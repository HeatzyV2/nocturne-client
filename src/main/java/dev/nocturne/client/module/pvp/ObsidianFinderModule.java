package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.world.level.block.Blocks;

/** A discreet frame on the obsidian you can see around you. Nothing behind a wall is shown. */
public final class ObsidianFinderModule extends Module {
	private static final int MAX = 64;
	private final NumberSetting radius = settings.number("radius", 6, 3, 10, 1).unit(" m");
	private final ColorSetting color = settings.color("color", 0xFF7FB8FF, false);
	private final NumberSetting opacity = settings.number("opacity", 0.4, 0.1, 1.0, 0.05);
	private final NumberSetting width = settings.number("width", 0.04, 0.02, 0.1, 0.01);
	private final VisibleBlocks obsidian = new VisibleBlocks(state -> state.is(Blocks.OBSIDIAN));

	public ObsidianFinderModule() {
		super("obsidian_finder", ModuleCategory.CRYSTAL_PVP, Icons.EYE, false);
		PvpFx.onWorld((buffers, pose) -> {
			if (!isEnabled()) return;
			var found = obsidian.found();
			for (int i = 0; i < Math.min(MAX, found.size()); i++) {
				PvpFx.frame(buffers, pose, found.get(i), Colors.fade(color.argb(), opacity.floatValue()), width.floatValue());
			}
		});
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> obsidian.tick(e.client, radius.intValue()));
	}

	@Override
	protected void onDisable() {
		obsidian.clear();
	}
}
