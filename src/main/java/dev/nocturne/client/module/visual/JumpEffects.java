package dev.nocturne.client.module.visual;

import dev.nocturne.client.fx.SpriteParticle;
import dev.nocturne.client.ui.theme.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** The jump effects, except the ring of light which {@link JumpCirclesModule} draws itself. */
final class JumpEffects {
	enum JumpEffect {
		CIRCLE, SPARKLES, SHOCKWAVE, BLOCKS, HEARTS, PETALS, FLAMES, NOTES, STARS, SNOW, RAINBOW, BUTTERFLIES, LEAVES, BILLS, SPIRAL, FIREFLIES,
		GALAXY, BOLT, BUBBLES, FAIRY, HALO
	}

	private record Pop(BlockPos pos, BlockState state, long start) {
	}

	private static final Random RANDOM = new Random();
	private static final double TAU = Math.PI * 2;
	private static final float[][] RAINBOW = {{1.0F, 0.2F, 0.22F}, {1.0F, 0.55F, 0.1F}, {1.0F, 0.92F, 0.2F}, {0.25F, 0.9F, 0.35F}, {0.2F, 0.6F, 1.0F},
			{0.35F, 0.3F, 0.95F}, {0.7F, 0.3F, 0.95F}};
	private static final float[] WHITE = {1, 1, 1};
	private static final float[] GOLD = {1.0F, 0.82F, 0.35F};
	private static final long POP_MS = 450;
	private static final List<Pop> POPS = new ArrayList<>();
	/** Horizontal speed of the jumping player: the halo follows it. */
	private static double mx, mz;

	private JumpEffects() {
	}

	/** Null for an unknown id (a newer version of the mod). */
	static JumpEffect byId(String id) {
		if (id == null) return null;
		for (JumpEffect e : JumpEffect.values()) if (e.name().toLowerCase(Locale.ROOT).equals(id)) return e;
		return null;
	}

	static void play(Minecraft mc, JumpEffect effect, AbstractClientPlayer player, int colorA, int colorB) {
		ClientLevel level = mc.level;
		double x = player.getX(), z = player.getZ();
		double y = player.yo < player.getY() && player.getY() - player.yo < 1.2 ? player.yo : player.getY();
		mx = player.getX() - player.xo;
		mz = player.getZ() - player.zo;
		float[] a = rgb(colorA), b = rgb(colorB);
		switch (effect) {
			case CIRCLE -> {
			}
			case SPARKLES -> sparkles(level, x, y, z, a, b);
			case SHOCKWAVE -> wave(level, x, y, z, a, b);
			case BLOCKS -> blocks(level, x, y, z);
			case HEARTS -> hearts(level, x, y, z, a, b);
			case PETALS -> petals(level, x, y, z, a, b);
			case FLAMES -> flames(level, x, y, z, a, b);
			case NOTES -> notes(level, x, y, z, a, b);
			case STARS -> stars(level, x, y, z, a, b);
			case SNOW -> snow(level, x, y, z, a, b);
			case RAINBOW -> arc(level, x, y, z, a, b);
			case BUTTERFLIES -> butterflies(level, x, y, z, a);
			case LEAVES -> leaves(level, x, y, z, a);
			case BILLS -> bills(level, x, y, z);
			case SPIRAL -> spiral(level, x, y, z, a, b);
			case FIREFLIES -> fireflies(level, x, y, z, a);
			case GALAXY -> galaxy(level, x, y, z, a);
			case BOLT -> bolt(level, x, y, z, a);
			case BUBBLES -> bubbles(level, x, y, z, a, b);
			case FAIRY -> fairy(level, x, y, z, a, b);
			case HALO -> halo(level, x, y, z);
		}
	}

	/** The ground around you jumps too. Drawn over the real blocks, which never move. */
	private static void blocks(ClientLevel level, double x, double y, double z) {
		if (POPS.size() > 200) return;
		BlockPos base = BlockPos.containing(x, y - 0.5, z);
		long now = System.currentTimeMillis();
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				double distance = Math.sqrt(dx * dx + dz * dz);
				if (distance < 0.9 || distance > 3) continue;
				BlockPos pos = base.offset(dx, 0, dz);
				BlockState state = level.getBlockState(pos);
				if (state.getRenderShape() == RenderShape.MODEL && state.isCollisionShapeFullBlock(level, pos)
						&& level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()) {
					POPS.add(new Pop(pos, state, now + Math.round(distance * 80)));
				}
			}
		}
	}

	static void renderBlocks(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (POPS.isEmpty() || mc.level == null || context.commandQueue() == null) return;
		long now = System.currentTimeMillis();
		POPS.removeIf(p -> now - p.start > POP_MS);
		Vec3 cam = context.worldState().cameraRenderState.pos;
		var pose = context.matrices();
		for (Pop p : POPS) {
			if (now < p.start) continue;
			double lift = 0.42 * Math.sin(Math.PI * (now - p.start) / POP_MS);
			pose.pushPose();
			pose.translate(p.pos.getX() - cam.x - 0.003, p.pos.getY() - cam.y + lift, p.pos.getZ() - cam.z - 0.003);
			pose.scale(1.006f, 1.006f, 1.006f);
			context.commandQueue().submitBlock(pose, p.state, LevelRenderer.getLightColor(mc.level, p.pos.above()), OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}

	private static float[] rgb(int c) {
		return new float[]{Colors.r(c) / 255f, Colors.g(c) / 255f, Colors.b(c) / 255f};
	}

	private static float[] mixW(float[] c, float t) {
		return new float[]{c[0] + (1 - c[0]) * t, c[1] + (1 - c[1]) * t, c[2] + (1 - c[2]) * t};
	}

	private static SpriteParticle p(ClientLevel level, double x, double y, double z, String sprite, int frames, int life, float[] c) {
		return new SpriteParticle(level, x, y, z, sprite, frames, life, c[0], c[1], c[2]);
	}

	private static void add(SpriteParticle p) {
		Minecraft.getInstance().particleEngine.add(p);
	}

	private static double rnd(double min, double max) {
		return min + RANDOM.nextDouble() * (max - min);
	}

	private static void sparkles(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 18; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.06, 0.15);
			SpriteParticle p2 = p(level, x, y + 0.1, z, "sparkle", 8, 14 + RANDOM.nextInt(8), i % 3 == 0 ? mixW(a, 0.5F) : (i % 2 == 0 ? a : b));
			p2.frameByLife = true;
			p2.setSize(0.06F + RANDOM.nextFloat() * 0.04F);
			p2.setVel(Math.cos(d) * d2, rnd(0.08, 0.2), Math.sin(d) * d2);
			p2.drag = 0.88;
			p2.gravityAcc = 0.008;
			add(p2);
		}
	}

	private static void wave(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		byte n = 32;

		for (int i = 0; i < n; ++i) {
			double d = (double)i * TAU / (double)n;
			SpriteParticle p2 = p(level, x + Math.cos(d) * 0.25, y + 0.06, z + Math.sin(d) * 0.25, "glow", 1, 14, a);
			p2.setSize(0.13F);
			p2.grow = -0.006F;
			p2.baseAlpha = 0.9F;
			p2.setVel(Math.cos(d) * 0.24, 0, Math.sin(d) * 0.24);
			p2.drag = 0.86;
			add(p2);
			if (i % 2 == 0) {
				SpriteParticle p3 = p(level, x + Math.cos(d) * 0.2, y + 0.08, z + Math.sin(d) * 0.2, "mote", 1, 12, mixW(b, 0.3F));
				p3.setSize(0.05F);
				p3.setVel(Math.cos(d) * 0.15, 0.01, Math.sin(d) * 0.15);
				p3.drag = 0.88;
				add(p3);
			}
		}
	}

	private static void hearts(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 7; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.2, 0.6);
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + rnd(0.2, 0.9), z + Math.sin(d) * d2, "heart", 4, 26 + RANDOM.nextInt(10), i % 2 == 0 ? a : mixW(a, 0.35F));
			p2.setSize(0.1F + RANDOM.nextFloat() * 0.05F);
			p2.setVel(Math.cos(d) * 0.02, rnd(0.04, 0.08), Math.sin(d) * 0.02);
			p2.drag = 0.96;
			p2.sway = 0.02;
			add(p2);
		}
	}

	private static void petals(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 14; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.05, 0.12);
			double d3 = y + rnd(0.3, 1.2);
			int i2 = RANDOM.nextInt(4);
			SpriteParticle p2 = p(level, x, d3, z, "petal_g_" + i2, 1, 40 + RANDOM.nextInt(15), i % 3 == 0 ? b : a);
			p2.setSize(0.07F + RANDOM.nextFloat() * 0.03F);
			p2.setVel(Math.cos(d) * d2, rnd(0.08, 0.16), Math.sin(d) * d2);
			p2.drag = 0.92;
			p2.gravityAcc = 0.004;
			p2.spin = (float)(RANDOM.nextBoolean() ? 1 : -1) * (0.08F + RANDOM.nextFloat() * 0.1F);
			p2.sway = 0.03;
			add(p2);
		}
	}

	private static void flames(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 16; ++i) {
			double d = (double)i * TAU / 16 + rnd(-0.15, 0.15);
			double d2 = rnd(0.3, 0.5);
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + 0.05, z + Math.sin(d) * d2, "flame_g", 4, 16 + RANDOM.nextInt(8), i % 2 == 0 ? mixW(a, 0.25F) : b);
			p2.frameByLife = true;
			p2.setSize(0.08F + RANDOM.nextFloat() * 0.04F);
			p2.setVel(0, rnd(0.05, 0.1), 0);
			p2.drag = 0.95;
			p2.grow = -0.003F;
			add(p2);
		}
	}

	private static void notes(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 6; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.3, 0.7);
			double d3 = x + Math.cos(d) * d2;
			double d4 = y + rnd(0.4, 1.4);
			double d5 = z + Math.sin(d) * d2;
			int i2 = RANDOM.nextInt(2);
			SpriteParticle p2 = p(level, d3, d4, d5, "note_" + i2, 1, 30 + RANDOM.nextInt(12), i % 2 == 0 ? a : b);
			p2.setSize(0.11F + RANDOM.nextFloat() * 0.04F);
			p2.setVel(0, rnd(0.03, 0.06), 0);
			p2.drag = 0.97;
			p2.sway = 0.04;
			add(p2);
		}
	}

	private static void stars(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		SpriteParticle p2 = p(level, x, y + 0.6, z, "nova_argent", 8, 14, a);
		p2.frameByLife = true;
		p2.setSize(0.35F);
		add(p2);

		for (int i = 0; i < 12; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.05, 0.12);
			SpriteParticle p3 = p(level, x, y + 0.6, z, "star_argent", 8, 20 + RANDOM.nextInt(10), a);
			p3.frameByLife = true;
			p3.setSize(0.08F + RANDOM.nextFloat() * 0.05F);
			p3.setVel(Math.cos(d) * d2, rnd(0.05, 0.18), Math.sin(d) * d2);
			p3.drag = 0.9;
			p3.gravityAcc = 0.004;
			add(p3);
		}
	}

	private static void snow(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 26; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.03, 0.09);
			SpriteParticle p2 = p(level, x + Math.cos(d) * 0.15, y + 0.05, z + Math.sin(d) * 0.15, "aura_snow", 2, 30 + RANDOM.nextInt(16), mixW(i % 2 == 0 ? a : b, 0.6F));
			p2.frameOffset = RANDOM.nextInt(2);
			p2.frameTicks = 99;
			p2.setSize(0.045F + RANDOM.nextFloat() * 0.03F);
			p2.setVel(Math.cos(d) * d2, rnd(0.06, 0.14), Math.sin(d) * d2);
			p2.drag = 0.9;
			p2.gravityAcc = 0.006;
			p2.sway = 0.01;
			add(p2);
		}

		byte n = 24;

		for (int i2 = 0; i2 < n; ++i2) {
			double d3 = (double)i2 * TAU / (double)n;
			SpriteParticle p3 = p(level, x + Math.cos(d3) * 0.2, y + 0.04, z + Math.sin(d3) * 0.2, "glow", 1, 16, mixW(a, 0.7F));
			p3.setSize(0.08F);
			p3.grow = -0.004F;
			p3.baseAlpha = 0.7F;
			p3.setVel(Math.cos(d3) * 0.12, 0, Math.sin(d3) * 0.12);
			p3.drag = 0.85;
			add(p3);
		}
	}

	private static void arc(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 7; ++i) {
			float[] rgb = RAINBOW[i];
			double d = 0.18 + (double)i * 0.11;
			int i2 = 26 + i * 4;

			for (int i3 = 0; i3 < i2; ++i3) {
				double d2 = (double)i3 * TAU / (double)i2;
				SpriteParticle p2 = p(level, x + Math.cos(d2) * d, y + 0.05 + (double)i * 0.002, z + Math.sin(d2) * d, "glow", 1, 20 + i, rgb);
				p2.setSize(0.085F);
				p2.baseAlpha = 0.9F;
				p2.grow = -0.002F;
				double d3 = 0.05 + (double)i * 0.012;
				p2.setVel(Math.cos(d2) * d3, 0, Math.sin(d2) * d3);
				p2.drag = 0.9;
				add(p2);
			}
		}

		for (int i4 = 0; i4 < 14; ++i4) {
			double d4 = rnd(0, TAU);
			double d5 = rnd(0.04, 0.1);
			SpriteParticle p3 = p(level, x, y + 0.08, z, "sparkle", 8, 16 + RANDOM.nextInt(8), RAINBOW[i4 % 7]);
			p3.frameByLife = true;
			p3.setSize(0.06F);
			p3.setVel(Math.cos(d4) * d5, rnd(0.05, 0.12), Math.sin(d4) * d5);
			p3.drag = 0.88;
			p3.gravityAcc = 0.006;
			add(p3);
		}
	}

	private static void butterflies(ClientLevel level, double x, double y, double z, float[] a) {
		for (int i = 0; i < 6; ++i) {
			double d = rnd(0, TAU);
			SpriteParticle p2 = p(level, x + Math.cos(d) * 0.3, y + 0.3, z + Math.sin(d) * 0.3, "butterfly_argent", 8, 34 + RANDOM.nextInt(14), a);
			p2.setSize(0.12F);
			p2.setVel(Math.cos(d) * 0.05, rnd(0.05, 0.1), Math.sin(d) * 0.05);
			p2.drag = 0.95;
			p2.sway = 0.02;
			add(p2);
		}
	}

	private static void leaves(ClientLevel level, double x, double y, double z, float[] a) {
		for (int i = 0; i < 16; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.05, 0.12);
			SpriteParticle p2 = p(level, x, y + 0.1, z, "aura_leaf", 4, 34 + RANDOM.nextInt(14), i % 3 == 0 ? mixW(a, 0.3F) : WHITE);
			p2.frameOffset = RANDOM.nextInt(4);
			p2.frameTicks = 99;
			p2.setSize(0.07F + RANDOM.nextFloat() * 0.03F);
			p2.setVel(Math.cos(d) * d2, rnd(0.12, 0.22), Math.sin(d) * d2);
			p2.drag = 0.92;
			p2.gravityAcc = 0.006;
			p2.sway = 0.02;
			p2.spin = (float)rnd(-0.2, 0.2);
			add(p2);
		}
	}

	private static void bills(ClientLevel level, double x, double y, double z) {
		for (int i = 0; i < 12; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.04, 0.1);
			SpriteParticle p2 = p(level, x, y + 0.2, z, "bill", 2, 40 + RANDOM.nextInt(14), WHITE);
			p2.frameOffset = RANDOM.nextInt(2);
			p2.frameTicks = 99;
			p2.setSize(0.1F);
			p2.setVel(Math.cos(d) * d2, rnd(0.15, 0.25), Math.sin(d) * d2);
			p2.drag = 0.93;
			p2.gravityAcc = 0.007;
			p2.sway = 0.03;
			p2.spin = (float)rnd(-0.15, 0.15);
			add(p2);
		}
	}

	private static void spiral(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 28; ++i) {
			double d = (double)i * 0.45;
			double d2 = 0.55;
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + 0.05 + (double)i * 0.07, z + Math.sin(d) * d2, "sparkle", 8, 16 + i / 2, i % 2 == 0 ? a : b);
			p2.frameByLife = true;
			p2.setSize(0.06F);
			p2.setVel(-Math.sin(d) * 0.02, 0.01, Math.cos(d) * 0.02);
			p2.drag = 0.9;
			add(p2);
		}
	}

	private static void fireflies(ClientLevel level, double x, double y, double z, float[] a) {
		for (int i = 0; i < 12; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.2, 0.7);
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + rnd(0.1, 0.8), z + Math.sin(d) * d2, "aura_firefly", 1, 40 + RANDOM.nextInt(30), mixW(a, 0.5F));
			p2.setSize(0.05F + RANDOM.nextFloat() * 0.03F);
			p2.setVel(rnd(-0.01, 0.01), rnd(0.015, 0.035), rnd(-0.01, 0.01));
			p2.drag = 0.97;
			p2.sway = 0.015;
			p2.fade = true;
			add(p2);
		}
	}

	private static void galaxy(ClientLevel level, double x, double y, double z, float[] a) {
		for (int i = 0; i < 8; ++i) {
			double d = (double)i * TAU / 8;
			SpriteParticle p2 = p(level, x + Math.cos(d) * 0.4, y + 0.6, z + Math.sin(d) * 0.4, "nova_argent", 8, 26, a);
			p2.setSize(0.1F);
			p2.setVel(Math.cos(d) * 0.06 - Math.sin(d) * 0.05, 0.02, Math.sin(d) * 0.06 + Math.cos(d) * 0.05);
			p2.drag = 0.9;
			p2.spin = 0.15F;
			add(p2);
		}
	}

	private static void bolt(ClientLevel level, double x, double y, double z, float[] a) {
		double d = 0;
		double d2 = 0;

		for (int i = 0; i < 22; ++i) {
			d += rnd(-0.08, 0.08);
			d2 += rnd(-0.08, 0.08);
			SpriteParticle p2 = p(level, x + d, y + 0.1 + (double)i * 0.16, z + d2, "glow", 1, 10 + RANDOM.nextInt(4), i % 3 == 0 ? WHITE : mixW(a, 0.4F));
			p2.setSize(0.11F);
			p2.baseAlpha = 0.95F;
			p2.grow = -0.006F;
			add(p2);
		}

		for (int i2 = 0; i2 < 10; ++i2) {
			double d3 = rnd(0, TAU);
			double d4 = rnd(0.06, 0.14);
			SpriteParticle p3 = p(level, x, y + 0.1, z, "aura_spark", 4, 10 + RANDOM.nextInt(6), mixW(a, 0.5F));
			p3.frameByLife = true;
			p3.setSize(0.05F);
			p3.setVel(Math.cos(d3) * d4, rnd(0.02, 0.08), Math.sin(d3) * d4);
			p3.drag = 0.85;
			add(p3);
		}
	}

	private static void bubbles(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 14; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0.1, 0.5);
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + 0.1, z + Math.sin(d) * d2, "glow", 1, 30 + RANDOM.nextInt(20), mixW(i % 2 == 0 ? a : b, 0.6F));
			p2.setSize(0.05F + RANDOM.nextFloat() * 0.05F);
			p2.baseAlpha = 0.55F;
			p2.setVel(0, rnd(0.03, 0.06), 0);
			p2.drag = 0.98;
			p2.sway = 0.025;
			add(p2);
		}
	}

	private static void fairy(ClientLevel level, double x, double y, double z, float[] a, float[] b) {
		for (int i = 0; i < 24; ++i) {
			double d = rnd(0, TAU);
			double d2 = rnd(0, 0.6);
			SpriteParticle p2 = p(level, x + Math.cos(d) * d2, y + rnd(1.8, 2.4), z + Math.sin(d) * d2, i % 2 == 0 ? "mote" : "sparkle", i % 2 == 0 ? 1 : 8, 30 + RANDOM.nextInt(20), i % 3 == 0 ? WHITE : (i % 2 == 0 ? a : b));
			p2.frameByLife = true;
			p2.setSize(0.035F + RANDOM.nextFloat() * 0.03F);
			p2.setVel(rnd(-0.01, 0.01), rnd(-0.03, -0.01), rnd(-0.01, 0.01));
			p2.drag = 0.96;
			p2.sway = 0.01;
			add(p2);
		}
	}

	private static void halo(ClientLevel level, double x, double y, double z) {
		byte n = 22;

		for (int i = 0; i < n; ++i) {
			double d = (double)i * TAU / (double)n;
			SpriteParticle p2 = p(level, x + Math.cos(d) * 0.32, y + 2.15, z + Math.sin(d) * 0.32, "glow", 1, 13, GOLD);
			p2.setSize(0.06F);
			p2.baseAlpha = 0.9F;
			p2.setVel(mx, 0.42, mz);
			p2.gravityAcc = 0.08;
			p2.drag = 0.98;
			add(p2);
		}

		for (int i2 = 0; i2 < 8; ++i2) {
			double d2 = rnd(0, TAU);
			SpriteParticle p3 = p(level, x + Math.cos(d2) * 0.32, y + 2.15, z + Math.sin(d2) * 0.32, "sparkle", 8, 18, GOLD);
			p3.frameByLife = true;
			p3.setSize(0.05F);
			p3.setVel(mx + Math.cos(d2) * 0.03, 0.44, mz + Math.sin(d2) * 0.03);
			p3.gravityAcc = 0.08;
			p3.drag = 0.98;
			add(p3);
		}
	}
}
