package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;

/** Glass with a thin frame and a faint tint, from a built-in pack. */
public final class ClearGlassModule extends Module {
	private final BuiltinPacks packs = new BuiltinPacks("clear_glass");

	public ClearGlassModule() {
		super("clear_glass", ModuleCategory.VISUAL, Icons.LAYERS, false);
	}

	@Override
	protected void onEnable() {
		packs.select("clear_glass");
	}

	@Override
	protected void onDisable() {
		packs.select(null);
	}
}
