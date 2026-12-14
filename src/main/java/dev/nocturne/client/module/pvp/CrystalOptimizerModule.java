package dev.nocturne.client.module.pvp;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Stops drawing an End Crystal the moment you hit it and, with click through on, lets your next click reach what is
 * behind it: another crystal for an attack, obsidian or bedrock for a use with a crystal in hand. That saves about one
 * round trip. Nothing is clicked for you and only vanilla packets are sent; the server still decides. A crystal it did
 * not break is drawn again. Servers can switch the whole module off (CrystalOptOut).
 *
 * <p>Independent implementation of the behaviour of Marlow's Crystal Optimizer (MIT); no code taken from it.</p>
 */
public final class CrystalOptimizerModule extends Module {
	/** The server ends Strength up to a round trip before the client hears of it. */
	private static final int STRENGTH_ENDING_TICKS = 30;

	private final BoolSetting clickThrough = settings.bool("click_through", true);
	private final NumberSetting restore = settings.number("restore_after", 30, 5, 40, 1).unit(" ticks");
	private final PendingHides<Integer> hidden = new PendingHides<>();
	/** Block action sequence at the time of each hit: a later acknowledgement means the server has handled it. */
	private final Map<Integer, Integer> sequences = new ConcurrentHashMap<>();
	private volatile boolean optedOut;
	/** Only while a click looks behind hidden crystals do entity lookups skip them. */
	private boolean seeingPast;
	private HitResult crosshair;
	private EntityHitResult nextCrystal;
	private BlockHitResult crystalBase;

	public CrystalOptimizerModule() {
		super("crystal_optimizer", ModuleCategory.CRYSTAL_PVP, Icons.ZAP, false);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> hidden.tick(sequences::remove));
		on(WorldChangeEvent.class, e -> reset());
	}

	@Override
	protected void onDisable() {
		reset();
	}

	private void reset() {
		hidden.clear(sequences::remove);
	}

	/** The server asked for the optimizer to be off, until disconnect. */
	public void setOptedOut(boolean value) {
		optedOut = value;
		if (value) reset();
	}

	private boolean active() {
		return isEnabled() && !optedOut;
	}

	/** After your own attack was sent (PvpAttackMixin). */
	public void attacked(LocalPlayer player, Entity target, int sequence) {
		// The server ignores hits outside the world border, and a hit without damage leaves the crystal standing.
		if (!active() || !(target instanceof EndCrystal) || !breaks(player)
				|| !player.level().getWorldBorder().isWithinBounds(target.blockPosition())) return;
		sequences.putIfAbsent(target.getId(), sequence);
		hidden.hide(target.getId(), restore.intValue());
	}

	/** Attack damage and effects are not synced as one value, so they are added up here. */
	private static boolean breaks(LocalPlayer player) {
		double[] damage = {player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE)};
		player.getMainHandItem().forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
			if (Attributes.ATTACK_DAMAGE.equals(attribute)) damage[0] += modifier.amount();
		});
		MobEffectInstance strength = player.getEffect(MobEffects.STRENGTH);
		if (strength != null && (strength.getDuration() < 0 || strength.getDuration() > STRENGTH_ENDING_TICKS)) {
			damage[0] += 3.0 * (strength.getAmplifier() + 1);
		}
		MobEffectInstance weakness = player.getEffect(MobEffects.WEAKNESS);
		if (weakness != null) damage[0] -= 4.0 * (weakness.getAmplifier() + 1);
		return damage[0] > 0;
	}

	/** The server has processed everything up to this block action; a crystal still there was not broken. */
	public void acknowledged(int sequence) {
		sequences.forEach((id, at) -> {
			if (at < sequence) {
				hidden.release(id);
				sequences.remove(id);
			}
		});
	}

	public boolean isHidden(Entity entity) {
		return !hidden.isEmpty() && entity instanceof EndCrystal && hidden.isHidden(entity.getId());
	}

	public void attackStarted(Minecraft mc) {
		if (behindHidden(mc) instanceof EntityHitResult target && target.getEntity() instanceof EndCrystal) {
			crosshair = mc.hitResult;
			nextCrystal = target;
			mc.hitResult = target;
		}
	}

	public void attackEnded(Minecraft mc) {
		if (nextCrystal != null) mc.hitResult = crosshair;
		nextCrystal = null;
	}

	public void useStarted(Minecraft mc) {
		if (mc.player == null || !mc.player.getMainHandItem().is(Items.END_CRYSTAL) && !mc.player.getOffhandItem().is(Items.END_CRYSTAL)
				|| !(behindHidden(mc) instanceof BlockHitResult block) || block.getType() != HitResult.Type.BLOCK) return;
		BlockState state = mc.level.getBlockState(block.getBlockPos());
		if (!state.is(Blocks.OBSIDIAN) && !state.is(Blocks.BEDROCK) || !mc.level.isEmptyBlock(block.getBlockPos().above())) return;
		crosshair = mc.hitResult;
		crystalBase = block;
	}

	/** Both hands share one crosshair: only the hand holding a crystal looks past the hidden one. */
	public void handTried(Minecraft mc, ItemStack stack) {
		if (crystalBase != null) mc.hitResult = stack.is(Items.END_CRYSTAL) ? crystalBase : crosshair;
	}

	public void useEnded(Minecraft mc) {
		if (crystalBase != null) mc.hitResult = crosshair;
		crystalBase = null;
	}

	/** What the crosshair would be on without the hidden crystals, or null when it is not on one. */
	private HitResult behindHidden(Minecraft mc) {
		if (!active() || !clickThrough.value() || mc.player == null || mc.level == null || mc.player.isSpectator()
				|| !(mc.hitResult instanceof EntityHitResult target) || !isHidden(target.getEntity())) return null;
		HitResult shown = mc.hitResult;
		Entity picked = mc.crosshairPickEntity;
		seeingPast = true;
		try {
			// The vanilla pick writes into the client, so both values are put back.
			mc.gameRenderer.pick(1.0F);
			return mc.hitResult;
		} finally {
			seeingPast = false;
			mc.hitResult = shown;
			mc.crosshairPickEntity = picked;
		}
	}

	/** Narrows a client entity lookup while looking behind (CrystalLookupMixin). */
	public Predicate<? super Entity> lookup(Predicate<? super Entity> predicate) {
		return seeingPast ? entity -> !isHidden(entity) && predicate.test(entity) : predicate;
	}

	/** What may stand in the way of placing a crystal: not the ones you already broke (CrystalPlaceMixin). */
	public List<Entity> obstructing(List<Entity> entities) {
		if (!active() || !clickThrough.value() || hidden.isEmpty()) return entities;
		List<Entity> shown = new ArrayList<>(entities);
		shown.removeIf(this::isHidden);
		return shown;
	}
}
