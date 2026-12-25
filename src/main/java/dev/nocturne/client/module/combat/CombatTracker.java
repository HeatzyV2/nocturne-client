package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Shared combat state for the combat modules, built only from what the client already sees: the entity you swung
 * at, whether its hurt animation started right after (a confirmed hit), the reach of that swing, and when you were
 * last hurt. One instance, ticked always (a few comparisons per tick).
 */
public final class CombatTracker {
	public static final long CONFIRM_WINDOW_MS = 600;

	private static final CombatTracker INSTANCE = new CombatTracker();

	private int targetId = -1;
	private int lastTargetHurt;
	private long lastAttack;
	private long lastConfirmedHit;
	private long lastPlayerHurt;
	private int lastPlayerHurtTime;
	private double lastReach = -1;
	private double pendingReach = -1;
	private int confirmedHits;

	private CombatTracker() {
	}

	public static CombatTracker get() {
		return INSTANCE;
	}

	public static void install(EventBus bus) {
		bus.subscribe(AttackEvent.class, INSTANCE::onAttack);
		bus.subscribe(TickEvent.class, e -> INSTANCE.tick(e.client));
		bus.subscribe(WorldChangeEvent.class, e -> INSTANCE.reset());
	}

	private void onAttack(AttackEvent e) {
		if (!(e.target() instanceof LivingEntity living) || TrainingDummyModule.is(living)) return;
		Minecraft mc = Minecraft.getInstance();
		targetId = living.getId();
		lastTargetHurt = living.hurtTime;
		lastAttack = e.timeMillis();
		pendingReach = mc.player == null ? -1 : reach(mc.player.getEyePosition(), living.getBoundingBox());
	}

	/** Distance from the eyes to the closest point of the box: what the server measures for a hit. */
	static double reach(Vec3 eye, AABB box) {
		double dx = Math.max(Math.max(box.minX - eye.x, 0), eye.x - box.maxX);
		double dy = Math.max(Math.max(box.minY - eye.y, 0), eye.y - box.maxY);
		double dz = Math.max(Math.max(box.minZ - eye.z, 0), eye.z - box.maxZ);
		return Math.sqrt(dx * dx + dy * dy + dz * dz);
	}

	private void tick(Minecraft mc) {
		if (mc == null || mc.player == null || mc.level == null) return;
		long now = System.currentTimeMillis();
		int hurt = mc.player.hurtTime;
		if (hurt > lastPlayerHurtTime) lastPlayerHurt = now;
		lastPlayerHurtTime = hurt;
		LivingEntity target = target(mc);
		if (target != null) {
			int targetHurt = target.hurtTime;
			if (targetHurt > lastTargetHurt && now - lastAttack <= CONFIRM_WINDOW_MS) {
				lastConfirmedHit = now;
				confirmedHits++;
				if (pendingReach >= 0) lastReach = pendingReach;
			}
			lastTargetHurt = targetHurt;
		}
	}

	public void reset() {
		targetId = -1;
		lastAttack = lastConfirmedHit = lastPlayerHurt = 0;
		lastReach = pendingReach = -1;
	}

	/** The last entity you swung at, if it is still loaded. */
	public LivingEntity target(Minecraft mc) {
		if (targetId < 0 || mc.level == null) return null;
		Entity e = mc.level.getEntity(targetId);
		return e instanceof LivingEntity living ? living : null;
	}

	public long lastAttack() {
		return lastAttack;
	}

	public long lastConfirmedHit() {
		return lastConfirmedHit;
	}

	public long lastPlayerHurt() {
		return lastPlayerHurt;
	}

	/** Increments on every confirmed hit: lets listeners notice new hits without their own subscription. */
	public int confirmedHits() {
		return confirmedHits;
	}

	/** Reach of the last confirmed hit in blocks, or -1. */
	public double lastReach() {
		return lastReach;
	}

	/** Last time you dealt or took a hit. */
	public long lastCombat() {
		return Math.max(lastConfirmedHit, lastPlayerHurt);
	}
}
