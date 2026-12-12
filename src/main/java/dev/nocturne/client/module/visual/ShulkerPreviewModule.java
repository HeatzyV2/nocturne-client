package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import java.util.Optional;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** Shulker boxes show their 27 slots as a grid in the tooltip, tinted with the box colour (ItemTooltipImageMixin). */
public final class ShulkerPreviewModule extends Module {
	private static final int SLOTS = 27;
	private static final int COLUMNS = 9;
	private static final int SLOT = 18;
	/** Undyed shulker purple. */
	private static final int DEFAULT_TINT = 0xFF8E6A8E;

	public record Preview(NonNullList<ItemStack> items, int tint) implements TooltipComponent {
	}

	public ShulkerPreviewModule() {
		super("shulker_preview", ModuleCategory.VISUAL, Icons.LAYOUT_GRID, false);
		TooltipComponentCallback.EVENT.register(data -> data instanceof Preview p ? new Grid(p) : null);
		// The grid replaces vanilla's "Item x3" lines.
		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
			if (preview(stack).isPresent()) lines.removeIf(l -> l.getContents() instanceof TranslatableContents t
					&& (t.getKey().equals("item.container.item_count") || t.getKey().equals("item.container.more_items")));
		});
	}

	/** The grid for a non-empty shulker box while the module is on. */
	public Optional<TooltipComponent> preview(ItemStack stack) {
		if (!isEnabled() || !(stack.getItem() instanceof BlockItem block) || !(block.getBlock() instanceof ShulkerBoxBlock box)) return Optional.empty();
		ItemContainerContents contents = stack.get(DataComponents.CONTAINER);
		if (contents == null || !contents.nonEmptyItems().iterator().hasNext()) return Optional.empty();
		NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		contents.copyInto(items);
		DyeColor color = box.getColor();
		return Optional.of(new Preview(items, color == null ? DEFAULT_TINT : ARGB.opaque(color.getTextureDiffuseColor())));
	}

	private record Grid(Preview p) implements ClientTooltipComponent {
		@Override
		public int getHeight(Font font) {
			return SLOTS / COLUMNS * SLOT + 6;
		}

		@Override
		public int getWidth(Font font) {
			return COLUMNS * SLOT + 4;
		}

		@Override
		public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics g) {
			int w = COLUMNS * SLOT + 4;
			int h = SLOTS / COLUMNS * SLOT + 4;
			g.fill(x, y, x + w, y + h, ARGB.scaleRGB(p.tint(), 0.75F));
			for (int i = 0; i < SLOTS; i++) {
				int sx = x + 2 + i % COLUMNS * SLOT;
				int sy = y + 2 + i / COLUMNS * SLOT;
				g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, ARGB.scaleRGB(p.tint(), 0.45F));
				ItemStack stack = p.items().get(i);
				if (stack.isEmpty()) continue;
				g.renderItem(stack, sx + 1, sy + 1);
				g.renderItemDecorations(font, stack, sx + 1, sy + 1);
			}
		}
	}
}
