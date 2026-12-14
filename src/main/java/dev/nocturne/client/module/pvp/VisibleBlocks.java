package dev.nocturne.client.module.pvp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** The blocks of one kind you can currently see around you, nearest first; refreshed twice a second at most. */
final class VisibleBlocks {
	private static final int INTERVAL = 10;
	private final Predicate<BlockState> wanted;
	private List<BlockPos> found = List.of();
	private int wait;

	VisibleBlocks(Predicate<BlockState> wanted) {
		this.wanted = wanted;
	}

	List<BlockPos> tick(Minecraft mc, int radius) {
		if (mc.player == null || mc.level == null) {
			clear();
		} else if (--wait <= 0) {
			wait = INTERVAL;
			List<BlockPos> next = new ArrayList<>();
			BlockPos at = mc.player.blockPosition();
			for (BlockPos pos : BlockPos.betweenClosed(at.offset(-radius, -radius, -radius), at.offset(radius, radius, radius))) {
				if (wanted.test(mc.level.getBlockState(pos)) && Sight.block(mc, pos)) next.add(pos.immutable());
			}
			next.sort(Comparator.comparingDouble(at::distSqr));
			found = next;
		}
		return found;
	}

	List<BlockPos> found() {
		return found;
	}

	void clear() {
		found = List.of();
		wait = 0;
	}
}
