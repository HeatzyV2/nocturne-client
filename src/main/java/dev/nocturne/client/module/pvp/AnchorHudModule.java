package dev.nocturne.client.module.pvp;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.Vec3;

/** The Respawn Anchors you can see nearby: how many, and the closest one's distance and charges. */
public final class AnchorHudModule extends TextHudModule {
	private final NumberSetting range = settings.number("range", 8, 4, 12, 1).unit(" m");
	private final VisibleBlocks anchors = new VisibleBlocks(state -> state.is(Blocks.RESPAWN_ANCHOR));

	public AnchorHudModule() {
		super("anchor_hud", ModuleCategory.ANCHOR_PVP, Icons.TARGET, false, HudAnchor.TOP_LEFT, 4, 160);
	}

	@Override
	protected String computeValue(Minecraft mc) {
		var found = anchors.tick(mc, range.intValue());
		if (found.isEmpty()) return "0";
		var state = mc.level.getBlockState(found.getFirst());
		if (!state.is(Blocks.RESPAWN_ANCHOR)) return "0";
		double distance = Math.sqrt(mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(found.getFirst())));
		return found.size() + String.format(Locale.ROOT, "  %.1f m  %d/4", distance, state.getValue(RespawnAnchorBlock.CHARGE));
	}

	@Override
	protected void onDisable() {
		anchors.clear();
	}

	@Override
	protected String previewValue() {
		return "1  3.0 m  2/4";
	}
}
