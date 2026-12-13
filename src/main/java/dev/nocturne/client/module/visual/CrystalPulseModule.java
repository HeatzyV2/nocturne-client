package dev.nocturne.client.module.visual;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.fx.CrystalPulseRenderer;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

/**
 * Crystal PvP light (ported from 67Client): soft halos on nearby end crystals and a ripple when one explodes, which can
 * replace the vanilla explosion cloud (ClientPacketListenerCrystalMixin). Halos keep the depth test: no x-ray.
 */
public final class CrystalPulseModule extends Module {
	public enum CrystalTone { OPAL, AMETHYST, GLACIER, ROSE, EMBER }

	public enum CrystalStyle { HALO, ORBIT, MINIMAL }

	private static final int MAX_TRACKED = 64;
	private static final int MAX_HALOS = 12;
	private static final int MAX_PULSES = 12;

	public final EnumSetting<CrystalTone> palette = settings.choice("tone", CrystalTone.OPAL);
	public final EnumSetting<CrystalStyle> style = settings.choice("style", CrystalStyle.HALO);
	public final NumberSetting intensity = settings.number("intensity", 75, 15, 100, 5).unit("%");
	public final NumberSetting size = settings.number("size", 100, 70, 140, 5).unit("%");
	public final BoolSetting halos = settings.bool("halos", true);
	public final BoolSetting focus = settings.bool("focus", true);
	public final BoolSetting impacts = settings.bool("impacts", true);
	public final BoolSetting cleanExplosions = settings.bool("clean_explosions", true);
	public final NumberSetting lifetime = settings.number("lifetime", 0.65, 0.25, 1.2, 0.05).unit("s");
	public final NumberSetting spread = settings.number("spread", 2.2, 1, 3.5, 0.1).unit(" m");
	public final BoolSetting shards = settings.bool("shards", true);
	public final NumberSetting range = settings.number("range", 24, 8, 48, 2).unit(" m");
	private final Map<Integer, TrackedCrystal> tracked = new LinkedHashMap<>();
	private final List<Pulse> pulses = new ArrayList<>();
	private ClientLevel world;
	private Vec3 lastPlayer;
	private double clock;
	private double previousClock;

	public CrystalPulseModule() {
		super("crystal_pulse", ModuleCategory.VISUAL, Icons.ZAP, false);
		style.visibleWhen(halos::value);
		size.visibleWhen(halos::value);
		focus.visibleWhen(halos::value);
		lifetime.visibleWhen(impacts::value);
		cleanExplosions.visibleWhen(impacts::value);
		spread.visibleWhen(impacts::value);
		shards.visibleWhen(impacts::value);
		// Crystals placed and blown up within one tick are only seen here.
		ClientEntityEvents.ENTITY_LOAD.register((entity, level) -> onCrystalLoad(entity));
		ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> onCrystalUnload(entity));
		WorldRenderEvents.END_MAIN.register(context -> {
			if (!isEnabled() || context.matrices() == null || !(context.consumers() instanceof MultiBufferSource.BufferSource buffers)) return;
			try {
				CrystalPulseRenderer.render(buffers, context.matrices(), context.worldState(), this);
			} catch (RuntimeException e) {
				clear();
				dev.nocturne.client.core.Nocturne.LOG.error("Crystal Pulse could not render", e);
			}
		});
	}

	@Override
	protected void onEnable() {
		clear();
		on(TickEvent.class, e -> tick());
	}

	@Override
	protected void onDisable() {
		clear();
	}

	private boolean ready() {
		Minecraft mc = Minecraft.getInstance();
		if (!isEnabled()) return false;
		if (world != mc.level) {
			clear();
			world = mc.level;
		}
		if (mc.player == null || world == null) return false;
		if (lastPlayer != null && mc.player.position().distanceToSqr(lastPlayer) > 64.0) {
			clear();
			world = mc.level;
		}
		lastPlayer = mc.player.position();
		return true;
	}

	private void onCrystalLoad(Entity entity) {
		if (entity instanceof EndCrystal crystal && ready() && entity.level() == world) observe(crystal);
	}

	private void onCrystalUnload(Entity entity) {
		if (entity instanceof EndCrystal crystal && ready() && entity.level() == world) {
			observe(crystal);
			TrackedCrystal entry = tracked.get(crystal.getId());
			if (entry != null) entry.removedAt = clock;
		}
	}

	private void observe(EndCrystal crystal) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || crystal.distanceToSqr(player) > range.value() * range.value()) return;
		TrackedCrystal entry = tracked.get(crystal.getId());
		if (entry == null || entry.entity != crystal) {
			if (tracked.size() >= MAX_TRACKED) tracked.remove(tracked.keySet().iterator().next());
			tracked.put(crystal.getId(), new TrackedCrystal(crystal, clock));
		}
	}

	/** Called for every explosion packet; true when it matched a tracked crystal. */
	public boolean onExplosion(Vec3 center) {
		if (!ready() || !impacts.value()) return false;
		Minecraft mc = Minecraft.getInstance();
		if (center.distanceToSqr(mc.player.position()) > range.value() * range.value()) return false;
		TrackedCrystal match = null;
		for (TrackedCrystal entry : tracked.values()) {
			if (clock - entry.removedAt <= 0.3 && entry.position.distanceToSqr(center) <= 0.36 && (match == null || entry.born >= match.born)) {
				match = entry;
			}
		}
		if (match == null) return false;
		if (match.detonated) return true;
		match.detonated = true;
		if (pulses.size() >= MAX_PULSES) pulses.removeFirst();
		pulses.add(new Pulse(center.add(0.0, 0.055, 0.0), clock, lifetime.value(), match.entity.getId()));
		return true;
	}

	/** Whether to hide the vanilla cloud of an explosion that matched a crystal. */
	public boolean cleansExplosion(boolean crystal) {
		LocalPlayer player = Minecraft.getInstance().player;
		return crystal && cleanExplosions.value() && player != null && !player.isSpectator();
	}

	private void tick() {
		if (!ready()) return;
		Minecraft mc = Minecraft.getInstance();
		if (mc.isPaused()) return;
		previousClock = clock;
		clock += 0.05;
		double radius = range.value();
		world.getEntitiesOfClass(EndCrystal.class, mc.player.getBoundingBox().inflate(radius)).stream()
				.filter(crystal -> crystal.distanceToSqr(mc.player) <= radius * radius)
				.sorted(Comparator.comparingDouble(crystal -> crystal.distanceToSqr(mc.player)))
				.limit(MAX_TRACKED)
				.forEach(this::observe);
		Iterator<TrackedCrystal> iterator = tracked.values().iterator();
		while (iterator.hasNext()) {
			TrackedCrystal entry = iterator.next();
			entry.previousPosition = entry.position;
			entry.position = entry.entity.position();
			if (entry.entity.isRemoved() && Double.isInfinite(entry.removedAt)) entry.removedAt = clock;
			if (clock - entry.removedAt > 0.3 || entry.position.distanceToSqr(mc.player.position()) > radius * radius) iterator.remove();
		}
		pulses.removeIf(pulse -> clock - pulse.born() > pulse.duration() || pulse.position().distanceToSqr(mc.player.position()) > radius * radius);
		if (!impacts.value()) pulses.clear();
	}

	public List<Halo> halos(float partial) {
		Minecraft mc = Minecraft.getInstance();
		if (!halos.value() || mc.player == null || world != mc.level) return List.of();
		return tracked.values().stream()
				.filter(entry -> !entry.entity.isRemoved() && Double.isInfinite(entry.removedAt) && !entry.detonated)
				.sorted(Comparator.comparingDouble(entry -> entry.position.distanceToSqr(mc.player.position())))
				.limit(MAX_HALOS)
				.map(entry -> new Halo(entry.previousPosition.lerp(entry.position, partial),
						Math.clamp((effectTime(partial) - entry.born) / 0.18, 0.0, 1.0), entry.entity.getId()))
				.toList();
	}

	public double effectTime(float partial) {
		return Mth.lerp(partial, previousClock, clock);
	}

	public double animationTime(float partial) {
		return effectTime(partial);
	}

	public List<Pulse> pulses() {
		return List.copyOf(pulses);
	}

	public boolean inWorld(ClientLevel level) {
		return world == level;
	}

	public void clear() {
		tracked.clear();
		pulses.clear();
		world = null;
		lastPlayer = null;
		clock = previousClock = 0.0;
	}

	public record Halo(Vec3 position, double arrival, int id) {
	}

	public record Pulse(Vec3 position, double born, double duration, int seed) {
	}

	private static final class TrackedCrystal {
		final EndCrystal entity;
		final double born;
		Vec3 position;
		Vec3 previousPosition;
		double removedAt = Double.POSITIVE_INFINITY;
		boolean detonated;

		TrackedCrystal(EndCrystal entity, double born) {
			this.entity = entity;
			this.born = born;
			this.position = this.previousPosition = entity.position();
		}
	}
}
