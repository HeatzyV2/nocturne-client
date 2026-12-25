package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Training dummy: turning the module on puts an armour stand in front of you that only exists on
 * your client. Hits on it never reach the server: ClientLifecycle's attack callback stops them.
 */
public final class TrainingDummyModule extends HudModule {
	public enum DummyArmor { NONE, LEATHER, IRON, DIAMOND, NETHERITE }

	/** Far above the ids servers hand out. */
	private static final int ID = 2_000_000_011;
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final String[] PIECES = {"helmet", "chestplate", "leggings", "boots"};
	private static final int CRIT = 0xFFFFC94D;
	/** An entity cannot be hurt again sooner than this. */
	private static final long TOO_EARLY_MS = 480;
	private static final long COMBO_MS = 3000;
	private static final long DPS_WINDOW_MS = 4000;

	private record Pop(String text, int color, long at, float dx, boolean big) {
	}

	private record Damage(long at, float amount) {
	}

	private final EnumSetting<DummyArmor> armor = settings.choice("armor", DummyArmor.DIAMOND);
	private final BoolSetting popups = settings.bool("popups", true);
	/** Kept with the profile like every setting. */
	private final NumberSetting best = settings.number("best", 0, 0, 9999, 1);

	private ArmorStand stand;
	private ClientLevel world;
	private float yaw;
	private int combo, hits, crits;
	private long lastHit, popAt, critAt, recordAt;
	private final ArrayDeque<Damage> recent = new ArrayDeque<>();
	private final List<Pop> pops = new ArrayList<>();
	private boolean near;

	public TrainingDummyModule() {
		super("training_dummy", ModuleCategory.COMBAT, Icons.TARGET, false, HudAnchor.CENTER, 116, -5);
		armor.onChange(v -> dress());
		best.hidden();
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, "training_dummy"), (g, delta) -> renderPops(g));
	}

	public static boolean is(Entity entity) {
		return entity != null && entity.getId() == ID;
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
		on(WorldChangeEvent.class, e -> {
			if (stand != null) setEnabled(false);
		});
	}

	@Override
	protected void onDisable() {
		if (stand != null) stand.discard();
		stand = null;
		world = null;
		near = false;
		combo = hits = crits = 0;
		lastHit = 0;
		recent.clear();
		pops.clear();
	}

	private void tick(Minecraft mc) {
		if (mc.level == null || mc.player == null) return;
		if (stand == null) {
			place(mc.level, mc.player);
			return;
		}
		if (mc.level != world || stand.isRemoved() || mc.player.distanceToSqr(stand) > 6400) {
			setEnabled(false);
			return;
		}
		face();
		long now = System.currentTimeMillis();
		if (combo > 0 && now - lastHit > COMBO_MS) combo = 0;
		recent.removeIf(d -> now - d.at > DPS_WINDOW_MS);
	}

	private void place(ClientLevel level, LocalPlayer player) {
		double angle = Math.toRadians(player.getYRot());
		double dx = -Math.sin(angle), dz = Math.cos(angle), reach = 2.4;
		double y = player.getY() + 0.6;
		while (reach > 1.2 && !free(level, player.getX() + dx * reach, y, player.getZ() + dz * reach)) reach -= 0.2;
		double x = player.getX() + dx * reach, z = player.getZ() + dz * reach;
		for (int i = 0; i < 60 && free(level, x, y - 0.1, z); i++) y -= 0.1;
		ArmorStand s = new ArmorStand(EntityType.ARMOR_STAND, level);
		s.setId(ID);
		s.snapTo(x, y, z);
		s.setNoGravity(true);
		s.setShowArms(true);
		yaw = player.getYRot() + 180;
		stand = s;
		world = level;
		face();
		dress();
		level.addEntity(s);
		sound(SoundEvents.ARMOR_STAND_PLACE, 1);
	}

	private static boolean free(ClientLevel level, double x, double y, double z) {
		return level.noCollision(new AABB(x - 0.25, y, z - 0.25, x + 0.25, y + 1.9, z + 0.25));
	}

	private void face() {
		stand.setYRot(yaw);
		stand.setYBodyRot(yaw);
		stand.setYHeadRot(yaw);
		stand.yBodyRotO = stand.yHeadRotO = yaw;
	}

	private void dress() {
		if (stand == null) return;
		for (int i = 0; i < SLOTS.length; i++) {
			stand.setItemSlot(SLOTS[i], armor.value() == DummyArmor.NONE ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(
					Identifier.withDefaultNamespace(armor.value().name().toLowerCase(Locale.ROOT) + "_" + PIECES[i]))));
		}
	}

	/** A hit on the dummy, from the attack callback. */
	public void hit(LocalPlayer player) {
		if (stand == null) return;
		long now = System.currentTimeMillis();
		float strength = Ease.clamp01(player.getAttackStrengthScale(0.5f));
		player.resetAttackStrengthTicker();
		if (now - lastHit < TOO_EARLY_MS) {
			pop(Lang.t("nocturne.dummy.too_early"), 0xFF9AA4B8, now, 26, false);
			sound(SoundEvents.PLAYER_ATTACK_NODAMAGE, 0.6f);
			return;
		}
		boolean crit = strength > 0.9f && player.fallDistance > 0 && !player.onGround() && !player.onClimbable() && !player.isInWater()
				&& !player.isPassenger() && !player.isSprinting();
		boolean weak = strength < 0.85f;
		float damage = damage(player.getMainHandItem()) * (0.2f + strength * strength * 0.8f) * (crit ? 1.5f : 1);
		combo++;
		hits++;
		if (crit) {
			crits++;
			critAt = now;
		}
		popAt = lastHit = now;
		recent.add(new Damage(now, damage));
		if (combo > best.intValue()) {
			if (combo >= 5 && now - recordAt > 15_000) recordAt = now;
			best.set((double) combo);
		}
		pop(hearts(damage), crit ? CRIT : weak ? 0xFFB9BEC9 : 0xFFFF6B6B, now, 44, crit);
		stand.handleEntityEvent((byte) 32);
		if (crit) player.crit(stand);
		sound(crit ? SoundEvents.PLAYER_ATTACK_CRIT : weak ? SoundEvents.PLAYER_ATTACK_WEAK : SoundEvents.PLAYER_ATTACK_STRONG, 0.9f);
	}

	private static String hearts(float damage) {
		return String.format(Locale.ROOT, damage >= 10 ? "%.0f" : "%.1f", damage / 2).replace(".0", "");
	}

	/** shortcut: base damage without enchantments or potion effects, read the item attributes if players want exact numbers. */
	static float damage(ItemStack stack) {
		return stack.isEmpty() ? 1 : damage(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
	}

	static float damage(String id) {
		int tier = id.startsWith("netherite") ? 4 : id.startsWith("diamond") ? 3 : id.startsWith("iron") ? 2 : id.startsWith("stone") || id.startsWith("copper") ? 1 : 0;
		if (id.endsWith("_sword")) return 4 + tier;
		if (id.endsWith("_pickaxe")) return 2 + tier;
		if (id.endsWith("_axe")) return tier == 0 ? 7 : tier == 4 ? 10 : 9;
		if (id.endsWith("_shovel")) return 2.5f + tier;
		return id.equals("trident") ? 9 : id.equals("mace") ? 6 : 1;
	}

	private void pop(String text, int color, long now, float spread, boolean big) {
		if (!popups.value()) return;
		if (pops.size() >= 12) pops.removeFirst();
		pops.add(new Pop(text, color, now, (float) (Math.random() - 0.5) * spread, big));
	}

	private void sound(SoundEvent event, float volume) {
		world.playLocalSound(stand.getX(), stand.getY(), stand.getZ(), event, SoundSource.PLAYERS, volume, 1, false);
	}

	// --- Drawing ---

	private void renderPops(GuiGraphics g) {
		if (!isEnabled() || Minecraft.getInstance().options.hideGui) return;
		long now = System.currentTimeMillis();
		pops.removeIf(p -> now - p.at > 900);
		float cx = g.guiWidth() / 2f, cy = g.guiHeight() / 2f;
		for (Pop p : pops) {
			float t = (now - p.at) / 900f;
			float scale = (p.big ? 1.35f : 0.95f) * (1 + 0.5f * (float) Math.exp(-t * 14));
			label(g, p.text, cx + p.dx, cy - 22 - 26 * Ease.ease(t * 1.4f), scale, Colors.fade(p.color, Math.min(1, (1 - t) * 2.2f)));
		}
		if (popups.value() && now - critAt < 700) {
			float t = (now - critAt) / 700f;
			label(g, Lang.t("nocturne.dummy.critical"), cx, cy + 14, 0.8f + 0.35f * (float) Math.exp(-t * 12), Colors.fade(CRIT, Math.min(1, (1 - t) * 2)));
		}
	}

	/** Centred text with a soft shadow, scaled around its top centre. */
	static void label(GuiGraphics g, String text, float cx, float y, float scale, int color) {
		g.pose().pushMatrix();
		g.pose().translate(cx, y);
		g.pose().scale(scale, scale);
		Text.drawCentered(g, text, FontRole.SEMIBOLD, 0.7f, 0.7f, Colors.fade(0xA0000000, Colors.a(color) / 255f));
		Text.drawCentered(g, text, FontRole.SEMIBOLD, 0, 0, color);
		g.pose().popMatrix();
	}

	@Override
	public void update(Minecraft mc) {
		near = stand != null && mc.player != null && mc.player.distanceToSqr(stand) < 196;
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return near;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return 104;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return 16 + ctx.lineHeight() * 4;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		long now = System.currentTimeMillis();
		int color = Colors.mix(ctx.accentColor(), CRIT, Ease.clamp01((combo - 1) / 14f));
		float bump = 1 + 0.45f * (float) Math.exp(-Math.max(0, now - popAt) / 90f);
		g.pose().pushMatrix();
		g.pose().translate(x, y + 5);
		g.pose().scale(1.5f * bump, 1.5f * bump);
		ctx.text("x" + combo, 0, -ctx.capHeight() / 2, combo > 0 ? color : ctx.mutedColor());
		g.pose().popMatrix();
		String record = Lang.t("nocturne.dummy.best", best.intValue());
		ctx.text(record, x + width - ctx.width(record), y + 1, now - recordAt < 2500 ? ctx.fade(CRIT) : ctx.mutedColor());
		float left = combo > 0 ? Ease.clamp01(1 - (now - lastHit) / (float) COMBO_MS) : 0;
		Render2D.roundRect(g, x, y + 13, width, 2, 1, ctx.fade(0x30FFFFFF));
		if (left > 0) Render2D.roundRect(g, x, y + 13, width * left, 2, 1, color);
		float dps = 0;
		for (Damage d : recent) dps += d.amount;
		float row = y + 20;
		row(ctx, "nocturne.dummy.hits", String.valueOf(hits), x, row, width);
		row(ctx, "nocturne.dummy.crits", hits == 0 ? "0 %" : Math.round(crits * 100f / hits) + " %", x, row + ctx.lineHeight(), width);
		row(ctx, "nocturne.dummy.dps", String.format(Locale.ROOT, "%.1f", dps / 2 / (DPS_WINDOW_MS / 1000f)), x, row + ctx.lineHeight() * 2, width);
	}

	private static void row(HudContext ctx, String key, String value, float x, float y, float width) {
		ctx.text(Lang.t(key), x, y, ctx.mutedColor());
		ctx.text(value, x + width - ctx.width(value), y, ctx.textColor());
	}
}
