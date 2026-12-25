package dev.nocturne.client.cosmetic;

import com.mojang.authlib.GameProfile;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.mixin.AvatarAccessor;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Pets that follow Nocturne players. They are never added to the world: they are ticked and drawn
 * here, so they cannot block a hit, a click or your way, and the server never hears about them.
 */
public final class Pets {
	private static final Map<String, EntityType<?>> TYPES = Map.ofEntries(Map.entry("wolf", EntityType.WOLF), Map.entry("cat", EntityType.CAT),
			Map.entry("fox", EntityType.FOX), Map.entry("rabbit", EntityType.RABBIT), Map.entry("axolotl", EntityType.AXOLOTL),
			Map.entry("frog", EntityType.FROG), Map.entry("bee", EntityType.BEE), Map.entry("allay", EntityType.ALLAY),
			Map.entry("chick", EntityType.CHICKEN), Map.entry("parrot", EntityType.PARROT), Map.entry("slime", EntityType.SLIME));
	private static final double MAX_DISTANCE_SQ = 48 * 48;
	private static final float MINI_SCALE = 0.35f;

	private static final class Pet {
		LivingEntity entity;
		String kind;
		int still;
	}

	private static final Map<Integer, Pet> PETS = new HashMap<>();
	private static ClientLevel world;
	/** Negative: never the id of a real entity. */
	private static int nextId = -2_000_000;

	private Pets() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			try {
				tick(mc);
			} catch (RuntimeException e) {
				PETS.clear();
				Nocturne.LOG.error("Pets could not update", e);
			}
		});
		WorldRenderEvents.BEFORE_ENTITIES.register(Pets::render);
	}

	/** Pets alive right now (self-test). */
	public static int count() {
		return PETS.size();
	}

	private static void tick(Minecraft mc) {
		if (mc.level != world) {
			PETS.clear();
			world = mc.level;
		}
		if (mc.level == null || mc.player == null || mc.isPaused()) return;
		if (PerformanceMode.active()) {
			PETS.clear();
			return;
		}
		for (Iterator<Integer> it = PETS.keySet().iterator(); it.hasNext(); ) {
			if (!(mc.level.getEntity(it.next()) instanceof AbstractClientPlayer owner) || kindOf(mc, owner) == null) it.remove();
		}
		for (AbstractClientPlayer owner : mc.level.players()) {
			String kind = kindOf(mc, owner);
			if (kind == null) continue;
			Pet pet = PETS.get(owner.getId());
			if (pet == null || !pet.kind.equals(kind)) {
				pet = create(mc.level, owner, kind);
				if (pet == null) continue;
				PETS.put(owner.getId(), pet);
			}
			LivingEntity e = pet.entity;
			e.setOldPosAndRot();
			e.tickCount++;
			follow(mc.level, owner, pet);
			e.tick();
		}
	}

	private static String kindOf(Minecraft mc, AbstractClientPlayer owner) {
		if (owner.isSpectator() || owner.isInvisible() || !owner.isAlive() || owner.distanceToSqr(mc.player) > MAX_DISTANCE_SQ) return null;
		Look look = Looks.of(owner);
		String kind = look == null ? null : look.pet();
		return kind != null && (TYPES.containsKey(kind) || small(kind)) ? kind : null;
	}

	/** The two pets that are small players. */
	private static boolean small(String kind) {
		return kind.equals("mini") || kind.equals("lutin");
	}

	private static boolean flying(String kind) {
		return kind.equals("bee") || kind.equals("allay");
	}

	private static Pet create(ClientLevel level, AbstractClientPlayer owner, String kind) {
		LivingEntity e;
		if (small(kind)) {
			e = new MiniPlayer(level, owner, kind.equals("lutin"));
		} else if (TYPES.get(kind).create(level, EntitySpawnReason.TRIGGERED) instanceof LivingEntity living) {
			e = living;
		} else {
			return null;
		}
		e.setId(nextId--);
		if (e instanceof TamableAnimal tame) tame.setTame(true, false);
		if (kind.equals("chick") && e instanceof AgeableMob chick) chick.setBaby(true);
		e.setSilent(true);
		e.setNoGravity(true);
		e.noPhysics = true;
		Vec3 at = target(owner, kind);
		e.snapTo(at.x, at.y, at.z, owner.getYRot(), 0);
		Pet pet = new Pet();
		pet.entity = e;
		pet.kind = kind;
		return pet;
	}

	private static Vec3 target(LivingEntity owner, String kind) {
		double yaw = Math.toRadians(owner.yBodyRot), sin = Math.sin(yaw), cos = Math.cos(yaw);
		if (flying(kind)) {
			return new Vec3(owner.getX() - cos * 0.8 + sin * 0.3, owner.getY() + 1.6 + Math.sin(owner.tickCount * 0.08) * 0.15, owner.getZ() - sin * 0.8 - cos * 0.3);
		}
		return new Vec3(owner.getX() + sin * 1.1 - cos * 0.8, owner.getY(), owner.getZ() - cos * 1.1 - sin * 0.8);
	}

	private static void follow(ClientLevel level, AbstractClientPlayer owner, Pet pet) {
		LivingEntity e = pet.entity;
		Vec3 to = target(owner, pet.kind);
		double y = to.y;
		if (!flying(pet.kind) && !owner.onGround()) {
			// The owner jumps or falls: the pet stays on the ground below.
			BlockPos below = BlockPos.containing(to.x, owner.getY() + 1, to.z);
			for (int i = 0; i < 5 && level.getBlockState(below.below()).getCollisionShape(level, below.below()).isEmpty(); i++) below = below.below();
			y = Math.min(y, below.getY());
		}
		double dx = to.x - e.getX(), dz = to.z - e.getZ(), distance = dx * dx + dz * dz;
		if (distance > 196 || Math.abs(e.getY() - y) > 6) {
			e.snapTo(to.x, y, to.z);
			return;
		}
		double speed = Math.min(1, 0.12 + Math.sqrt(distance) * 0.04);
		boolean moving = distance > 0.25;
		float yaw = moving ? (float) Math.toDegrees(Math.atan2(-dx, dz)) : owner.yBodyRot;
		e.setPos(e.getX() + dx * speed, e.getY() + (y - e.getY()) * 0.4, e.getZ() + dz * speed);
		e.setDeltaMovement(Vec3.ZERO);
		e.setYRot(yaw);
		e.setYHeadRot(moving ? yaw : (float) Math.toDegrees(Math.atan2(e.getX() - owner.getX(), owner.getZ() - e.getZ())));
		e.setYBodyRot(yaw);
		pet.still = moving ? 0 : pet.still + 1;
		boolean sit = pet.still > 50;
		if (e instanceof TamableAnimal tame) tame.setInSittingPose(sit);
		if (e instanceof Fox fox) fox.setSitting(sit);
		if (e instanceof MiniPlayer mini) mini.copy(owner);
	}

	private static void render(WorldRenderContext context) {
		if (PETS.isEmpty() || context.commandQueue() == null) return;
		Minecraft mc = Minecraft.getInstance();
		var dispatcher = mc.getEntityRenderDispatcher();
		var camera = context.worldState().cameraRenderState;
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		try {
			for (Pet pet : PETS.values()) {
				EntityRenderState state = dispatcher.extractEntity(pet.entity, partial);
				state.nameTag = null;
				dispatcher.submit(state, camera, state.x - camera.pos.x, state.y - camera.pos.y, state.z - camera.pos.z, context.matrices(), context.commandQueue());
			}
		} catch (RuntimeException e) {
			PETS.clear();
			Nocturne.LOG.error("Pets could not render", e);
		}
	}

	/** A small copy of the owner, or the elf. */
	private static final class MiniPlayer extends RemotePlayer {
		private static final PlayerSkin ELF = new PlayerSkin(new ClientAsset.ResourceTexture(Identifier.fromNamespaceAndPath("nocturne", "skin/lutin")),
				null, null, DefaultPlayerSkin.getDefaultSkin().model(), false);
		private final AbstractClientPlayer owner;
		private final boolean elf;

		MiniPlayer(ClientLevel level, AbstractClientPlayer owner, boolean elf) {
			super(level, new GameProfile(UUID.randomUUID(), "pet"));
			this.owner = owner;
			this.elf = elf;
			var scale = getAttribute(Attributes.SCALE);
			if (scale != null) scale.setBaseValue(MINI_SCALE);
		}

		void copy(AbstractClientPlayer from) {
			var parts = AvatarAccessor.nocturne$customisation();
			getEntityData().set(parts, elf ? (byte) 127 : from.getEntityData().get(parts));
			setPose(Pose.STANDING);
			setSprinting(from.isSprinting());
			if (elf) return;
			for (EquipmentSlot slot : EquipmentSlot.values()) {
				if (slot != EquipmentSlot.BODY && slot != EquipmentSlot.SADDLE) setItemSlot(slot, from.getItemBySlot(slot));
			}
		}

		@Override
		public PlayerSkin getSkin() {
			return elf ? ELF : owner.getSkin();
		}
	}
}
