package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;

/** Moves, rotates and scales the held item (ported from Nocturne 1.1). */
public final class ViewmodelModule extends Module {
	private final NumberSetting x = settings.number("x", 0, -1, 1, 0.05);
	private final NumberSetting y = settings.number("y", 0, -1, 1, 0.05);
	private final NumberSetting z = settings.number("z", 0, -1.5, 1.5, 0.05);
	private final NumberSetting scale = settings.number("scale", 1, 0.25, 2, 0.05);
	private final NumberSetting pitch = settings.number("pitch", 0, -90, 90, 5);
	private final NumberSetting yaw = settings.number("yaw", 0, -90, 90, 5);
	private final NumberSetting roll = settings.number("roll", 0, -90, 90, 5);
	private final BoolSetting offhand = settings.bool("offhand", false);

	public ViewmodelModule() {
		super("viewmodel", ModuleCategory.VISUAL, Icons.MOVE, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setViewmodelX(x.floatValue());
			c.setViewmodelY(y.floatValue());
			c.setViewmodelZ(z.floatValue());
			c.setViewmodelScale(scale.floatValue());
			c.setViewmodelPitch(pitch.floatValue());
			c.setViewmodelYaw(yaw.floatValue());
			c.setViewmodelRoll(roll.floatValue());
			c.setViewmodelAffectOffhand(offhand.value());
			c.setViewmodelEnabled(isEnabled());
		});
	}
}
