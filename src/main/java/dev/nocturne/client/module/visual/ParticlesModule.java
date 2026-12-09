package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import java.util.concurrent.ThreadLocalRandom;

/** Reduces particle effects for visual comfort and clarity. Client-side only. */
public final class ParticlesModule extends Module {
	private final NumberSetting density = settings.number("density", 1.0, 0.0, 1.0, 0.05);
	private final BoolSetting hideExplosions = settings.bool("hide_explosions", false);
	private final BoolSetting hidePotions = settings.bool("hide_potions", false);
	private final BoolSetting hideCrits = settings.bool("hide_crits", false);
	private final BoolSetting hideWeather = settings.bool("hide_weather", false);
	private final BoolSetting hideSmoke = settings.bool("hide_smoke", false);

	public ParticlesModule() {
		super("particles", ModuleCategory.VISUAL, Icons.SPARKLES, false);
	}

	public boolean isHidden(ParticleOptions options) {
		if (!isEnabled()) return false;
		var type = options.getType();
		if (hideExplosions.value() && (type == ParticleTypes.EXPLOSION || type == ParticleTypes.EXPLOSION_EMITTER)) return true;
		if (hidePotions.value() && (type == ParticleTypes.ENTITY_EFFECT || type == ParticleTypes.EFFECT || type == ParticleTypes.INSTANT_EFFECT)) return true;
		if (hideCrits.value() && (type == ParticleTypes.CRIT || type == ParticleTypes.ENCHANTED_HIT)) return true;
		if (hideWeather.value() && (type == ParticleTypes.RAIN || type == ParticleTypes.SPLASH)) return true;
		return hideSmoke.value() && (type == ParticleTypes.SMOKE || type == ParticleTypes.LARGE_SMOKE);
	}

	/** Random thinning according to the density setting. */
	public boolean shouldDrop() {
		if (!isEnabled()) return false;
		double d = density.value();
		return d < 1.0 && ThreadLocalRandom.current().nextDouble() >= d;
	}
}
