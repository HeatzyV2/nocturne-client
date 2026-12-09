package dev.nocturne.client.module.combat;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;

/** Vanilla entity hitboxes (what F3 + B shows), kept on with a module and a keybind. */
public final class HitboxesModule extends Module {
	public HitboxesModule() {
		super("hitboxes", ModuleCategory.COMBAT, Icons.GRID, false);
	}

	@Override
	protected void onEnable() {
		// Re-applied on ticks: the debug entries may not exist yet when the profile is loaded at startup.
		on(dev.nocturne.client.core.event.TickEvent.class, e -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc != null && mc.debugEntries != null
					&& mc.debugEntries.getStatus(DebugScreenEntries.ENTITY_HITBOXES) != DebugScreenEntryStatus.ALWAYS_ON) {
				set(DebugScreenEntryStatus.ALWAYS_ON);
			}
		});
	}

	@Override
	protected void onDisable() {
		set(DebugScreenEntryStatus.NEVER);
	}

	private static void set(DebugScreenEntryStatus status) {
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.debugEntries != null) mc.debugEntries.setStatus(DebugScreenEntries.ENTITY_HITBOXES, status);
	}
}
