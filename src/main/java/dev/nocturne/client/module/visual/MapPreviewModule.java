package dev.nocturne.client.module.visual;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.Optional;
import net.fabricmc.fabric.api.client.rendering.v1.TooltipComponentCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.state.MapRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Filled maps show their picture in the tooltip (ItemTooltipImageMixin). */
public final class MapPreviewModule extends Module {
	private final NumberSetting size = settings.number("size", 96, 64, 128, 16).unit(" px");

	public record Preview(MapId id, int size) implements TooltipComponent {
	}

	public MapPreviewModule() {
		super("map_preview", ModuleCategory.VISUAL, Icons.LAYOUT_GRID, false);
		TooltipComponentCallback.EVENT.register(data -> data instanceof Preview p ? new Picture(p) : null);
	}

	/** The picture for a filled map the client has data for, while the module is on. */
	public Optional<TooltipComponent> preview(ItemStack stack) {
		Minecraft mc = Minecraft.getInstance();
		if (!isEnabled() || mc.level == null) return Optional.empty();
		MapId id = stack.get(DataComponents.MAP_ID);
		if (id == null || mc.level.getMapData(id) == null) return Optional.empty();
		return Optional.of(new Preview(id, size.intValue()));
	}

	private static final class Picture implements ClientTooltipComponent {
		private final Preview p;
		private final MapRenderState state = new MapRenderState();

		private Picture(Preview p) {
			this.p = p;
		}

		@Override
		public int getHeight(Font font) {
			return p.size() + 4;
		}

		@Override
		public int getWidth(Font font) {
			return p.size() + 2;
		}

		@Override
		public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics g) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.level == null) return;
			MapItemSavedData data = mc.level.getMapData(p.id());
			if (data == null) return;
			g.fill(x, y, x + p.size() + 2, y + p.size() + 2, 0xFF3A2A1A);
			g.pose().pushMatrix();
			g.pose().translate(x + 1, y + 1);
			g.pose().scale(p.size() / 128.0F, p.size() / 128.0F);
			mc.getMapRenderer().extractRenderState(p.id(), data, state);
			g.submitMapRenderState(state);
			g.pose().popMatrix();
		}
	}
}
