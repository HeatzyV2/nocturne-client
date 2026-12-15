package dev.nocturne.client.module.utility;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.KeySetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.MerchantScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Easy Villager: a details panel, highlights, search and Quick Trade on the vanilla merchant screen. Everything is
 * read from the offers the server sent to that screen, and Quick Trade only does what a player's clicks do: pick the
 * trade (vanilla's own button action) and shift-click the result slot.
 */
public final class EasyVillagerModule extends Module {
	public enum PanelSide { RIGHT, LEFT }

	private static final int RESULT_SLOT = 2;
	private static final int BUTTONS = 7;
	private static final int BUTTON_X = 5, BUTTON_Y = 18, BUTTON_W = 88, BUTTON_H = 20;
	private static final int PANEL_W = 138, LINE = 11, PAD = 7;
	/** Ticks the key must be held before repeating starts, so one press makes exactly one trade. */
	private static final int REPEAT_AFTER = 8;

	private final BoolSetting tradeHelper = settings.bool("trade_helper", true);
	private final BoolSetting extraInfo = settings.bool("extra_info", true);
	private final EnumSetting<PanelSide> panelSide = settings.choice("panel_side", PanelSide.RIGHT);
	private final BoolSetting highlights = settings.bool("highlights", true);
	private final BoolSetting smartTrade = settings.bool("smart_trade", true);
	private final BoolSetting search = settings.bool("search", true);
	private final BoolSetting quickTrade = settings.bool("quick_trade", true);
	private final KeySetting quickTradeKey = settings.key("quick_trade_key", Bind.key(GLFW.GLFW_KEY_R), KeySetting.Mode.HOLD);
	private final BoolSetting repeat = settings.bool("quick_trade_repeat", true);
	private final NumberSetting repeatDelay = settings.number("repeat_delay", 4, 2, 20, 1);

	/** Kept between villagers for the whole game session. */
	private String query = "";

	public EasyVillagerModule() {
		super("easy_villager", ModuleCategory.UTILITY, Icons.TAG, true);
		extraInfo.visibleWhen(tradeHelper::value);
		panelSide.visibleWhen(() -> tradeHelper.value() || smartTrade.value());
		quickTradeKey.visibleWhen(quickTrade::value);
		repeat.visibleWhen(quickTrade::value);
		repeatDelay.visibleWhen(() -> quickTrade.value() && repeat.value());
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof MerchantScreen merchant) attach(client, merchant);
		});
	}

	/** Per-screen state: dropped with the screen, so a new villager starts clean. */
	private static final class Session {
		EditBox box;
		/** Ticks the Quick Trade key has been held, -1 when released. */
		int held = -1;
		/** Set when the key was already down as the screen opened, or a trade could not be made: wait for release. */
		boolean waitRelease;
		final Map<MerchantOffer, String> searchText = new IdentityHashMap<>();
	}

	private void attach(Minecraft mc, MerchantScreen screen) {
		Session session = new Session();
		session.waitRelease = isDown(mc, quickTradeKey.bind());
		MerchantScreenAccess access = (MerchantScreenAccess) screen;
		if (isEnabled() && search.value()) {
			int top = Math.max(2, access.nocturne$top() - 17);
			EditBox box = new EditBox(mc.font, access.nocturne$left() + 8, top + 3, 90, 10, Component.translatable("nocturne.easy_villager.search"));
			box.setBordered(false);
			box.setMaxLength(48);
			box.setTextColor(Theme.TEXT_PRIMARY);
			box.setHint(Component.translatable("nocturne.easy_villager.search_hint"));
			box.setValue(query);
			box.setResponder(value -> query = value);
			Screens.getButtons(screen).add(box);
			session.box = box;
		}
		ScreenEvents.afterBackground(screen).register((s, g, mouseX, mouseY, delta) -> {
			if (isEnabled() && session.box != null) drawSearchField(g, screen, session);
		});
		ScreenEvents.afterRender(screen).register((s, g, mouseX, mouseY, delta) -> {
			if (isEnabled()) render(g, screen, session, mouseX, mouseY);
		});
		ScreenEvents.afterTick(screen).register(s -> tickQuickTrade(mc, screen, session));
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
			if (!isEnabled()) return true;
			if (session.box != null && session.box.isFocused()) {
				// Typing in the search must not close the screen (E) or swap hotbar items (1-9).
				if (event.key() == GLFW.GLFW_KEY_ESCAPE) return true;
				session.box.keyPressed(event);
				return false;
			}
			Bind bind = quickTradeKey.bind();
			return !(quickTrade.value() && bind.device() == Bind.Device.KEYBOARD && bind.code() == event.key());
		});
	}

	// ---------------------------------------------------------------- Quick Trade

	private void tickQuickTrade(Minecraft mc, MerchantScreen screen, Session session) {
		boolean typing = session.box != null && session.box.isFocused();
		boolean down = isEnabled() && quickTrade.value() && !typing && mc.screen == screen && isDown(mc, quickTradeKey.bind());
		if (!down) {
			session.held = -1;
			session.waitRelease = false;
			return;
		}
		if (session.waitRelease) return;
		session.held++;
		boolean due = session.held == 0 || repeat.value() && session.held >= REPEAT_AFTER
				&& (session.held - REPEAT_AFTER) % Math.max(1, (int) repeatDelay.value()) == 0;
		if (due && !trade(mc, screen)) session.waitRelease = true;
	}

	/** One trade action: pick the selected trade like its button does, then shift-click the result. */
	private static boolean trade(Minecraft mc, MerchantScreen screen) {
		if (mc.player == null || mc.gameMode == null) return false;
		MerchantMenu menu = screen.getMenu();
		MerchantOffer offer = selected(screen);
		if (offer == null || offer.isOutOfStock() || !menu.getCarried().isEmpty() || maxTrades(menu, offer) <= 0) return false;
		((MerchantScreenAccess) screen).nocturne$selectOffer();
		if (!menu.getSlot(RESULT_SLOT).hasItem()) return false;
		mc.gameMode.handleInventoryMouseClick(menu.containerId, RESULT_SLOT, 0, ClickType.QUICK_MOVE, mc.player);
		return true;
	}

	private static boolean isDown(Minecraft mc, Bind bind) {
		if (!bind.isBound()) return false;
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.isKeyDown(mc.getWindow(), bind.code());
			case MOUSE -> GLFW.glfwGetMouseButton(mc.getWindow().handle(), bind.code()) == GLFW.GLFW_PRESS;
			case NONE -> false;
		};
	}

	// ---------------------------------------------------------------- data

	private static MerchantOffer selected(MerchantScreen screen) {
		return offer(screen, ((MerchantScreenAccess) screen).nocturne$selectedOffer());
	}

	private static MerchantOffer offer(MerchantScreen screen, int index) {
		MerchantOffers offers = screen.getMenu().getOffers();
		return index >= 0 && index < offers.size() ? offers.get(index) : null;
	}

	/** Items matching the cost in the payment slots and the player's inventory (the menu's slots, result excluded). */
	private static int have(MerchantMenu menu, ItemCost cost) {
		int count = 0;
		for (int i = 0; i < menu.slots.size(); i++) {
			if (i == RESULT_SLOT) continue;
			ItemStack stack = menu.getSlot(i).getItem();
			if (!stack.isEmpty() && cost.test(stack)) count += stack.getCount();
		}
		return count;
	}

	private static int maxTrades(MerchantMenu menu, MerchantOffer offer) {
		int costB = offer.getItemCostB().map(ItemCost::count).orElse(0);
		int haveB = offer.getItemCostB().map(cost -> have(menu, cost)).orElse(0);
		return TradeLogic.maxTrades(offer.getMaxUses() - offer.getUses(), have(menu, offer.getItemCostA()),
				offer.getCostA().getCount(), haveB, costB);
	}

	private static ItemEnchantments enchantments(ItemStack stack) {
		ItemEnchantments stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
		return stored != null && !stored.isEmpty() ? stored : stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
	}

	private static List<String> enchantmentNames(ItemStack stack) {
		List<String> names = new ArrayList<>();
		for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments(stack).entrySet()) {
			names.add(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString());
		}
		return names;
	}

	private String searchText(MerchantScreen screen, Session session, MerchantOffer offer) {
		return session.searchText.computeIfAbsent(offer, o -> {
			StringBuilder text = new StringBuilder(screen.getTitle().getString());
			for (ItemStack stack : new ItemStack[] {o.getResult(), o.getCostA(), o.getCostB()}) {
				if (stack.isEmpty()) continue;
				text.append(' ').append(stack.getHoverName().getString());
				for (Object2IntMap.Entry<Holder<Enchantment>> entry : enchantments(stack).entrySet()) {
					text.append(' ').append(Enchantment.getFullname(entry.getKey(), entry.getIntValue()).getString())
							.append(' ').append(entry.getIntValue());
				}
			}
			return text.toString();
		});
	}

	private boolean searching(Session session) {
		return search.value() && session.box != null && !TradeLogic.isBlank(query);
	}

	// ---------------------------------------------------------------- rendering

	private void drawSearchField(GuiGraphics g, MerchantScreen screen, Session session) {
		EditBox box = session.box;
		int border = box.isFocused() ? Theme.LAVENDER : Theme.BORDER;
		Render2D.roundRectBordered(g, box.getX() - 5, box.getY() - 3, 99, 16, 5, Colors.withAlpha(Theme.SURFACE, 0.92f), border, 1);
		if (!searching(session)) return;
		int matches = 0;
		for (MerchantOffer offer : screen.getMenu().getOffers()) {
			if (TradeLogic.matches(query, searchText(screen, session, offer))) matches++;
		}
		String label = matches == 0 ? Lang.t("nocturne.easy_villager.no_results") : Lang.t("nocturne.easy_villager.results", matches);
		Text.draw(g, label, FontRole.SMALL, box.getX() + 98, box.getY(), matches == 0 ? Theme.DANGER : Theme.TEXT_SECONDARY);
	}

	private void render(GuiGraphics g, MerchantScreen screen, Session session, int mouseX, int mouseY) {
		MerchantScreenAccess access = (MerchantScreenAccess) screen;
		MerchantOffers offers = screen.getMenu().getOffers();
		int left = access.nocturne$left(), top = access.nocturne$top();
		int hovered = -1;
		boolean searching = searching(session);
		int selected = access.nocturne$selectedOffer();
		for (int i = 0; i < BUTTONS && access.nocturne$scrollOff() + i < offers.size(); i++) {
			int index = access.nocturne$scrollOff() + i;
			MerchantOffer offer = offers.get(index);
			int x = left + BUTTON_X, y = top + BUTTON_Y + i * BUTTON_H;
			if (mouseX >= x && mouseX < x + BUTTON_W && mouseY >= y && mouseY < y + BUTTON_H) hovered = index;
			if (searching) {
				if (TradeLogic.matches(query, searchText(screen, session, offer))) {
					Render2D.roundOutline(g, x, y, BUTTON_W, BUTTON_H, 3, Theme.LAVENDER);
				} else {
					Render2D.rect(g, x, y, BUTTON_W, BUTTON_H, 0x99000000);
				}
			}
			if (!highlights.value()) continue;
			if (offer.isOutOfStock()) Render2D.roundRect(g, x, y, BUTTON_W, BUTTON_H, 3, Colors.withAlpha(Theme.DANGER, 0.22f));
			if (!enchantments(offer.getResult()).isEmpty()) Render2D.roundRect(g, x + 1, y + 3, 2, BUTTON_H - 6, 1, Theme.LAVENDER);
			if (index == selected) Render2D.roundOutline(g, x - 1, y - 1, BUTTON_W + 2, BUTTON_H + 2, 4, Theme.PRIMARY);
		}
		if (!tradeHelper.value() && !smartTrade.value()) return;
		MerchantOffer shown = offer(screen, hovered >= 0 ? hovered : selected);
		drawPanel(g, screen, shown, left, top);
	}

	private void drawPanel(GuiGraphics g, MerchantScreen screen, MerchantOffer offer, int left, int top) {
		List<Line> lines = new ArrayList<>();
		if (offer == null) {
			lines.add(new Line(Lang.t("nocturne.easy_villager.pick_trade"), FontRole.BODY, Theme.TEXT_SECONDARY));
		} else {
			describe(screen.getMenu(), offer, lines);
		}
		List<Line> wrapped = new ArrayList<>();
		for (Line line : lines) {
			for (String part : Text.wrap(line.text, line.role, PANEL_W - PAD * 2)) wrapped.add(new Line(part, line.role, line.color));
		}
		lines = wrapped;
		int height = PAD * 2 + 22 + lines.size() * LINE;
		int x = panelSide.value() == PanelSide.LEFT || left + 276 + 6 + PANEL_W > screen.width ? left - 6 - PANEL_W : left + 276 + 6;
		int y = top;
		Render2D.roundRectBordered(g, x, y, PANEL_W, height, 7, Colors.withAlpha(Theme.MIDNIGHT, 0.94f), Theme.BORDER, 1);
		Text.draw(g, Lang.t("nocturne.module.easy_villager"), FontRole.SEMIBOLD, x + PAD, y + PAD, Theme.LAVENDER);
		if (offer != null) {
			int iconY = y + PAD - 4;
			int ix = x + PANEL_W - PAD - 16;
			g.renderItem(offer.getResult(), ix, iconY);
			g.renderItemDecorations(screen.getFont(), offer.getResult(), ix, iconY);
		}
		Render2D.hline(g, x + PAD, y + PAD + 15, PANEL_W - PAD * 2, Theme.BORDER);
		int ly = y + PAD + 22;
		for (Line line : lines) {
			Text.draw(g, line.text, line.role, x + PAD, ly, line.color);
			ly += LINE;
		}
	}

	private record Line(String text, FontRole role, int color) {
	}

	private void describe(MerchantMenu menu, MerchantOffer offer, List<Line> lines) {
		ItemStack result = offer.getResult(), costA = offer.getCostA(), costB = offer.getCostB();
		int stockLeft = Math.max(0, offer.getMaxUses() - offer.getUses());
		if (tradeHelper.value()) {
			lines.add(new Line(amount(result), FontRole.MEDIUM, Theme.TEXT_PRIMARY));
			if (extraInfo.value()) {
				for (String name : enchantmentNames(result)) lines.add(new Line(name, FontRole.BODY, Theme.LAVENDER));
			}
			lines.add(offer.isOutOfStock()
					? new Line(Lang.t("nocturne.easy_villager.sold_out"), FontRole.BODY, Theme.DANGER)
					: new Line(Lang.t("nocturne.easy_villager.available"), FontRole.BODY, Theme.SUCCESS));
			lines.add(new Line(Lang.t("nocturne.easy_villager.price", amount(costA)), FontRole.BODY, Theme.TEXT_PRIMARY));
			if (!costB.isEmpty()) lines.add(new Line("+ " + amount(costB), FontRole.BODY, Theme.TEXT_PRIMARY));
			if (extraInfo.value()) {
				int change = costA.getCount() - offer.getBaseCostA().getCount();
				if (change < 0) lines.add(new Line(Lang.t("nocturne.easy_villager.discount", -change), FontRole.BODY, Theme.SUCCESS));
				if (change > 0) lines.add(new Line(Lang.t("nocturne.easy_villager.markup", change), FontRole.BODY, Theme.WARNING));
			}
			lines.add(new Line(Lang.t("nocturne.easy_villager.stock", stockLeft, offer.getMaxUses()), FontRole.BODY, Theme.TEXT_SECONDARY));
		}
		if (smartTrade.value()) {
			int trades = maxTrades(menu, offer);
			if (result.getCount() > 1) {
				String unit = String.format(Locale.ROOT, "%.2f", costA.getCount() / (double) result.getCount());
				lines.add(new Line(Lang.t("nocturne.easy_villager.unit_price", unit, costA.getHoverName().getString()), FontRole.BODY, Theme.TEXT_SECONDARY));
			}
			lines.add(new Line(Lang.t("nocturne.easy_villager.possible", trades), FontRole.MEDIUM, trades > 0 ? Theme.TEXT_PRIMARY : Theme.DANGER));
			if (trades > 0) {
				String cost = amount(costA, trades) + (costB.isEmpty() ? "" : " + " + amount(costB, trades));
				lines.add(new Line(Lang.t("nocturne.easy_villager.total_cost", cost), FontRole.BODY, Theme.TEXT_SECONDARY));
				lines.add(new Line(Lang.t("nocturne.easy_villager.total_result", amount(result, trades)), FontRole.BODY, Theme.TEXT_SECONDARY));
				lines.add(new Line(Lang.t("nocturne.easy_villager.estimate"), FontRole.SMALL, Theme.TEXT_MUTED));
			}
		}
	}

	private static String amount(ItemStack stack) {
		return amount(stack, 1);
	}

	private static String amount(ItemStack stack, int times) {
		return stack.getCount() * times + " × " + stack.getHoverName().getString();
	}
}
