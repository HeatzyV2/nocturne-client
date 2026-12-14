package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;

/** Removes container titles and the dimmed backdrop. */
public final class CleanContainersModule extends Module {
	public final BoolSetting hideTitles = settings.bool("hide_titles", true);
	public final BoolSetting hideDim = settings.bool("hide_dim", true);

	public CleanContainersModule() {
		super("clean_containers", ModuleCategory.VISUAL, Icons.GRID, false);
	}
}
