package dev.nocturne.client.module.utility;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

/**
 * Named points per server or world and dimension, shown in the world with their distance. A "Death" point follows your
 * last death. Add with the key (named after your position) or /waypoint add &lt;name&gt;; stored in
 * config/nocturne/waypoints.json.
 */
public final class WaypointsModule extends Module {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Type STORE_TYPE = new TypeToken<Map<String, List<Waypoint>>>() {}.getType();
	private static final String DEATH = "Death";
	/** Labels further than this are drawn at this distance, so they keep the same size on screen. */
	private static final double LABEL_DISTANCE = 12.0;

	private final KeySetting addKey = settings.key("add_key", Bind.key(GLFW.GLFW_KEY_N), KeySetting.Mode.TOGGLE);
	private final BoolSetting deathPoint = settings.bool("death_point", true);
	private final BoolSetting showDistance = settings.bool("show_distance", true);
	private final NumberSetting maxDistance = settings.number("max_distance", 5000, 100, 30000, 100).unit(" m");
	private final NumberSetting labelScale = settings.number("label_scale", 1, 0.5, 2, 0.1).unit("x");

	private Map<String, List<Waypoint>> store;
	private boolean wasDown = true;
	private boolean wasDead;

	public record Waypoint(String name, int x, int y, int z, String dimension) {
	}

	public WaypointsModule() {
		super("waypoints", ModuleCategory.UTILITY, Icons.TARGET, false);
		WorldRenderEvents.END_MAIN.register(context -> {
			if (!isEnabled() || context.matrices() == null || !(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
			try {
				render(buffers, context.matrices());
			} catch (RuntimeException e) {
				Nocturne.LOG.error("Waypoints could not render", e);
			}
		});
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) -> dispatcher.register(
				ClientCommandManager.literal("waypoint")
						.then(ClientCommandManager.literal("add")
								.then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
										.executes(c -> reply(add(StringArgumentType.getString(c, "name"))))))
						.then(ClientCommandManager.literal("remove")
								.then(ClientCommandManager.argument("name", StringArgumentType.greedyString())
										.executes(c -> reply(remove(StringArgumentType.getString(c, "name"))))))
						.then(ClientCommandManager.literal("list").executes(c -> reply(list())))
						.then(ClientCommandManager.literal("clear").executes(c -> reply(clear())))));
	}

	@Override
	protected void onEnable() {
		wasDown = true; // a key already held when the module turns on does nothing
		on(TickEvent.class, e -> tick(e.client));
	}

	private void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		boolean down = isDown(mc, addKey.bind());
		if (down && !wasDown && mc.screen == null && player != null) {
			reply(add("Waypoint " + (points().size() + 1)));
		}
		wasDown = down;
		boolean dead = player != null && player.isDeadOrDying();
		if (dead && !wasDead && deathPoint.value()) {
			List<Waypoint> points = points();
			points.removeIf(w -> w.name().equals(DEATH) && w.dimension().equals(dimension(mc)));
			points.add(new Waypoint(DEATH, player.getBlockX(), player.getBlockY(), player.getBlockZ(), dimension(mc)));
			save();
		}
		wasDead = dead;
	}

	private Component add(String name) {
		Minecraft mc = Minecraft.getInstance();
		if (!isEnabled() || mc.player == null) return Component.translatable("nocturne.waypoints.disabled");
		List<Waypoint> points = points();
		points.removeIf(w -> w.name().equalsIgnoreCase(name) && w.dimension().equals(dimension(mc)));
		points.add(new Waypoint(name, mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ(), dimension(mc)));
		save();
		return Component.translatable("nocturne.waypoints.added", name, mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
	}

	private Component remove(String name) {
		boolean removed = points().removeIf(w -> w.name().equalsIgnoreCase(name));
		if (removed) save();
		return Component.translatable(removed ? "nocturne.waypoints.removed" : "nocturne.waypoints.unknown", name);
	}

	private Component list() {
		List<Waypoint> points = points();
		if (points.isEmpty()) return Component.translatable("nocturne.waypoints.none");
		StringBuilder text = new StringBuilder();
		for (Waypoint w : points) {
			text.append("\n").append(w.name()).append(": ").append(w.x()).append(' ').append(w.y()).append(' ').append(w.z())
					.append(" (").append(w.dimension()).append(')');
		}
		return Component.translatable("nocturne.waypoints.list", points.size()).append(text.toString());
	}

	private Component clear() {
		points().clear();
		save();
		return Component.translatable("nocturne.waypoints.cleared");
	}

	private static int reply(Component message) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) mc.player.displayClientMessage(message.copy().withStyle(ChatFormatting.GRAY), false);
		return 1;
	}

	private void render(MultiBufferSource.BufferSource buffers, PoseStack pose) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || mc.options.hideGui) return;
		Camera camera = mc.gameRenderer.getMainCamera();
		Vec3 eye = camera.position();
		String dimension = dimension(mc);
		Font font = mc.font;
		double max = maxDistance.value();
		boolean drawn = false;
		for (Waypoint w : points()) {
			if (!w.dimension().equals(dimension)) continue;
			Vec3 target = new Vec3(w.x() + 0.5, w.y() + 1.5, w.z() + 0.5);
			Vec3 offset = target.subtract(eye);
			double distance = offset.length();
			if (distance > max || distance < 0.5) continue;
			Vec3 at = distance > LABEL_DISTANCE ? offset.scale(LABEL_DISTANCE / distance) : offset;
			float scale = 0.025F * labelScale.floatValue() * (float) (Math.min(distance, LABEL_DISTANCE) / 6.0 + 0.5);
			String label = showDistance.value() ? w.name() + " (" + Math.round(distance) + " m)" : w.name();
			int color = w.name().equals(DEATH) ? 0xFFFF5555 : 0xFFFFFFFF;
			pose.pushPose();
			pose.translate(at.x, at.y, at.z);
			pose.mulPose(camera.rotation());
			pose.scale(scale, -scale, scale);
			font.drawInBatch(label, -font.width(label) / 2.0F, 0, color, false, pose.last().pose(), buffers,
					Font.DisplayMode.SEE_THROUGH, 0x80000000, 0xF000F0);
			pose.popPose();
			drawn = true;
		}
		if (drawn) buffers.endBatch();
	}

	private List<Waypoint> points() {
		return store().computeIfAbsent(worldKey(Minecraft.getInstance()), k -> new ArrayList<>());
	}

	private static String dimension(Minecraft mc) {
		return mc.level == null ? "" : mc.level.dimension().identifier().toString();
	}

	private static String worldKey(Minecraft mc) {
		ServerData server = mc.getCurrentServer();
		if (server != null) return "server:" + server.ip;
		if (mc.getSingleplayerServer() != null) return "world:" + mc.getSingleplayerServer().getWorldData().getLevelName();
		return "unknown";
	}

	private static Path file() {
		return Nocturne.get().root().resolve("waypoints.json");
	}

	private Map<String, List<Waypoint>> store() {
		if (store != null) return store;
		store = new LinkedHashMap<>();
		try {
			Path file = file();
			if (Files.exists(file)) {
				Map<String, List<Waypoint>> read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), STORE_TYPE);
				if (read != null) read.forEach((k, v) -> store.put(k, v == null ? new ArrayList<>() : new ArrayList<>(v)));
			}
		} catch (IOException | RuntimeException e) {
			Nocturne.LOG.warn("Could not read waypoints: {}", e.toString());
		}
		return store;
	}

	private void save() {
		try {
			Path file = file();
			Files.createDirectories(file.getParent());
			Files.writeString(file, GSON.toJson(store(), STORE_TYPE), StandardCharsets.UTF_8);
		} catch (IOException e) {
			Nocturne.LOG.warn("Could not save waypoints: {}", e.toString());
		}
	}

	private static boolean isDown(Minecraft mc, Bind bind) {
		if (!bind.isBound()) return false;
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.isKeyDown(mc.getWindow(), bind.code());
			case MOUSE -> GLFW.glfwGetMouseButton(mc.getWindow().handle(), bind.code()) == GLFW.GLFW_PRESS;
			case NONE -> false;
		};
	}
}
