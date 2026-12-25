package dev.nocturne.client.module.combat;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** Vanilla entity hitboxes (what F3 + B shows), kept on with a module and a keybind. */
public final class HitboxesModule extends Module {
	private final ColorSetting color = settings.color("color", 0xFFFFFFFF, true);
	private final BoolSetting hurt = settings.bool("hurt", true);
	private final ColorSetting hurtColor = settings.color("hurt_color", 0xFFFF4040, true);

	public HitboxesModule() {
		super("hitboxes", ModuleCategory.COMBAT, Icons.GRID, false);
		hurtColor.visibleWhen(hurt::value);
	}

	/** Box colour of an entity: vanilla white unless this module says otherwise. */
	public int colorFor(Entity entity, int vanilla) {
		if (!isEnabled()) return vanilla;
		return hurt.value() && entity instanceof LivingEntity living && living.hurtTime > 0 ? hurtColor.argb() : color.argb();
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
