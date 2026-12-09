package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.deathfx.config.DeathAnimationType;
import dev.nocturne.deathfx.config.DeathAnimationsConfig;

/** Cinematic death animations (ported from Nocturne 1.1). */
public final class DeathAnimationsModule extends Module {
	private final EnumSetting<DeathAnimationType> animation = settings.choice("animation", DeathAnimationType.GUNSHOT);
	private final BoolSetting random = settings.bool("random", false);
	private final NumberSetting speed = settings.number("speed", 1.0, 0.25, 2.5, 0.05);

	public DeathAnimationsModule() {
		super("death_animations", ModuleCategory.VISUAL, Icons.FLAME, false);
		animation.visibleWhen(() -> !random.value());
		PortedSync.bind(this, () -> {
			DeathAnimationsConfig c = DeathAnimationsConfig.getInstance();
			c.setEnabled(isEnabled());
			c.setSelectedAnimation(animation.value());
			c.setRandomAnimation(random.value());
			c.setAnimationSpeed(speed.floatValue());
		});
	}
}
