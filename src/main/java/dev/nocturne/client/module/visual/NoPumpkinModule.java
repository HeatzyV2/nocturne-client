package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;

/** Hides the carved pumpkin overlay (see GuiVisualsMixin). */
public final class NoPumpkinModule extends Module {
	public NoPumpkinModule() {
		super("no_pumpkin", ModuleCategory.VISUAL, Icons.EYE, false);
	}
}
