package dev.nocturne.client.module.visual;

import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.fx.HitParticleRenderer;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import java.util.ArrayDeque;
import java.util.Deque;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

/** Themed particle bursts and a shockwave when you hit an entity (ported from 67Client). */
public final class HitParticlesModule extends Module {
	public enum HitStyle { SPARKS, HEARTS, LIGHTNING, SIXTY_SEVEN }

	public static final int STYLE_SPARKS = 0;
	public static final int STYLE_HEARTS = 1;
	public static final int STYLE_LIGHTNING = 2;
	public static final int STYLE_67 = 3;
	private static final int MAX_PARTICLES = 600;
	private static final int MAX_SHOCKS = 24;

	private final EnumSetting<HitStyle> style = settings.choice("style", HitStyle.SPARKS);
	private final NumberSetting amount = settings.number("amount", 14, 4, 40, 1);
	private final NumberSetting size = settings.number("size", 1, 0.3, 3, 0.1).unit("x");
	private final NumberSetting lifetime = settings.number("lifetime", 0.7, 0.3, 2, 0.1).unit("s");
	private final NumberSetting spread = settings.number("spread", 1, 0.3, 2.5, 0.1).unit("x");
	private final BoolSetting rainbow = settings.bool("rainbow", false);
	private final ColorSetting color = settings.color("color", 0xFFFF3E9C, false);
	private final NumberSetting glow = settings.number("glow", 65, 0, 100, 5).unit("%");
	private final BoolSetting shockwave = settings.bool("shockwave", true);
	private final Deque<HitParticle> particles = new ArrayDeque<>();
	private final Deque<Shock> shocks = new ArrayDeque<>();

	public HitParticlesModule() {
		super("hit_particles", ModuleCategory.VISUAL, Icons.ZAP, false);
		color.visibleWhen(() -> !rainbow.value());
		WorldRenderEvents.END_MAIN.register(context -> {
			if (!isEnabled() || PerformanceMode.active() || context.matrices() == null || !(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
			try {
				HitParticleRenderer.render(buffers, context.matrices(), context.worldState().cameraRenderState.pos, this);
			} catch (RuntimeException e) {
				clear();
				dev.nocturne.client.core.Nocturne.LOG.error("Hit particles could not render", e);
			}
		});
	}

	@Override
	protected void onEnable() {
		on(AttackEvent.class, e -> onHit(e.target()));
	}

	@Override
	protected void onDisable() {
		clear();
	}

	public Deque<HitParticle> particles() {
		return particles;
	}

	public Deque<Shock> shocks() {
		return shocks;
	}

	public void clear() {
		particles.clear();
		shocks.clear();
	}

	public float glowStrength() {
		return glow.floatValue() / 100.0F;
	}

	private int currentRgb() {
		if (rainbow.value()) {
			float hue = (System.currentTimeMillis() % 3500L) / 3500.0F;
			return Colors.fromHsv(hue, 0.85F, 1.0F, 0) & 0xFFFFFF;
		}
		return color.argb() & 0xFFFFFF;
	}

	private void onHit(Entity target) {
		if (target == null || target == Minecraft.getInstance().player) return;
		spawnAt(target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ());
	}

	private void spawnAt(double cx, double cy, double cz) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) return;
		RandomSource random = mc.level.random;
		int styleId = style.value().ordinal();
		int rgb = currentRgb();
		long now = System.nanoTime();
		for (int i = 0; i < amount.intValue(); i++) {
			spawnOne(random, styleId, rgb, cx, cy, cz, lifetime.floatValue(), spread.floatValue(), size.floatValue(), now);
		}
		if (shockwave.value()) {
			shocks.addLast(new Shock(cx, cy, cz, rgb, styleId, now));
			while (shocks.size() > MAX_SHOCKS) shocks.removeFirst();
		}
		while (particles.size() > MAX_PARTICLES) particles.removeFirst();
	}

	private void spawnOne(RandomSource random, int styleId, int rgb, double cx, double cy, double cz, float life, float spreadScale, float sizeScale, long now) {
		double theta = random.nextDouble() * Math.PI * 2.0;
		double cosPhi = 2.0 * random.nextDouble() - 1.0;
		double sinPhi = Math.sqrt(Math.max(0.0, 1.0 - cosPhi * cosPhi));
		float dx = (float) (sinPhi * Math.cos(theta));
		float dy = (float) cosPhi;
		float dz = (float) (sinPhi * Math.sin(theta));
		float particleLife = life * (0.75F + random.nextFloat() * 0.25F);
		float pSize = sizeScale * (0.7F + random.nextFloat() * 0.6F);
		float speed;
		float gravity;
		switch (styleId) {
			case STYLE_HEARTS -> {
				dx *= 0.5F;
				dz *= 0.5F;
				dy = 0.4F + Math.abs(dy) * 0.5F;
				speed = (1.6F + random.nextFloat()) * spreadScale;
				gravity = 1.2F;
				particleLife = life * (1.0F + random.nextFloat() * 0.3F);
			}
			case STYLE_LIGHTNING -> {
				dy *= 0.25F;
				float horiz = Mth.sqrt(Math.max(1.0E-4F, dx * dx + dz * dz));
				dx /= horiz;
				dz /= horiz;
				speed = (5.0F + random.nextFloat() * 3.0F) * spreadScale;
				gravity = 0.6F;
				particleLife = life * (0.45F + random.nextFloat() * 0.25F);
			}
			case STYLE_67 -> {
				dy = 0.12F + dy * 0.35F;
				speed = (1.9F + random.nextFloat() * 1.4F) * spreadScale;
				gravity = 1.3F;
				particleLife = life * (1.0F + random.nextFloat() * 0.25F);
			}
			default -> {
				dy = dy * 0.7F + 0.3F;
				speed = (4.0F + random.nextFloat() * 3.5F) * spreadScale;
				gravity = 6.5F;
			}
		}
		float rot = random.nextFloat() * Mth.TWO_PI;
		float rotSpeed = (random.nextFloat() - 0.5F) * 8.0F;
		particles.addLast(new HitParticle(cx, cy, cz, dx * speed, dy * speed, dz * speed, rgb, styleId, pSize, rot, rotSpeed, gravity, particleLife, now));
	}

	public record HitParticle(double ox, double oy, double oz, float vx, float vy, float vz, int rgb, int styleId, float size,
			float rot, float rotSpeed, float gravity, float lifetime, long spawnNanos) {
		public float ageSeconds(long nowNanos) {
			return (nowNanos - spawnNanos) / 1.0E9F;
		}

		public double x(float age) {
			return ox + vx * age;
		}

		public double y(float age) {
			return oy + vy * age - 0.5 * gravity * age * age;
		}

		public double z(float age) {
			return oz + vz * age;
		}
	}

	public record Shock(double x, double y, double z, int rgb, int styleId, long spawnNanos) {
		public float ageSeconds(long nowNanos) {
			return (nowNanos - spawnNanos) / 1.0E9F;
		}
	}
}
