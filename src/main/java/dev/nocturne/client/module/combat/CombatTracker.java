package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.EventBus;
import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.core.event.KillEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared combat state for the combat modules, built only from what the client already sees: the entity you swung
 * at, whether its hurt animation started right after (a confirmed hit), the reach of that swing, and when you were
 * last hurt. One instance, ticked always (a few comparisons per tick).
 */
public final class CombatTracker {
	public static final long CONFIRM_WINDOW_MS = 600;
	private static final long KILL_WINDOW_MS = 3000, BLAST_WINDOW_MS = 1200;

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
	private EventBus bus;
	/** The last crystal or anchor you set off, and the deaths already reported (by identity: a respawned player keeps its id). */
	private Vec3 blastAt;
	private long lastBlast;
	private final List<LivingEntity> dead = new ArrayList<>();

	private CombatTracker() {
	}

	public static CombatTracker get() {
		return INSTANCE;
	}

	public static void install(EventBus bus) {
		INSTANCE.bus = bus;
		bus.subscribe(AttackEvent.class, INSTANCE::onAttack);
		bus.subscribe(TickEvent.class, e -> INSTANCE.tick(e.client));
		bus.subscribe(WorldChangeEvent.class, e -> INSTANCE.reset());
	}

	private void onAttack(AttackEvent e) {
		if (e.target() instanceof EndCrystal crystal) blast(crystal.position());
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
			died(target);
		}
		if (blastAt != null && now - lastBlast < BLAST_WINDOW_MS) for (Player p : mc.level.players()) died(p);
		if (!dead.isEmpty()) dead.removeIf(e -> e.isRemoved() || !e.isDeadOrDying());
	}

	/** You set off a crystal or an anchor here. */
	public void blast(Vec3 at) {
		blastAt = at;
		lastBlast = System.currentTimeMillis();
	}

	/** Called for whoever may have just died: posts a {@link KillEvent}, once, when it is your doing. */
	public void died(LivingEntity victim) {
		if (bus == null || !victim.isDeadOrDying() || victim == Minecraft.getInstance().player) return;
		for (LivingEntity known : dead) if (known == victim) return;
		if (!yours(victim)) return;
		dead.add(victim);
		bus.post(new KillEvent(victim));
	}

	/** What happens to them now is your doing: you just hit them, or set off a crystal or an anchor next to them. */
	public boolean yours(LivingEntity victim) {
		long now = System.currentTimeMillis();
		return victim.getId() == targetId && now - lastAttack <= KILL_WINDOW_MS
				|| blastAt != null && now - lastBlast < BLAST_WINDOW_MS && victim.position().distanceToSqr(blastAt) < 12 * 12;
	}

	public void reset() {
		blastAt = null;
		dead.clear();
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
