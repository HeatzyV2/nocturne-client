package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Fireflies: small lights drift around you, at night or always. Client-side decoration only: they are not
 * particles of the world, nobody else sees them and they never collide with anything.
 */
public final class FirefliesModule extends Module {
	public enum When { NIGHT, ALWAYS }

	public enum Palette { FIREFLY, THEME, CUSTOM }

	private static final int MAX = 120;

	private final EnumSetting<When> when = settings.choice("when", When.NIGHT);
	private final EnumSetting<Palette> palette = settings.choice("palette", Palette.FIREFLY);
	private final ColorSetting color = settings.color("color", 0xFFD9FF7A, false);
	private final NumberSetting count = settings.number("count", 40, 10, MAX, 5);
	private final NumberSetting radius = settings.number("radius", 10, 4, 24, 1);

	private final float[] px = new float[MAX], py = new float[MAX], pz = new float[MAX];
	private final float[] vx = new float[MAX], vy = new float[MAX], vz = new float[MAX], phase = new float[MAX];
	private final boolean[] alive = new boolean[MAX];
	private final Random random = new Random();
	private long last;
	private float visibility;

	public FirefliesModule() {
		super("fireflies", ModuleCategory.VISUAL, Icons.SPARKLES, false);
		color.visibleWhen(() -> palette.value() == Palette.CUSTOM);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	@Override
	protected void onDisable() {
		java.util.Arrays.fill(alive, false);
		visibility = 0;
	}

	private void spawn(int i, Vec3 center, float r, boolean anywhere) {
		double a = random.nextDouble() * Math.PI * 2;
		double d = anywhere ? Math.sqrt(random.nextDouble()) * r : r * (0.75 + random.nextDouble() * 0.25);
		px[i] = (float) (center.x + Math.cos(a) * d);
		pz[i] = (float) (center.z + Math.sin(a) * d);
		py[i] = (float) (center.y - 0.5 + random.nextDouble() * 3.5);
		vx[i] = vy[i] = vz[i] = 0;
		phase[i] = random.nextFloat() * 100;
		alive[i] = true;
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled() || PerformanceMode.active()) return;
		try {
			draw(context);
		} catch (RuntimeException e) {
			java.util.Arrays.fill(alive, false);
			dev.nocturne.client.core.Nocturne.LOG.error("Fireflies could not render", e);
		}
	}

	private void draw(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) return;
		long now = System.nanoTime();
		float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1e9f);
		last = now;
		float target = when.value() == When.ALWAYS ? 1f : Math.clamp((mc.level.getSkyDarken() - 3) / 6f, 0f, 1f);
		visibility += (target - visibility) * Math.min(1, dt * 1.5f);
		if (visibility < 0.01f) return;

		Vec3 center = mc.player.position();
		float r = radius.floatValue();
		int n = count.intValue();
		float time = (now / 1_000_000L) / 1000f;
		for (int i = 0; i < n; i++) {
			if (!alive[i]) {
				spawn(i, center, r, true);
				continue;
			}
			// wandering: a slowly turning wish direction, damped
			float ph = phase[i];
			float wx = (float) Math.sin(time * 0.37 + ph * 1.7) * 0.5f, wz = (float) Math.cos(time * 0.29 + ph * 2.3) * 0.5f;
			float wy = (float) Math.sin(time * 0.53 + ph) * 0.25f;
			vx[i] += (wx - vx[i]) * dt;
			vy[i] += (wy - vy[i]) * dt;
			vz[i] += (wz - vz[i]) * dt;
			px[i] += vx[i] * dt;
			py[i] += vy[i] * dt;
			pz[i] += vz[i] * dt;
			double dx = px[i] - center.x, dz = pz[i] - center.z, dy = py[i] - center.y;
			if (dx * dx + dz * dz > r * r * 1.3 || Math.abs(dy) > 6) spawn(i, center, r, false);
		}
		for (int i = n; i < MAX; i++) alive[i] = false;

		Vec3 cam = context.worldState().cameraRenderState.pos;
		Quaternionf q = context.worldState().cameraRenderState.orientation;
		Vector3f right = q.transform(new Vector3f(1, 0, 0)), up = q.transform(new Vector3f(0, 1, 0));
		Matrix4f m = context.matrices().last().pose();
		VertexConsumer glow = context.consumers().getBuffer(WorldFx.GLOW);
		int base = switch (palette.value()) {
			case FIREFLY -> 0xFFD9FF7A;
			case THEME -> Theme.accent();
			case CUSTOM -> color.argb();
		};
		int core = Colors.mix(base, 0xFFFFFFFF, 0.55f);
		for (int i = 0; i < n; i++) {
			if (!alive[i]) continue;
			float pulse = 0.5f + 0.5f * (float) Math.sin(time * (1.3 + (phase[i] % 1) * 1.4) + phase[i]);
			pulse = pulse * pulse;
			float alpha = visibility * (0.15f + 0.85f * pulse);
			float x = (float) (px[i] - cam.x), y = (float) (py[i] - cam.y), z = (float) (pz[i] - cam.z);
			WorldFx.sprite(glow, m, x, y, z, 0.32f, right, up, Colors.fade(base, alpha * 0.45f));
			WorldFx.sprite(glow, m, x, y, z, 0.07f, right, up, Colors.fade(core, alpha));
		}
	}
}
