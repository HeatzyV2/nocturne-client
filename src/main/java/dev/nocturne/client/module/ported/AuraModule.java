package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.aura.AuraColor;
import dev.nocturne.client.aura.AuraStyle;
import dev.nocturne.client.aura.AuraTargetMode;

/** Animated auras around players (ported from Nocturne 1.1). */
public final class AuraModule extends Module {
	private final EnumSetting<AuraStyle> style = settings.choice("style", AuraStyle.GLOWING_ORBS);
	private final EnumSetting<AuraColor> color = settings.choice("color", AuraColor.NEON_CYAN);
	private final EnumSetting<AuraTargetMode> target = settings.choice("target", AuraTargetMode.SELF);
	private final BoolSetting firstPerson = settings.bool("first_person", true);

	public AuraModule() {
		super("aura", ModuleCategory.VISUAL, Icons.STAR, false);
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setAuraStyle(style.value());
			c.setAuraColor(color.value());
			c.setAuraTargetMode(target.value());
			c.setAuraShowInFirstPerson(firstPerson.value());
			c.setAuraEnabled(isEnabled());
		});
	}

	/** The aura other Nocturne players see on you, or null. */
	public String sharedStyle() {
		return isEnabled() && target.value().includesSelf() ? style.value().getId() : null;
	}

	public String sharedColor() {
		return isEnabled() ? color.value().getId() : null;
	}
}
