package dev.nocturne.client.module.combat;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Predicate;

/** Totals of the consumables that matter in a fight: arrows, pearls, golden apples, potions, totems and blocks. */
public final class ItemCounterModule extends HudModule {
	public enum Layout { VERTICAL, HORIZONTAL }

	private record Kind(String id, Item icon, Predicate<ItemStack> matches) {
	}

	private static final Kind[] KINDS = {
			new Kind("arrows", Items.ARROW, s -> s.is(Items.ARROW) || s.is(Items.SPECTRAL_ARROW) || s.is(Items.TIPPED_ARROW)),
			new Kind("pearls", Items.ENDER_PEARL, s -> s.is(Items.ENDER_PEARL)),
			new Kind("gapples", Items.GOLDEN_APPLE, s -> s.is(Items.GOLDEN_APPLE) || s.is(Items.ENCHANTED_GOLDEN_APPLE)),
			new Kind("potions", Items.SPLASH_POTION, s -> s.is(Items.POTION) || s.is(Items.SPLASH_POTION) || s.is(Items.LINGERING_POTION)),
			new Kind("totems", Items.TOTEM_OF_UNDYING, s -> s.is(Items.TOTEM_OF_UNDYING)),
			new Kind("blocks", Items.COBBLESTONE, s -> s.getItem() instanceof BlockItem),
	};

	private final EnumSetting<Layout> layout = settings.choice("layout", Layout.VERTICAL);
	private final BoolSetting hideEmpty = settings.bool("hide_empty", true);
	private final BoolSetting[] shown = new BoolSetting[KINDS.length];

	private final ItemStack[] icons = new ItemStack[KINDS.length];
	private final String[] texts = new String[KINDS.length];
	private int count;

	public ItemCounterModule() {
		super("item_counter", ModuleCategory.COMBAT, Icons.LAYERS, false, HudAnchor.BOTTOM_LEFT, 4, -40);
		for (int i = 0; i < KINDS.length; i++) shown[i] = settings.bool("show_" + KINDS[i].id(), !KINDS[i].id().equals("totems"));
	}

	@Override
	public void update(Minecraft mc) {
		count = 0;
		if (mc.player == null) return;
		Inventory inventory = mc.player.getInventory();
		for (int k = 0; k < KINDS.length; k++) {
			if (!shown[k].value()) continue;
			int total = 0;
			ItemStack first = null;
			for (int i = 0; i < inventory.getContainerSize(); i++) {
				ItemStack stack = inventory.getItem(i);
				if (stack.isEmpty() || !KINDS[k].matches().test(stack)) continue;
				total += stack.getCount();
				if (first == null) first = stack;
			}
			if (total == 0 && hideEmpty.value()) continue;
			add(first != null ? first : new ItemStack(KINDS[k].icon()), total);
		}
	}

	@Override
	public void preview() {
		count = 0;
		int[] sample = {64, 16, 8, 6, 1, 128};
		for (int k = 0; k < KINDS.length; k++) if (shown[k].value()) add(new ItemStack(KINDS[k].icon()), sample[k]);
	}

	private void add(ItemStack icon, int total) {
		icons[count] = icon;
		texts[count] = Integer.toString(total);
		count++;
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return count > 0;
	}

	private float entryWidth(HudContext ctx, int i) {
		return 16 + 3 + ctx.width(texts[i]);
	}

	@Override
	public float contentWidth(HudContext ctx) {
		float w = 0;
		for (int i = 0; i < count; i++) {
			if (layout.value() == Layout.HORIZONTAL) w += entryWidth(ctx, i) + (i > 0 ? 7 : 0);
			else w = Math.max(w, entryWidth(ctx, i));
		}
		return w;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return layout.value() == Layout.HORIZONTAL ? 16 : count * 16 + Math.max(0, count - 1) * 2;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float cx = x, cy = y;
		for (int i = 0; i < count; i++) {
			g.renderItem(icons[i], Math.round(cx), Math.round(cy));
			int color = texts[i].equals("0") ? ctx.mutedColor() : ctx.textColor();
			ctx.text(texts[i], cx + 19, cy + (16 - ctx.capHeight()) / 2f, color);
			if (layout.value() == Layout.HORIZONTAL) cx += entryWidth(ctx, i) + 7;
			else cy += 18;
		}
	}
}
