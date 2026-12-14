package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;

/** Replaces the Totem of Undying texture with one of Nocturne's. */
public final class TotemStyleModule extends Module {
	public enum Style { MOON, GEM }

	private final EnumSetting<Style> style = settings.choice("style", Style.MOON);
	private final BuiltinPacks packs = new BuiltinPacks("totem_moon", "totem_gem");

	public TotemStyleModule() {
		super("totem_style", ModuleCategory.VISUAL, Icons.PALETTE, false);
		style.onChange(v -> apply());
	}

	private void apply() {
		packs.select(isEnabled() ? "totem_" + style.value().name().toLowerCase(java.util.Locale.ROOT) : null);
	}

	@Override
	protected void onEnable() {
		apply();
	}

	@Override
	protected void onDisable() {
		apply();
	}
}
