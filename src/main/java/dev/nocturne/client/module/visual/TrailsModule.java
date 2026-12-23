package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.module.visual.JumpCirclesModule.ColorSource;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.Iterator;

/** Trails: a ribbon of light follows you as you move, fading behind you. Only you see it. */
public final class TrailsModule extends Module {
	private record Point(double x, double y, double z, long time) {
	}

	private final EnumSetting<ColorSource> source = settings.choice("color_source", ColorSource.THEME);
	private final ColorSetting color = settings.color("color", 0xFF8587FF, false);
	private final NumberSetting length = settings.number("length", 1.2, 0.3, 3.0, 0.1);
	private final NumberSetting height = settings.number("height", 0.6, 0.1, 1.8, 0.05);

	private final ArrayDeque<Point> points = new ArrayDeque<>();

	public TrailsModule() {
		super("trails", ModuleCategory.VISUAL, Icons.SPARKLES, false);
		color.visibleWhen(() -> source.value() == ColorSource.CUSTOM);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	@Override
	protected void onDisable() {
		points.clear();
	}

	private void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null || !p.isAlive()) {
			points.clear();
			return;
		}
		Point last = points.peekLast();
		// A teleport or respawn would draw a ribbon across the world.
		if (last != null && p.position().distanceToSqr(last.x, last.y, last.z) > 64) points.clear();
		points.add(new Point(p.getX(), p.getY(), p.getZ(), System.nanoTime()));
		if (points.size() > 80) points.pollFirst();
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled() || PerformanceMode.active() || points.isEmpty() || context.consumers() == null) return;
		try {
			draw(context);
		} catch (RuntimeException e) {
			points.clear();
			dev.nocturne.client.core.Nocturne.LOG.error("Trails could not render", e);
		}
	}

	private void draw(WorldRenderContext context) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || player.isInvisible()) return;
		long now = System.nanoTime();
		long life = (long) (length.floatValue() * 1e9);
		points.removeIf(p -> now - p.time > life);

		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 head = player.getPosition(partial);
		Vec3 cam = context.worldState().cameraRenderState.pos;
		Matrix4f m = context.matrices().last().pose();
		int a = source.value() == ColorSource.THEME ? Theme.accent() : color.argb();
		int b = source.value() == ColorSource.THEME ? Theme.accent2() : Colors.mix(color.argb(), 0xFFFFFFFF, 0.35f);
		float h = height.floatValue();
		VertexConsumer c = context.consumers().getBuffer(WorldFx.LIGHT);

		// From the oldest point to the player's current, interpolated position.
		double px = Double.NaN, py = 0, pz = 0;
		float pf = 0;
		Iterator<Point> it = points.iterator();
		boolean done = false;
		while (!done) {
			double x, y, z;
			float f;
			if (it.hasNext()) {
				Point p = it.next();
				x = p.x;
				y = p.y;
				z = p.z;
				f = 1 - (now - p.time) / (float) life;
			} else {
				x = head.x;
				y = head.y;
				z = head.z;
				f = 1;
				done = true;
			}
			if (!Double.isNaN(px) && (x - px) * (x - px) + (z - pz) * (z - pz) + (y - py) * (y - py) > 1e-5) {
				segment(c, m, cam, px, py, pz, pf, x, y, z, f, h, a, b);
			}
			px = x;
			py = y;
			pz = z;
			pf = f;
		}
	}

	/** One piece of ribbon: bright along its middle height, clear at the top and bottom, fading with age. */
	private static void segment(VertexConsumer c, Matrix4f m, Vec3 cam, double x0, double y0, double z0, float f0,
			double x1, double y1, double z1, float f1, float h, int a, int b) {
		float ax = (float) (x0 - cam.x), ay = (float) (y0 - cam.y), az = (float) (z0 - cam.z);
		float bx = (float) (x1 - cam.x), by = (float) (y1 - cam.y), bz = (float) (z1 - cam.z);
		int c0 = Colors.fade(Colors.mix(b, a, f0), f0 * f0 * 0.85f), c1 = Colors.fade(Colors.mix(b, a, f1), f1 * f1 * 0.85f);
		int clear0 = c0 & 0x00FFFFFF, clear1 = c1 & 0x00FFFFFF;
		float mid = h * 0.35f;
		c.addVertex(m, ax, ay, az).setColor(clear0);
		c.addVertex(m, bx, by, bz).setColor(clear1);
		c.addVertex(m, bx, by + mid, bz).setColor(c1);
		c.addVertex(m, ax, ay + mid, az).setColor(c0);
		c.addVertex(m, ax, ay + mid, az).setColor(c0);
		c.addVertex(m, bx, by + mid, bz).setColor(c1);
		c.addVertex(m, bx, by + h, bz).setColor(clear1);
		c.addVertex(m, ax, ay + h, az).setColor(clear0);
	}
}
