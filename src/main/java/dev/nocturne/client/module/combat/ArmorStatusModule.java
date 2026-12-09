package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Equipped armour (and optionally held items) with durability. */
public final class ArmorStatusModule extends HudModule {
	public enum Layout { VERTICAL, HORIZONTAL }

	public enum Durability { PERCENT, VALUE, NONE }

	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private final EnumSetting<Layout> layout = settings.choice("layout", Layout.VERTICAL);
	private final EnumSetting<Durability> durability = settings.choice("durability", Durability.PERCENT);
	private final BoolSetting showHeld = settings.bool("show_held", true);
	private final BoolSetting colorize = settings.bool("colorize", true);

	private final ItemStack[] stacks = new ItemStack[6];
	private final String[] texts = new String[6];
	private final int[] colors = new int[6];
	private int count;

	public ArmorStatusModule() {
		super("armor_status", ModuleCategory.COMBAT, Icons.SHIELD, false, HudAnchor.BOTTOM_RIGHT, -4, -40);
	}

	@Override
	public void update(Minecraft mc) {
		count = 0;
		if (mc.player == null) return;
		for (EquipmentSlot slot : ARMOR) add(mc.player.getItemBySlot(slot));
		if (showHeld.value()) {
			add(mc.player.getMainHandItem());
			add(mc.player.getOffhandItem());
		}
	}

	@Override
	public void preview() {
		count = 0;
		add(new ItemStack(Items.DIAMOND_HELMET));
		add(new ItemStack(Items.DIAMOND_CHESTPLATE));
		add(new ItemStack(Items.DIAMOND_LEGGINGS));
		add(new ItemStack(Items.DIAMOND_BOOTS));
		if (showHeld.value()) add(new ItemStack(Items.DIAMOND_SWORD));
	}

	private void add(ItemStack stack) {
		if (stack == null || stack.isEmpty() || count >= stacks.length) return;
		stacks[count] = stack;
		if (stack.isDamageableItem()) {
			int max = stack.getMaxDamage();
			int left = max - stack.getDamageValue();
			float ratio = max == 0 ? 1 : left / (float) max;
			texts[count] = switch (durability.value()) {
				case PERCENT -> Math.round(ratio * 100) + "%";
				case VALUE -> Integer.toString(left);
				case NONE -> "";
			};
			colors[count] = ratio > 0.5f ? Theme.SUCCESS : ratio > 0.2f ? Theme.WARNING : Theme.DANGER;
		} else {
			texts[count] = stack.getCount() > 1 ? Integer.toString(stack.getCount()) : "";
			colors[count] = 0;
		}
		count++;
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return count > 0;
	}

	private float textWidth(HudContext ctx) {
		float w = 0;
		for (int i = 0; i < count; i++) w = Math.max(w, ctx.width(texts[i]));
		return w;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		if (layout.value() == Layout.HORIZONTAL) {
			float w = 0;
			for (int i = 0; i < count; i++) w += 16 + (texts[i].isEmpty() ? 0 : 2 + ctx.width(texts[i])) + (i > 0 ? 6 : 0);
			return w;
		}
		float tw = textWidth(ctx);
		return 16 + (tw > 0 ? 4 + tw : 0);
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return layout.value() == Layout.HORIZONTAL ? 16 : count * 16 + Math.max(0, count - 1) * 2;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float cx = x;
		float cy = y;
		for (int i = 0; i < count; i++) {
			g.renderItem(stacks[i], Math.round(cx), Math.round(cy));
			int color = colorize.value() && colors[i] != 0 ? ctx.fade(Colors.mix(colors[i], ctx.textColor(), 0.15f)) : ctx.textColor();
			if (!texts[i].isEmpty()) ctx.text(texts[i], cx + 20, cy + (16 - ctx.capHeight()) / 2f, color);
			if (layout.value() == Layout.HORIZONTAL) cx += 16 + (texts[i].isEmpty() ? 0 : 2 + ctx.width(texts[i])) + 6;
			else cy += 18;
		}
	}
}
