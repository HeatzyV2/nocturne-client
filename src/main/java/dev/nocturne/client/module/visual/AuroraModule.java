package dev.nocturne.client.module.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class AuroraModule extends Module {
	private static final int SEGMENTS = 48;
	private static final double TURN = Math.PI * 2;

	private final ColorSetting color = settings.color("color", 0xFF53F5CF, false);
	private final ColorSetting accent = settings.color("accent", 0xFF9867FF, false);
	private final NumberSetting radius = settings.number("radius", 1.45, 0.8, 2.5, 0.05);
	private final NumberSetting intensity = settings.number("intensity", 0.8, 0.15, 1, 0.05);
	private final BoolSetting stardust = settings.bool("stardust", true);
	private final BoolSetting jumpBloom = settings.bool("jump_bloom", true);
	private final BoolSetting firstPerson = settings.bool("first_person", true);

	private LocalPlayer owner;
	private Vec3 bloom;
	private Vec3 trailCenter;
	private float age;
	private float bloomAge;
	private boolean grounded;

	public AuroraModule() {
		super("aurora", ModuleCategory.VISUAL, Icons.SPARKLES, false);
		WorldRenderEvents.AFTER_ENTITIES.register(this::render);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, event -> tick(event.client.player));
	}

	@Override
	protected void onDisable() {
		tick(null);
	}

	private void tick(LocalPlayer player) {
		if (player != owner) {
			owner = player;
			bloom = null;
			age = 0;
			trailCenter = player == null ? null : player.position();
			grounded = player != null && player.onGround();
		}
		if (player == null) return;
		age++;
		trailCenter = trailCenter.distanceToSqr(player.position()) > 16
				? player.position() : trailCenter.lerp(player.position(), 0.28);
		if (grounded && !player.onGround() && player.getDeltaMovement().y > 0.2 && jumpBloom.value()) {
			bloom = player.position();
			bloomAge = age;
		}
		if (bloom != null && age - bloomAge >= 16) bloom = null;
		grounded = player.onGround();
	}

	private void render(WorldRenderContext context) {
		if (!isEnabled() || PerformanceMode.active() || owner == null || context.consumers() == null) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != owner || owner.isInvisible()) return;
		boolean first = mc.options.getCameraType().isFirstPerson();
		if (first && !firstPerson.value()) return;

		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float time = (age + partial) / 20;
		Vec3 camera = context.worldState().cameraRenderState.pos;
		Vec3 position = owner.getPosition(partial);
		Vec3 center = position.subtract(camera);
		Vec3 trail = trailCenter.subtract(position);
		Matrix4f matrix = context.matrices().last().pose();
		float alpha = intensity.floatValue() * (first ? 0.40f : 0.78f);
		float orbit = radius.floatValue() + (float) Math.min(0.35, owner.getDeltaMovement().horizontalDistance());
		VertexConsumer light = context.consumers().getBuffer(WorldFx.LIGHT);
		for (int ribbon = 0; ribbon < 3; ribbon++) {
			double phase = time * 1.35 + ribbon * TURN / 3;
			Vec3 last = ribbonPoint(center, trail, orbit, phase, 0);
			int lastColor = 0;
			for (int i = 1; i <= SEGMENTS; i++) {
				float progress = i / (float) SEGMENTS;
				Vec3 next = ribbonPoint(center, trail, orbit, phase, progress);
				int tint = Colors.mix(color.argb(), accent.argb(), 0.5f + 0.5f * (float) Math.sin(progress * TURN + phase));
				int nextColor = Colors.fade(tint, alpha * (float) Math.sin(progress * Math.PI));
				strip(light, matrix, last, next, 0.12f, lastColor, nextColor);
				last = next;
				lastColor = nextColor;
			}
		}

		if (!stardust.value() && (bloom == null || !jumpBloom.value())) return;
		VertexConsumer glow = context.consumers().getBuffer(WorldFx.GLOW);
		var orientation = context.worldState().cameraRenderState.orientation;
		Vector3f right = orientation.transform(new Vector3f(1, 0, 0));
		Vector3f up = orientation.transform(new Vector3f(0, 1, 0));
		if (stardust.value()) {
			for (int i = 0; i < 16; i++) {
				double angle = i * 2.4 + time * (0.45 + i * 0.015);
				float pulse = 0.35f + 0.65f * (float) Math.pow(Math.sin(time * 2 + i), 2);
				Vec3 point = center.add(Math.cos(angle) * orbit, 1.05 + Math.sin(angle * 2) * 0.65, Math.sin(angle) * orbit);
				spark(glow, matrix, point, right, up, 0.07f + pulse * 0.07f, Colors.fade(accent.argb(), alpha * pulse));
			}
		}
		if (bloom != null && jumpBloom.value()) {
			float progress = Math.clamp((age + partial - bloomAge) / 16, 0, 1);
			Vec3 origin = bloom.subtract(camera);
			for (int i = 0; i < 8; i++) {
				double angle = i * TURN / 8;
				double distance = 0.18 + progress * orbit;
				Vec3 point = origin.add(Math.cos(angle) * distance, 0.07 + Math.sin(progress * Math.PI) * 0.34,
						Math.sin(angle) * distance);
				spark(glow, matrix, point, right, up, 0.17f + progress * 0.13f, Colors.fade(color.argb(), alpha * (1 - progress)));
			}
		}
	}

	private static Vec3 ribbonPoint(Vec3 center, Vec3 trail, float radius, double phase, float progress) {
		double angle = phase + progress * 4.7;
		double height = 0.9 + 0.58 * Math.sin(angle * 1.3 + phase) + progress * 0.4;
		return center.add(trail.scale(progress)).add(Math.cos(angle) * radius, height, Math.sin(angle) * radius);
	}

	private static void strip(VertexConsumer c, Matrix4f m, Vec3 a, Vec3 b, float width, int aColor, int bColor) {
		vertex(c, m, a, -width, aColor & 0xFFFFFF);
		vertex(c, m, b, -width, bColor & 0xFFFFFF);
		vertex(c, m, b, 0, bColor);
		vertex(c, m, a, 0, aColor);
		vertex(c, m, a, 0, aColor);
		vertex(c, m, b, 0, bColor);
		vertex(c, m, b, width, bColor & 0xFFFFFF);
		vertex(c, m, a, width, aColor & 0xFFFFFF);
	}

	private static void vertex(VertexConsumer c, Matrix4f m, Vec3 p, float y, int color) {
		c.addVertex(m, (float) p.x, (float) p.y + y, (float) p.z).setColor(color);
	}

	private static void spark(VertexConsumer c, Matrix4f m, Vec3 p, Vector3f right, Vector3f up, float size, int color) {
		WorldFx.sprite(c, m, (float) p.x, (float) p.y, (float) p.z, size, right, up, color);
	}
}
