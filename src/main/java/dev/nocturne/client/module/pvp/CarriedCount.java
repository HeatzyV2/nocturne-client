package dev.nocturne.client.module.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;

/** How many of an item you carry, every slot and the off hand included. */
final class CarriedCount {
	private CarriedCount() {
	}

	static int of(Minecraft mc, Item item) {
		if (mc.player == null) return 0;
		var inventory = mc.player.getInventory();
		int total = 0;
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			var stack = inventory.getItem(i);
			if (stack.is(item)) total += stack.getCount();
		}
		return total;
	}
}
