package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Shortens swords held in first person (see HeldItemVisualsMixin). Reach is unchanged. */
public final class ShortSwordsModule extends Module {
	public final NumberSetting length = settings.number("length", 0.7, 0.4, 0.9, 0.05);

	public ShortSwordsModule() {
		super("short_swords", ModuleCategory.VISUAL, Icons.SWORD, false);
	}
}
