package dev.nocturne.client.hud;

import dev.nocturne.client.config.ProfileCodec;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.SettingGroup;

/** A module that owns a HUD element. Its layout and style are stored with the module in every profile. */
public abstract class HudModule extends Module implements HudContent, ProfileCodec.HudSettingsHolder {
	protected final HudElement hud;

	protected HudModule(String id, ModuleCategory category, char icon, boolean defaultEnabled,
						HudAnchor anchor, double x, double y) {
		super(id, category, icon, defaultEnabled);
		this.hud = new HudElement(id, this, anchor, x, y);
	}

	@Override
	protected void onAttach(Runnable settingsChanged) {
		hud.settings.setChangeListener(settingsChanged);
	}

	public final HudElement hud() {
		return hud;
	}

	@Override
	public final SettingGroup hudSettings() {
		return hud.settings;
	}
}
