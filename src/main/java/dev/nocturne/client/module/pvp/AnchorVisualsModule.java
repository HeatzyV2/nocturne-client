package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.phys.Vec3;

/** Frames the anchors you can see in a colour that tells empty from charged, with the charge count above. */
public final class AnchorVisualsModule extends Module {
	private final ColorSetting charged = settings.color("charged_color", 0xFFFFC857, false);
	private final ColorSetting empty = settings.color("empty_color", 0xFF8A88A0, false);
	private final NumberSetting opacity = settings.number("opacity", 0.6, 0.1, 1.0, 0.05);
	private final NumberSetting width = settings.number("width", 0.05, 0.02, 0.1, 0.01);
	private final BoolSetting charges = settings.bool("show_charges", true);
	private final VisibleBlocks anchors = new VisibleBlocks(state -> state.is(Blocks.RESPAWN_ANCHOR));

	public AnchorVisualsModule() {
		super("anchor_visuals", ModuleCategory.ANCHOR_PVP, Icons.EYE, false);
		PvpFx.onWorld((buffers, pose) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!isEnabled() || mc.level == null) return;
			for (BlockPos pos : anchors.found()) {
				var state = mc.level.getBlockState(pos);
				if (!state.is(Blocks.RESPAWN_ANCHOR)) continue;
				int charge = state.getValue(RespawnAnchorBlock.CHARGE);
				int argb = Colors.fade((charge > 0 ? charged : empty).argb(), opacity.floatValue());
				PvpFx.frame(buffers, pose, pos, argb, width.floatValue());
				if (charges.value()) PvpFx.label(buffers, pose, Vec3.atCenterOf(pos).add(0, 0.95, 0), charge + "/4", argb | 0xFF000000, 1);
			}
		});
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> anchors.tick(e.client, 8));
	}

	@Override
	protected void onDisable() {
		anchors.clear();
	}
}
