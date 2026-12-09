package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Look around without turning the player: hold Left Alt (ported from Nocturne 1.1). */
public final class FreelookModule extends Module {
	private final BoolSetting toggleMode = settings.bool("toggle_mode", false);

	public FreelookModule() {
		super("freelook", ModuleCategory.VISUAL, Icons.EYE, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setFreelookToggleMode(toggleMode.value());
			c.setFreelookEnabled(isEnabled());
		});
	}
}
