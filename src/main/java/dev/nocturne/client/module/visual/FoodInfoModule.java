package dev.nocturne.client.module.visual;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Food information: hunger/saturation in item tooltips, a saturation glow behind the hunger bar, and a pulsing
 * preview of the hunger and health a held food would restore (GuiFoodMixin). Exhaustion is not shown: the
 * server never sends it to the client.
 */
public final class FoodInfoModule extends Module {
	private static final Identifier FOOD_FULL = Identifier.withDefaultNamespace("hud/food_full");
	private static final Identifier FOOD_HALF = Identifier.withDefaultNamespace("hud/food_half");
	private static final Identifier HEART_FULL = Identifier.withDefaultNamespace("hud/heart/full");
	private static final Identifier HEART_HALF = Identifier.withDefaultNamespace("hud/heart/half");
	private static final int GOLD = 0xFFD447;

	private final BoolSetting tooltip = settings.bool("tooltip", true);
	private final BoolSetting saturation = settings.bool("saturation", true);
	private final BoolSetting hungerPreview = settings.bool("hunger_preview", true);
	private final BoolSetting healthPreview = settings.bool("health_preview", true);

	public FoodInfoModule() {
		super("food_info", ModuleCategory.VISUAL, Icons.DROPLETS, false);
		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> addTooltip(stack, lines));
	}

	private void addTooltip(ItemStack stack, List<Component> lines) {
		if (!isEnabled() || !tooltip.value()) return;
		FoodProperties food = stack.get(DataComponents.FOOD);
		if (food == null) return;
		lines.add(Math.min(1, lines.size()), Component.literal(Lang.t("nocturne.food_info.tooltip",
				food.nutrition(), String.format(java.util.Locale.ROOT, "%.1f", food.saturation()))).withStyle(ChatFormatting.GOLD));
	}

	/** Held food the player could eat now, or null. */
	private static FoodProperties heldFood(Player player) {
		for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
			FoodProperties food = stack.get(DataComponents.FOOD);
			if (food != null && (food.canAlwaysEat() || player.getFoodData().needsFood())) return food;
		}
		return null;
	}

	private static float pulse() {
		return 0.3F + 0.35F * (Mth.sin((System.currentTimeMillis() % 1200L) / 1200.0F * Mth.TWO_PI) + 1.0F) / 2.0F;
	}

	/** Behind the hunger icons: a gold glow on each slot covered by saturation. y = row top, right = row right edge. */
	public void renderFoodBackground(GuiGraphics g, Player player, int y, int right) {
		if (!isEnabled() || !saturation.value()) return;
		float sat = player.getFoodData().getSaturationLevel();
		for (int slot = 0; slot < 10; slot++) {
			float amount = Mth.clamp(sat - slot * 2, 0.0F, 2.0F) / 2.0F;
			if (amount <= 0) break;
			int x = right - slot * 8 - 9;
			g.fill(x, y, x + 9, y + 9, ARGB.color(Math.round(150 * amount), GOLD));
		}
	}

	/** Over the hunger icons: the hunger the held food would restore. */
	public void renderFoodPreview(GuiGraphics g, Player player, int y, int right) {
		if (!isEnabled() || !hungerPreview.value()) return;
		FoodProperties food = heldFood(player);
		if (food == null) return;
		int now = player.getFoodData().getFoodLevel();
		int after = Math.min(20, now + food.nutrition());
		float alpha = pulse();
		for (int slot = now / 2; slot * 2 < after; slot++) {
			int x = right - slot * 8 - 9;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, slot * 2 + 1 < after ? FOOD_FULL : FOOD_HALF, x, y, 9, 9, alpha);
		}
	}

	/** Over the hearts: the health natural regeneration would give back after eating the held food. */
	public void renderHealthPreview(GuiGraphics g, Player player, int left, int bottom, int rowStep, float maxHealth) {
		if (!isEnabled() || !healthPreview.value()) return;
		FoodProperties food = heldFood(player);
		if (food == null) return;
		FoodData data = player.getFoodData();
		int foodAfter = Math.min(20, data.getFoodLevel() + food.nutrition());
		float satAfter = Mth.clamp(data.getSaturationLevel() + food.saturation(), 0.0F, foodAfter);
		float health = player.getHealth();
		int target = Mth.ceil(Math.min(maxHealth, health + regen(maxHealth - health, foodAfter, satAfter)));
		float alpha = pulse();
		for (int slot = Mth.ceil(health) / 2; slot * 2 < target; slot++) {
			int x = left + slot % 10 * 8;
			int y = bottom - slot / 10 * rowStep;
			g.blitSprite(RenderPipelines.GUI_TEXTURED, slot * 2 + 1 < target ? HEART_FULL : HEART_HALF, x, y, 9, 9, alpha);
		}
	}

	/**
	 * Health natural regeneration gives back from this food state, mirroring FoodData.tick with no exhaustion
	 * from moving (the client cannot know it). Assumes the naturalRegeneration game rule is on.
	 */
	static float regen(float missing, int food, float sat) {
		float healed = 0;
		float exhaustion = 0;
		for (int guard = 0; healed < missing && guard < 4000; guard++) {
			if (food >= 20 && sat > 0) {
				float f = Math.min(sat, 6.0F);
				healed += f / 6.0F;
				exhaustion += f;
			} else if (food >= 18) {
				healed += 1.0F;
				exhaustion += 6.0F;
			} else {
				break;
			}
			while (exhaustion > 4.0F) {
				exhaustion -= 4.0F;
				if (sat > 0) sat = Math.max(sat - 1.0F, 0.0F);
				else food = Math.max(food - 1, 0);
			}
		}
		return Math.min(healed, missing);
	}
}
