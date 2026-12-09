package dev.nocturne.client.module.ported;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.tags.config.NocturneTagsConfig;

/** Nocturne ranks next to member names, and their capes (ported from Nocturne 1.1). */
public final class NoirTagsModule extends Module {
	private final BoolSetting tags = settings.bool("tags", true);
	private final BoolSetting capes = settings.bool("capes", true);

	public NoirTagsModule() {
		super("noir_tags", ModuleCategory.VISUAL, Icons.TAG, false);
		PortedSync.bind(this, () -> {
			NocturneTagsConfig c = NocturneTagsConfig.getInstance();
			c.setEnabled(isEnabled() && tags.value());
			c.setCapesEnabled(isEnabled() && capes.value());
		});
	}
}
