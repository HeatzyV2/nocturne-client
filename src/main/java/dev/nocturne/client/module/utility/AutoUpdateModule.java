package dev.nocturne.client.module.utility;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.update.AutoUpdater;

/** Keeps a hand-installed Nocturne jar up to date from the GitHub releases; the new jar is installed when the game closes. */
public final class AutoUpdateModule extends Module {
	public AutoUpdateModule() {
		super("auto_update", ModuleCategory.UTILITY, Icons.DOWNLOAD, true);
	}

	@Override
	protected void onEnable() {
		AutoUpdater.checkOnce();
	}
}
