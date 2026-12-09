package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Locale;

/** Card with the entity you are fighting: face, name, health bar, distance and armour. */
public final class TargetHudModule extends HudModule {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final float WIDTH = 132;

	private final NumberSetting duration = settings.number("duration", 4, 1, 15, 0.5).unit(" s");
	private final BoolSetting showDistance = settings.bool("show_distance", true);
	private final BoolSetting showArmor = settings.bool("show_armor", true);
	private final BoolSetting compare = settings.bool("compare", true);

	private boolean visible;
	private String name = "";
	private String info = "";
	private float health;
	private float shown;
	private int barColor;
	private AbstractClientPlayer face;
	private final ItemStack[] armor = new ItemStack[4];
	private int armorCount;
	private boolean previewing;

	public TargetHudModule() {
		super("target_hud", ModuleCategory.COMBAT, Icons.TARGET, false, HudAnchor.CENTER, 40, 30);
	}

	@Override
	public void update(Minecraft mc) {
		previewing = false;
		CombatTracker tracker = CombatTracker.get();
		LivingEntity target = mc.player == null ? null : tracker.target(mc);
		long since = System.currentTimeMillis() - tracker.lastAttack();
		visible = target != null && target.isAlive() && since <= duration.value() * 1000;
		if (!visible) return;
		name = target.getDisplayName().getString();
		float max = Math.max(1, target.getMaxHealth());
		float hp = target.getHealth() + target.getAbsorptionAmount();
		health = Math.min(1, hp / max);
		double distance = mc.player.distanceTo(target);
		String text = String.format(Locale.ROOT, "%.1f ❤", hp);
		if (showDistance.value()) text += String.format(Locale.ROOT, "  %.1f m", distance);
		info = text;
		float own = mc.player.getHealth() + mc.player.getAbsorptionAmount();
		barColor = !compare.value() ? Theme.accent() : hp < own ? Theme.SUCCESS : hp > own ? Theme.DANGER : Theme.WARNING;
		face = target instanceof AbstractClientPlayer p ? p : null;
		armorCount = 0;
		if (showArmor.value()) {
			for (EquipmentSlot slot : ARMOR) {
				ItemStack s = target.getItemBySlot(slot);
				if (!s.isEmpty()) armor[armorCount++] = s;
			}
		}
	}

	@Override
	public void preview() {
		previewing = true;
		visible = true;
		name = "Steve";
		health = 0.65f;
		shown = health;
		info = showDistance.value() ? "13.0 ❤  2.9 m" : "13.0 ❤";
		barColor = compare.value() ? Theme.SUCCESS : Theme.accent();
		face = Minecraft.getInstance().player;
		armorCount = 0;
		if (showArmor.value()) {
			armor[armorCount++] = new ItemStack(Items.DIAMOND_HELMET);
			armor[armorCount++] = new ItemStack(Items.DIAMOND_CHESTPLATE);
			armor[armorCount++] = new ItemStack(Items.IRON_LEGGINGS);
			armor[armorCount++] = new ItemStack(Items.DIAMOND_BOOTS);
		}
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return visible;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return WIDTH;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return 30 + (armorCount > 0 ? 18 : 0);
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		// Smooth health bar: eases towards the real value every frame.
		shown += (health - shown) * 0.25f;
		if (Math.abs(health - shown) < 0.002f) shown = health;
		int ix = Math.round(x);
		int iy = Math.round(y);
		int faceSize = 28;
		float textX = x;
		if (face != null) {
			PlayerFaceRenderer.draw(g, face.getSkin(), ix, iy + 1, faceSize);
			textX = x + faceSize + 6;
		}
		ctx.text(name, textX, y + 2, ctx.textColor());
		float barY = y + 2 + ctx.lineHeight() + 1;
		int bx = Math.round(textX);
		int bw = Math.round(x + width - textX);
		g.fill(bx, Math.round(barY), bx + bw, Math.round(barY) + 4, ctx.fade(Colors.withAlpha(0xFF000000, 0.45f)));
		g.fill(bx, Math.round(barY), bx + Math.round(bw * Math.max(0, shown)), Math.round(barY) + 4, ctx.fade(barColor));
		ctx.text(info, textX, barY + 7, ctx.mutedColor());
		if (armorCount > 0) {
			int ay = iy + 31;
			for (int i = 0; i < armorCount; i++) g.renderItem(armor[i], ix + i * 18, ay);
		}
	}
}
