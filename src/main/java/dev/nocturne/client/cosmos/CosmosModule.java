package dev.nocturne.client.cosmos;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.core.event.KillEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.combat.CombatTracker;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Cosmos: choose a planet, and the sky, your weapons and your kills take its style. Everything is drawn on this
 * screen only, and nothing is ever placed between you and an opponent.
 */
public final class CosmosModule extends Module {
	/** Which execution: the planet's own, or always the same one. */
	public enum KillEffect {
		PLANET, BLACK_HOLE, SUPERNOVA, CONSTELLATION, METEOR;

		Finisher finisher(CosmosWorld world) {
			return this == PLANET ? world.finisher : Finisher.valueOf(name());
		}
	}

	public final EnumSetting<CosmosWorld> world = settings.choice("world", CosmosWorld.GALAXY);
	public final BoolSetting sky = settings.bool("sky", true);
	private final NumberSetting skySize = settings.number("sky_size", 100, 50, 140, 5).unit(" %");
	private final BoolSetting lightSky = settings.bool("light_sky", false);
	public final BoolSetting kills = settings.bool("kills", true);
	private final EnumSetting<KillEffect> killEffect = settings.choice("kill_effect", KillEffect.PLANET);
	public final BoolSetting weapons = settings.bool("weapons", true);
	public final BoolSetting trail = settings.bool("trail", true);
	public final BoolSetting armor = settings.bool("armor", false);
	public final BoolSetting stars = settings.bool("stars", true);

	public CosmosModule() {
		super("cosmos", ModuleCategory.VISUAL, Icons.SPARKLES, false);
		skySize.visibleWhen(sky::value);
		lightSky.visibleWhen(sky::value);
		killEffect.visibleWhen(kills::value);
		trail.visibleWhen(weapons::value);
		sky.onChange(on -> {
			if (!on) GiantSky.close();
		});
	}

	private float heat;
	private long heatAt, hitAt;
	private int hits;

	@Override
	protected void onEnable() {
		on(AttackEvent.class, e -> {
			if (e.target() instanceof LivingEntity) hitAt = System.nanoTime();
		});
		on(TickEvent.class, e -> tick(e.client));
		on(KillEvent.class, e -> {
			if (kills.value()) Executions.start(e.victim(), killEffect.value().finisher(world.value()), world.value());
		});
		on(WorldChangeEvent.class, e -> Executions.clear());
	}

	@Override
	protected void onDisable() {
		GiantSky.close();
		Executions.clear();
	}

	private void tick(Minecraft mc) {
		int now = CombatTracker.get().confirmedHits();
		if (now != hits) {
			heat(now > hits ? 0.17f : 0);
			hits = now;
		}
		// Compiled before the first fight, not in the middle of it.
		if (mc.level != null) {
			CosmicMatter.usable(world.value());
			if (kills.value()) {
				CosmicMatter.usable(CosmosWorld.LAVA);
				Lens.usable();
			}
		}
		Executions.tick();
		SwingTrail.tidy();
	}

	/** How hot your weapon is, 0 to 1: it rises with every hit that lands and cools in a few seconds. */
	float heat(float more) {
		long now = System.nanoTime();
		heat = Math.min(1, heat * (float) Math.exp((heatAt - now) / 4e9) + more);
		heatAt = now;
		return heat;
	}

	/** 1 at the moment you hit, 0 half a second later. */
	private float hit() {
		return Math.max(0, 1 - (System.nanoTime() - hitAt) / 0.5e9f);
	}

	private static boolean isWeapon(ItemStack stack) {
		return stack.is(ItemTags.SWORDS) || stack.is(ItemTags.AXES) || stack.is(ItemTags.SPEARS) || stack.is(Items.MACE) || stack.is(Items.TRIDENT);
	}

	/** The planet on someone's weapon: yours from here, the other Nocturne players' from what they share. */
	private CosmosWorld worldOf(int entity, boolean armorPiece) {
		LocalPlayer me = Minecraft.getInstance().player;
		CosmosWorld found;
		if (me != null && me.getId() == entity) found = isEnabled() && (armorPiece ? armor : weapons).value() ? world.value() : null;
		else {
			Look look = Looks.of(entity);
			String shared = look == null ? null : armorPiece ? look.cosmosArmor() : look.cosmosWeapon();
			found = shared == null ? null : CosmosWorld.byId(shared);
		}
		return found != null && CosmicMatter.usable(found) ? found : null;
	}

	/** What you share with the other Nocturne players; null for nothing. */
	public String sharedWeapon() {
		return isEnabled() && weapons.value() ? world.value().id() : null;
	}

	public String sharedArmor() {
		return isEnabled() && armor.value() ? world.value().id() : null;
	}

	/** A player is dying: true when their body leaves in an execution. */
	public boolean takes(LivingEntity player) {
		if (!isEnabled() || !kills.value()) return false;
		CombatTracker.get().died(player);
		return Executions.hides(player);
	}

	public void submit(CameraRenderState camera, SubmitNodeCollector out) {
		if (isEnabled()) Executions.submit(camera, out);
	}

	public void bend(Vec3 camera, Matrix4f view, Matrix4f projection) {
		if (isEnabled()) Executions.lens(camera, view, projection);
	}

	/** Plays the chosen execution on a copy of yourself, in front of you. */
	public void preview(boolean crowded) {
		Executions.preview(killEffect.value().finisher(world.value()), world.value(), crowded);
	}

	/** The queue to submit a held weapon to. */
	public SubmitNodeCollector weapon(SubmitNodeCollector out, int entity, ItemStack stack, boolean firstPerson) {
		if (!isWeapon(stack)) return out;
		CosmosWorld shown = worldOf(entity, false);
		if (shown == null) return out;
		Minecraft mc = Minecraft.getInstance();
		boolean mine = mc.player != null && mc.player.getId() == entity;
		int flags = (stack.is(Items.WOODEN_SWORD) || stack.is(Items.WOODEN_AXE) ? 0 : CosmicMatter.KEEP_GRIP) | (stack.is(ItemTags.SWORDS) ? CosmicMatter.SWORD : 0);
		int state = CosmicMatter.state(mine ? heat(0) : 0.35f, mine ? hit() : 0, flags, 1);
		boolean ribbon = trail.value() && !PerformanceMode.active();
		return new CosmicCollector(out, shown, CosmicCollector.Part.ITEM, state) {
			@Override
			protected void onItem(PoseStack pose) {
				if (ribbon && mc.level != null && mc.level.getEntity(entity) instanceof LivingEntity holder && holder.getMainHandItem().is(stack.getItem())) {
					SwingTrail.draw(entity, firstPerson, holder.getAttackAnim(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false)) > 0, pose.last(), out, shown);
				}
			}
		};
	}

	/** The queue to submit your CS knife to. */
	public SubmitNodeCollector knife(SubmitNodeCollector out) {
		CosmosWorld shown = isEnabled() && weapons.value() ? world.value() : null;
		return shown == null || !CosmicMatter.usable(shown) ? out
				: new CosmicCollector(out, shown, CosmicCollector.Part.KNIFE, CosmicMatter.state(heat(0), hit(), 0, 1));
	}

	/** The queue to submit the katana on someone's back to. */
	public SubmitNodeCollector katana(SubmitNodeCollector out, int entity) {
		CosmosWorld shown = worldOf(entity, false);
		return shown == null ? out : new CosmicCollector(out, shown, CosmicCollector.Part.ITEM, CosmicMatter.state(0.35f, 0, CosmicMatter.KEEP_GRIP, 1));
	}

	/** The queue to submit an armour piece to. */
	public SubmitNodeCollector armor(SubmitNodeCollector out, int entity) {
		CosmosWorld shown = worldOf(entity, true);
		return shown == null ? out : new CosmicCollector(out, shown, CosmicCollector.Part.ARMOR, CosmicMatter.state(0.35f, 0, 0, 1));
	}

	/** {@code sun}: its angle, 0 at noon and pi at midnight; {@code day} and {@code clear}: 0 to 1. */
	public void renderSky(float sun, float day, float clear) {
		if (!isEnabled()) return;
		if (stars.value()) StarSky.render(world.value(), (1 - day) * clear);
		if (sky.value()) {
			GiantSky.render(world.value(), skySize.floatValue() / 100, lightSky.value(), -(float) Math.cos(sun), day, clear);
		}
	}
}
