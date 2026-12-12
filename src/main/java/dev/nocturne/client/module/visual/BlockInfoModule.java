package dev.nocturne.client.module.visual;

import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** The block under the crosshair: its item, name, the mod it comes from, and whether the held tool can harvest it. */
public final class BlockInfoModule extends HudModule {
	private static final int MOD_COLOR = 0xFF5B6CFF;
	private static final int OK = 0xFF55FF55;
	private static final int NO = 0xFFFF5555;

	private final BoolSetting showMod = settings.bool("show_mod", true);
	private final BoolSetting showTool = settings.bool("show_tool", true);

	private ItemStack icon = ItemStack.EMPTY;
	private String name;
	private String mod;
	private ItemStack tool = ItemStack.EMPTY;
	private boolean harvestable;

	public BlockInfoModule() {
		super("block_info", ModuleCategory.VISUAL, Icons.SEARCH, false, HudAnchor.TOP_CENTER, 0, 4);
	}

	@Override
	public void update(Minecraft mc) {
		name = null;
		if (mc.level == null || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
		BlockState state = mc.level.getBlockState(hit.getBlockPos());
		if (state.isAir()) return;
		set(state, mc.player.hasCorrectToolForDrops(state));
	}

	private void set(BlockState state, boolean canHarvest) {
		icon = new ItemStack(state.getBlock().asItem());
		name = state.getBlock().getName().getString();
		String ns = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace();
		mod = FabricLoader.getInstance().getModContainer(ns).map(c -> c.getMetadata().getName()).orElse(ns);
		tool = state.is(BlockTags.MINEABLE_WITH_PICKAXE) ? new ItemStack(Items.WOODEN_PICKAXE)
				: state.is(BlockTags.MINEABLE_WITH_AXE) ? new ItemStack(Items.WOODEN_AXE)
				: state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? new ItemStack(Items.WOODEN_SHOVEL)
				: state.is(BlockTags.MINEABLE_WITH_HOE) ? new ItemStack(Items.WOODEN_HOE) : ItemStack.EMPTY;
		harvestable = canHarvest;
	}

	@Override
	public void preview() {
		set(net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), true);
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return name != null;
	}

	private boolean toolShown() {
		return showTool.value() && !tool.isEmpty();
	}

	@Override
	public float contentWidth(HudContext ctx) {
		float text = Math.max(ctx.width(name), showMod.value() ? ctx.width(mod) : 0);
		return (icon.isEmpty() ? 0 : 20) + text + (toolShown() ? 24 : 0);
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return Math.max(18, showMod.value() ? ctx.lineHeight() * 2 + 2 : ctx.lineHeight());
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		float cx = hud.alignX(x, width, contentWidth(ctx));
		if (!icon.isEmpty()) {
			item(g, icon, cx, y + (height - 16) / 2f);
			cx += 20;
		}
		float lines = showMod.value() ? ctx.lineHeight() * 2 + 2 : ctx.lineHeight();
		float top = y + (height - lines) / 2f;
		ctx.text(name, cx, top, ctx.textColor());
		if (showMod.value()) ctx.text(mod, cx, top + ctx.lineHeight() + 2, ctx.fade(MOD_COLOR));
		if (toolShown()) {
			float tx = cx + Math.max(ctx.width(name), showMod.value() ? ctx.width(mod) : 0) + 6;
			float ty = y + (height - 16) / 2f;
			item(g, tool, tx, ty);
			var pose = g.pose();
			pose.pushMatrix();
			pose.translate(tx + 10, ty + 9);
			// Vanilla font: the check/cross glyphs are not in Nocturne's UI font.
			g.drawString(Minecraft.getInstance().font, harvestable ? "✔" : "✘", 0, 0, ctx.fade(harvestable ? OK : NO), true);
			pose.popMatrix();
		}
	}

	private static void item(GuiGraphics g, ItemStack stack, float x, float y) {
		var pose = g.pose();
		pose.pushMatrix();
		pose.translate(x, y);
		g.renderItem(stack, 0, 0);
		pose.popMatrix();
	}
}
