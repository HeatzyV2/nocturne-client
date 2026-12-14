package dev.nocturne.client.module.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Line of sight from your eyes, so that nothing behind a wall is ever reported. */
final class Sight {
	private Sight() {
	}

	static boolean entity(Minecraft mc, Entity entity) {
		return !entity.isInvisible() && (clear(mc, entity.getBoundingBox().getCenter(), null) || clear(mc, entity.getEyePosition(), null));
	}

	/** Whether at least one exposed face of the block can be seen. */
	static boolean block(Minecraft mc, BlockPos pos) {
		Vec3 eye = mc.player.getEyePosition();
		for (Direction face : Direction.values()) {
			Vec3 point = Vec3.atCenterOf(pos).add(face.getStepX() * 0.501, face.getStepY() * 0.501, face.getStepZ() * 0.501);
			// Faces turned away from you, or covered by a solid neighbour, cannot be seen.
			if (eye.subtract(point).dot(new Vec3(face.getStepX(), face.getStepY(), face.getStepZ())) <= 0) continue;
			if (mc.level.getBlockState(pos.relative(face)).isSolidRender()) continue;
			if (clear(mc, point, pos)) return true;
		}
		return false;
	}

	private static boolean clear(Minecraft mc, Vec3 to, BlockPos target) {
		BlockHitResult hit = mc.level.clip(new ClipContext(mc.player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
		return hit.getType() == HitResult.Type.MISS || hit.getBlockPos().equals(target);
	}
}
