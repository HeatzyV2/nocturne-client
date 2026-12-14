package dev.nocturne.client.module.pvp;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** Respawn Anchors you carry. */
public final class AnchorCounterModule extends TextHudModule {
	public AnchorCounterModule() {
		super("anchor_counter", ModuleCategory.ANCHOR_PVP, Icons.LAYERS, false, HudAnchor.TOP_LEFT, 4, 118);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		return Integer.toString(CarriedCount.of(mc, Items.RESPAWN_ANCHOR));
	}

	@Override
	protected String previewValue() {
		return "16";
	}
}
