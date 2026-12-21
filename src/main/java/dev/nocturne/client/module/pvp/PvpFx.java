package dev.nocturne.client.module.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.module.visual.WorldFx;
import java.util.function.BiConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Camera;
import dev.nocturne.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** World drawing for the PvP modules. Everything is depth-tested: walls hide it, like any block. */
final class PvpFx {
	private static final float OUT = 0.003f;

	private PvpFx() {
	}

	static void onWorld(Module module, BiConsumer<MultiBufferSource.BufferSource, PoseStack> draw) {
		WorldRenderEvents.END_MAIN.register(context -> {
			if (!module.isEnabled() || Minecraft.getInstance().options.hideGui || context.matrices() == null
					|| !(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
			draw.accept(buffers, context.matrices());
			buffers.endBatch();
		});
	}

	/** A thin frame on each face of a block. */
	static void frame(MultiBufferSource.BufferSource buffers, PoseStack pose, BlockPos pos, int argb, float width) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		VertexConsumer c = buffers.getBuffer(WorldFx.LIGHT);
		Matrix4f m = pose.last().pose();
		float x = (float) (pos.getX() - camera.x), y = (float) (pos.getY() - camera.y), z = (float) (pos.getZ() - camera.z);
		float w = width, v = 1 - width;
		for (int axis = 0; axis < 3; axis++) {
			for (int side = 0; side < 2; side++) {
				float depth = side == 0 ? -OUT : 1 + OUT;
				quad(c, m, x, y, z, axis, depth, 0, 0, 1, w, argb);
				quad(c, m, x, y, z, axis, depth, 0, v, 1, 1, argb);
				quad(c, m, x, y, z, axis, depth, 0, w, w, v, argb);
				quad(c, m, x, y, z, axis, depth, v, w, 1, v, argb);
			}
		}
	}

	private static void quad(VertexConsumer c, Matrix4f m, float x, float y, float z, int axis, float depth,
			float u0, float v0, float u1, float v1, int argb) {
		float[][] corners = {{u0, v0}, {u1, v0}, {u1, v1}, {u0, v1}};
		for (float[] p : corners) {
			if (axis == 0) c.addVertex(m, x + depth, y + p[1], z + p[0]).setColor(argb);
			else if (axis == 1) c.addVertex(m, x + p[0], y + depth, z + p[1]).setColor(argb);
			else c.addVertex(m, x + p[0], y + p[1], z + depth).setColor(argb);
		}
	}

	static void label(MultiBufferSource.BufferSource buffers, PoseStack pose, Vec3 at, String text, int argb, float scale) {
		Minecraft mc = Minecraft.getInstance();
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 offset = at.subtract(camera.position());
		pose.pushPose();
		pose.translate(offset.x, offset.y, offset.z);
		pose.mulPose(camera.rotation());
		pose.scale(0.02F * scale, -0.02F * scale, 0.02F * scale);
		mc.font.drawInBatch(text, -mc.font.width(text) / 2.0F, 0, argb, false, pose.last().pose(), buffers,
				Font.DisplayMode.NORMAL, 0x60000000, 0xF000F0);
		pose.popPose();
	}
}
