package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Jump effects: a ring of light spreads on the ground when you jump and when you land, or one of the particle effects
 * ({@link JumpEffects}). The jumps of other Nocturne players show the effect they chose.
 */
public final class JumpCirclesModule extends Module {
	public enum ColorSource { THEME, CUSTOM }

	private record Circle(double x, double y, double z, long start, float scale, int a, int b) {
	}

	private final EnumSetting<JumpEffects.JumpEffect> effect = settings.choice("effect", JumpEffects.JumpEffect.CIRCLE);
	private final EnumSetting<ColorSource> source = settings.choice("color_source", ColorSource.THEME);
	private final ColorSetting color = settings.color("color", 0xFF8587FF, false);
	private final NumberSetting size = settings.number("size", 1.0, 0.5, 2.0, 0.1);
	private final NumberSetting duration = settings.number("duration", 0.9, 0.4, 2.0, 0.1);
	private final BoolSetting onLanding = settings.bool("on_landing", true);

	private final ArrayDeque<Circle> circles = new ArrayDeque<>();
	private boolean wasOnGround = true;
	private double airborneFrom;
	/** Whether each nearby player was on the ground last tick. */
	private final Map<Integer, Boolean> others = new HashMap<>();

	public JumpCirclesModule() {
		super("jump_circles", ModuleCategory.VISUAL, Icons.TARGET, false);
		color.visibleWhen(() -> source.value() == ColorSource.CUSTOM);
		size.visibleWhen(this::circle);
		duration.visibleWhen(this::circle);
		onLanding.visibleWhen(this::circle);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
		WorldRenderEvents.BEFORE_ENTITIES.register(JumpEffects::renderBlocks);
		// Always on: other players' jumps show even when you have no jump effect yourself.
		ClientTickEvents.END_CLIENT_TICK.register(this::tickOthers);
	}

	private boolean circle() {
		return effect.value() == JumpEffects.JumpEffect.CIRCLE;
	}

	/** The effect shared with other players. */
	public String effectId() {
		return effect.value().name().toLowerCase(Locale.ROOT);
	}

	public int effectColor() {
		return source.value() == ColorSource.THEME ? Theme.accent() : color.argb();
	}

	private int secondColor() {
		return source.value() == ColorSource.THEME ? Theme.accent2() : Colors.mix(color.argb(), 0xFFFFFFFF, 0.35f);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	@Override
	protected void onDisable() {
		circles.clear();
	}

	private void tickOthers(Minecraft mc) {
		if (mc.level == null || mc.player == null || PerformanceMode.active()) {
			others.clear();
			return;
		}
		others.keySet().removeIf(id -> mc.level.getEntity(id) == null);
		for (AbstractClientPlayer p : mc.level.players()) {
			if (p == mc.player || p.isInvisible() || p.isSpectator() || p.distanceToSqr(mc.player) > 48 * 48) continue;
			Boolean before = others.put(p.getId(), p.onGround());
			if (!Boolean.TRUE.equals(before) || p.onGround() || p.getY() - p.yo < 0.05) continue;
			Look look = Looks.of(p);
			JumpEffects.JumpEffect remote = look == null ? null : JumpEffects.byId(look.jump());
			if (remote == null) continue;
			int a = look.jumpColor(), b = Colors.mix(a, 0xFFFFFFFF, 0.35f);
			if (remote == JumpEffects.JumpEffect.CIRCLE) add(p.position(), 1, a, b);
			else JumpEffects.play(mc, remote, p, a, b);
		}
	}

	private void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null || mc.level == null) {
			circles.clear();
			return;
		}
		boolean ground = p.onGround();
		if (wasOnGround && !ground && p.getDeltaMovement().y > 0.2) {
			if (circle()) add(p.position(), 1f);
			else if (!PerformanceMode.active()) JumpEffects.play(mc, effect.value(), p, effectColor(), secondColor());
			airborneFrom = p.getY();
		} else if (!wasOnGround && ground) {
			double fall = airborneFrom - p.getY();
			if (circle() && onLanding.value() && fall > -1.5) add(p.position(), (float) Math.clamp(0.7 + fall * 0.08, 0.7, 1.4));
		} else if (ground) {
			airborneFrom = p.getY();
		}
		wasOnGround = ground;
	}

	/** Starts a circle at a position; also used by the self-test. */
	public void add(Vec3 pos, float scale) {
		add(pos, scale, effectColor(), secondColor());
	}

	private void add(Vec3 pos, float scale, int a, int b) {
		if (circles.size() > 16) circles.pollFirst();
		circles.add(new Circle(pos.x, pos.y + 0.02, pos.z, System.nanoTime(), scale, a, b));
	}

	private void render(WorldRenderContext context) {
		if (PerformanceMode.active() || circles.isEmpty()) return;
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
		// one buffer at a time: asking the buffer source for another render type finishes the previous one
		for (int pass = 0; pass < 2; pass++) {
			VertexConsumer consumer = context.consumers().getBuffer(pass == 0 ? WorldFx.LIGHT : WorldFx.GLOW);
			for (Circle c : circles) {
				float t = (now - c.start) / 1e9f / life;
				float ease = 1 - (1 - t) * (1 - t) * (1 - t);
				float fade = (1 - t) * (1 - t);
				float radius = (0.25f + 1.35f * ease) * size.floatValue() * c.scale;
				float x = (float) (c.x - cam.x), y = (float) (c.y - cam.y), z = (float) (c.z - cam.z);
				if (pass == 0) WorldFx.ring(consumer, m, x, y, z, radius, 0.10f + 0.22f * (1 - t), 48, Colors.fade(c.a, fade), Colors.fade(c.b, fade));
				else WorldFx.flat(consumer, m, x, y - 0.005f, z, radius * 1.15f, Colors.fade(c.a, fade * 0.22f));
			}
		}
	}
}
