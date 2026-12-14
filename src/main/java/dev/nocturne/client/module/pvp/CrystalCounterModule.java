package dev.nocturne.client.module.pvp;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Items;

/** End Crystals you carry. */
public final class CrystalCounterModule extends TextHudModule {
	public CrystalCounterModule() {
		super("crystal_counter", ModuleCategory.CRYSTAL_PVP, Icons.LAYERS, false, HudAnchor.TOP_LEFT, 4, 104);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		return Integer.toString(CarriedCount.of(mc, Items.END_CRYSTAL));
	}

	@Override
	protected String previewValue() {
		return "64";
	}
}
