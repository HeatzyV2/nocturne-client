package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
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

/** Jump Circles: a ring of light spreads on the ground when you jump and when you land. Only you see it. */
public final class JumpCirclesModule extends Module {
	public enum ColorSource { THEME, CUSTOM }

	private record Circle(double x, double y, double z, long start, float scale) {
	}

	private final EnumSetting<ColorSource> source = settings.choice("color_source", ColorSource.THEME);
	private final ColorSetting color = settings.color("color", 0xFF8587FF, false);
	private final NumberSetting size = settings.number("size", 1.0, 0.5, 2.0, 0.1);
	private final NumberSetting duration = settings.number("duration", 0.9, 0.4, 2.0, 0.1);
	private final BoolSetting onLanding = settings.bool("on_landing", true);

	private final ArrayDeque<Circle> circles = new ArrayDeque<>();
	private boolean wasOnGround = true;
	private double airborneFrom;

	public JumpCirclesModule() {
		super("jump_circles", ModuleCategory.VISUAL, Icons.TARGET, false);
		color.visibleWhen(() -> source.value() == ColorSource.CUSTOM);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	@Override
	protected void onDisable() {
		circles.clear();
	}

	private void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			circles.clear();
			return;
		}
		boolean ground = p.onGround();
		if (wasOnGround && !ground && p.getDeltaMovement().y > 0.2) {
			add(p.position(), 1f);
			airborneFrom = p.getY();
		} else if (!wasOnGround && ground) {
			double fall = airborneFrom - p.getY();
			if (onLanding.value() && fall > -1.5) add(p.position(), (float) Math.clamp(0.7 + fall * 0.08, 0.7, 1.4));
		} else if (ground) {
			airborneFrom = p.getY();
		}
		wasOnGround = ground;
	}

	/** Starts a circle at a position; also used by the self-test. */
	public void add(Vec3 pos, float scale) {
		if (circles.size() > 16) circles.pollFirst();
		circles.add(new Circle(pos.x, pos.y + 0.02, pos.z, System.nanoTime(), scale));
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled() || PerformanceMode.active() || circles.isEmpty()) return;
		try {
			draw(context);
		} catch (RuntimeException e) {
			circles.clear();
			dev.nocturne.client.core.Nocturne.LOG.error("Jump Circles could not render", e);
		}
	}

	private void draw(WorldRenderContext context) {
		Vec3 cam = context.worldState().cameraRenderState.pos;
		Matrix4f m = context.matrices().last().pose();
		long now = System.nanoTime();
		float life = duration.floatValue();
		circles.removeIf(c -> (now - c.start) / 1e9f >= life);
		if (circles.isEmpty()) return;
		int a = source.value() == ColorSource.THEME ? Theme.accent() : color.argb();
		int b = source.value() == ColorSource.THEME ? Theme.accent2() : Colors.mix(color.argb(), 0xFFFFFFFF, 0.35f);
		// one buffer at a time: asking the buffer source for another render type finishes the previous one
		for (int pass = 0; pass < 2; pass++) {
			VertexConsumer consumer = context.consumers().getBuffer(pass == 0 ? WorldFx.LIGHT : WorldFx.GLOW);
			for (Circle c : circles) {
				float t = (now - c.start) / 1e9f / life;
				float ease = 1 - (1 - t) * (1 - t) * (1 - t);
				float fade = (1 - t) * (1 - t);
				float radius = (0.25f + 1.35f * ease) * size.floatValue() * c.scale;
				float x = (float) (c.x - cam.x), y = (float) (c.y - cam.y), z = (float) (c.z - cam.z);
				if (pass == 0) WorldFx.ring(consumer, m, x, y, z, radius, 0.10f + 0.22f * (1 - t), 48, Colors.fade(a, fade), Colors.fade(b, fade));
				else WorldFx.flat(consumer, m, x, y - 0.005f, z, radius * 1.15f, Colors.fade(a, fade * 0.22f));
			}
		}
	}
}
