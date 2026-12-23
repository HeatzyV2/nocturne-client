package dev.nocturne.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PrioritizeChunkUpdates;
import net.minecraft.client.TextureFilteringMethod;
import net.minecraft.server.level.ParticleStatus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Everything for the frame rate, on weak computers: Minecraft's video settings go down to what costs least, and
 * Nocturne's decorative effects pause ({@link #active()}) without touching the player's modules. The previous video
 * settings are kept on disk, so they come back when the mode is switched off, even after a restart or a crash.
 */
public final class PerformanceMode {
	private static volatile boolean active;

	private final Nocturne nocturne;
	private final Path file;
	private boolean started;

	PerformanceMode(Nocturne nocturne) {
		this.nocturne = nocturne;
		this.file = nocturne.root().resolve("performance_mode.json");
	}

	/** Whether decorative effects must stay off. Cheap: asked by every effect on every frame. */
	public static boolean active() {
		return active;
	}

	/** Follows the preference, whoever changed it: the settings page, a profile or an import. */
	void tick(Minecraft mc) {
		if (!started) {
			// The kept settings say whether the options are lowered right now, whatever the profile says.
			started = true;
			active = Files.isRegularFile(file);
		}
		boolean wanted = nocturne.preferences().performanceMode.value();
		if (wanted == active) return;
		if (wanted ? !lower(mc.options) : !restore(mc.options)) {
			nocturne.preferences().performanceMode.set(active);
			return;
		}
		active = wanted;
		mc.options.save();
		nocturne.notifications().push(Lang.t("nocturne.preferences.performance_mode"),
				Lang.t(wanted ? "nocturne.state.enabled" : "nocturne.state.disabled"), Icons.ZAP, wanted ? Theme.SUCCESS : Theme.TEXT_SECONDARY);
	}

	private record Change<T>(OptionInstance<T> option, UnaryOperator<T> lowered) {
		/** Applies the lower value; returns the value before and after, or null when it is already low enough. */
		JsonObject plan() {
			T before = option.get(), after = lowered.apply(before);
			if (before.equals(after)) return null;
			JsonObject json = new JsonObject();
			json.add("before", encode(before));
			json.add("after", encode(after));
			return json;
		}

		void apply() {
			option.set(lowered.apply(option.get()));
		}

		/** Puts the old value back, unless the player has changed the option since. */
		void restore(JsonObject saved) {
			if (encode(option.get()).equals(saved.get("after"))) {
				option.codec().parse(JsonOps.INSTANCE, saved.get("before")).ifSuccess(option::set);
			}
		}

		private JsonElement encode(T value) {
			return option.codec().encodeStart(JsonOps.INSTANCE, value).getOrThrow();
		}
	}

	private static Change<Integer> atMost(OptionInstance<Integer> option, int max) {
		return new Change<>(option, v -> Math.min(v, max));
	}

	private static Change<Boolean> off(OptionInstance<Boolean> option) {
		return new Change<>(option, v -> false);
	}

	private static Map<String, Change<?>> changes(Options o) {
		Map<String, Change<?>> changes = new LinkedHashMap<>();
		changes.put("render_distance", atMost(o.renderDistance(), 6));
		changes.put("simulation_distance", atMost(o.simulationDistance(), 5));
		changes.put("entity_distance", new Change<>(o.entityDistanceScaling(), v -> Math.min(v, 0.5)));
		changes.put("entity_shadows", off(o.entityShadows()));
		changes.put("ambient_occlusion", off(o.ambientOcclusion()));
		changes.put("cutout_leaves", off(o.cutoutLeaves()));
		changes.put("improved_transparency", off(o.improvedTransparency()));
		changes.put("vignette", off(o.vignette()));
		changes.put("clouds", new Change<>(o.cloudStatus(), v -> CloudStatus.OFF));
		changes.put("particles", new Change<>(o.particles(), v -> ParticleStatus.MINIMAL));
		changes.put("texture_filtering", new Change<>(o.textureFiltering(), v -> TextureFilteringMethod.NONE));
		changes.put("chunk_updates", new Change<>(o.prioritizeChunkUpdates(), v -> PrioritizeChunkUpdates.NONE));
		changes.put("chunk_fade", new Change<>(o.chunkSectionFadeInTime(), v -> 0.0));
		changes.put("biome_blend", atMost(o.biomeBlendRadius(), 0));
		changes.put("weather_radius", atMost(o.weatherRadius(), 3));
		changes.put("menu_blur", atMost(o.menuBackgroundBlurriness(), 0));
		return changes;
	}

	/** Keeps the current settings on disk first: without them nothing is lowered. */
	private boolean lower(Options options) {
		try {
			Map<String, Change<?>> changes = changes(options);
			JsonObject json = new JsonObject();
			changes.forEach((id, change) -> {
				JsonObject plan = change.plan();
				if (plan != null) json.add(id, plan);
			});
			Files.createDirectories(file.getParent());
			Files.writeString(file, json.toString());
			changes.values().forEach(Change::apply);
			return true;
		} catch (IOException | RuntimeException e) {
			Nocturne.LOG.error("Could not start the performance mode", e);
			return false;
		}
	}

	private boolean restore(Options options) {
		try {
			JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
			changes(options).forEach((id, change) -> {
				if (json.has(id)) change.restore(json.getAsJsonObject(id));
			});
		} catch (IOException | RuntimeException e) {
			Nocturne.LOG.error("Could not read the video settings from before the performance mode", e);
		}
		try {
			Files.deleteIfExists(file);
			return true;
		} catch (IOException e) {
			Nocturne.LOG.error("Could not leave the performance mode", e);
			return false;
		}
	}
}
