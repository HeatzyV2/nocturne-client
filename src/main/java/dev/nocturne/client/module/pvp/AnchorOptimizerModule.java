package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Immediate feedback on your own Respawn Anchor clicks: the charge sound plays at once, and an anchor you set off
 * stops being drawn until the server answers. Presentation only: the block stays in the world, keeps its collision
 * and is still what your clicks reach. The server's block update, or the delay, puts it back on screen.
 *
 * <p>Independent implementation of the feedback described by Walksy's Anchor Optimizer (MIT); no code taken from
 * it. That mod also removes the blocks client-side and redirects the crosshair, which Nocturne deliberately does
 * not do.</p>
 */
public final class AnchorOptimizerModule extends Module {
	private final BoolSetting chargeSound = settings.bool("charge_sound", true);
	private final BoolSetting hideOnUse = settings.bool("hide_on_use", true);
	private final NumberSetting restore = settings.number("restore_after", 20, 5, 40, 1).unit(" ticks");
	private final PendingHides<BlockPos> hidden = new PendingHides<>();
	/** Charges already heard here, whose server echo must not play a second time. */
	private final PendingHides<BlockPos> echoes = new PendingHides<>();

	public AnchorOptimizerModule() {
		super("anchor_optimizer", ModuleCategory.ANCHOR_PVP, Icons.ZAP, false);
		restore.visibleWhen(hideOnUse::value);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> {
			hidden.tick(AnchorOptimizerModule::redraw);
			echoes.tick(pos -> {
			});
		});
		on(WorldChangeEvent.class, e -> reset());
	}

	@Override
	protected void onDisable() {
		reset();
	}

	private void reset() {
		hidden.clear(AnchorOptimizerModule::redraw);
		echoes.clear(pos -> {
		});
	}

	/** You are adding glowstone (AnchorUseMixin, client side). */
	public void charging(Level level, BlockPos pos) {
		if (!isEnabled() || !chargeSound.value()) return;
		level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 1, false);
		echoes.hide(pos.immutable(), 40);
	}

	/** You are using a charged anchor without glowstone; where anchors do not work, that sets it off. */
	public void using(Level level, BlockPos pos, BlockState state) {
		if (!isEnabled() || !hideOnUse.value() || state.getValue(RespawnAnchorBlock.CHARGE) == 0
				|| level.environmentAttributes().getValue(EnvironmentAttributes.RESPAWN_ANCHOR_WORKS, pos)) return;
		hidden.hide(pos.immutable(), restore.intValue());
		redraw(pos);
	}

	/** True when the server's charge sound at this spot was already played here. */
	public boolean consumeEcho(double x, double y, double z) {
		return isEnabled() && echoes.release(BlockPos.containing(x, y, z));
	}

	/** The server sent the real state of this block. */
	public void serverUpdated(BlockPos pos) {
		if (!hidden.isEmpty() && hidden.release(pos)) redraw(pos);
	}

	/** Read while chunks are built (SectionCompilerMixin), possibly off thread. */
	public boolean isHidden(BlockPos pos) {
		return !hidden.isEmpty() && hidden.isHidden(pos);
	}

	private static void redraw(BlockPos pos) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.levelRenderer != null && mc.level != null) {
			mc.levelRenderer.setBlocksDirty(pos.getX(), pos.getY(), pos.getZ(), pos.getX(), pos.getY(), pos.getZ());
		}
	}
}
