package dev.nocturne.client.module.utility;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.util.List;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Durability as "412 / 1561" in tooltips and a warning when the item in hand is about to break. */
public final class DurabilityModule extends Module {
	private final BoolSetting tooltip = settings.bool("tooltip", true);
	private final BoolSetting warning = settings.bool("warning", true);
	private final NumberSetting threshold = settings.number("threshold", 10, 1, 50, 1).unit("%");
	private final BoolSetting sound = settings.bool("sound", true);
	/** Last item warned about, per hand, so each item warns once until it changes or is repaired. */
	private final Item[] warned = new Item[2];

	public DurabilityModule() {
		super("durability", ModuleCategory.UTILITY, Icons.ZAP, false);
		threshold.visibleWhen(warning::value);
		sound.visibleWhen(warning::value);
		ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
			// Advanced tooltips (F3+H) already show it for damaged items.
			if (!isEnabled() || !tooltip.value() || !stack.isDamageableItem() || type.isAdvanced() && stack.isDamaged()) return;
			addLine(stack, lines);
		});
	}

	@Override
	protected void onEnable() {
		warned[0] = warned[1] = null;
		on(TickEvent.class, e -> tick(e.client));
	}

	private static void addLine(ItemStack stack, List<Component> lines) {
		int max = stack.getMaxDamage();
		int left = max - stack.getDamageValue();
		ChatFormatting color = left * 4 <= max ? ChatFormatting.RED : left * 2 <= max ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
		lines.add(Math.min(1, lines.size()), Component.translatable("item.durability", left, max).withStyle(color));
	}

	private void tick(Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || !warning.value()) return;
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			int i = hand.ordinal();
			if (!stack.isDamageableItem() || !lowOn(stack)) {
				warned[i] = null;
				continue;
			}
			if (warned[i] == stack.getItem()) continue;
			warned[i] = stack.getItem();
			int left = stack.getMaxDamage() - stack.getDamageValue();
			player.displayClientMessage(Component.translatable("nocturne.durability.low", stack.getHoverName(), left)
					.withStyle(ChatFormatting.RED), true);
			if (sound.value()) player.playSound(SoundEvents.ITEM_BREAK.value(), 0.6F, 1.6F);
		}
	}

	private boolean lowOn(ItemStack stack) {
		int max = stack.getMaxDamage();
		return max > 0 && (max - stack.getDamageValue()) * 100 <= max * threshold.intValue();
	}
}
