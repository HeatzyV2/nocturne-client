package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

/** Warns once when a worn armour piece (or the held item) drops below a durability threshold. */
public final class ArmorWarningModule extends Module {
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};

	private final NumberSetting threshold = settings.number("threshold", 15, 5, 50, 1).unit(" %");
	private final BoolSetting held = settings.bool("held_item", false);
	private final BoolSetting sound = settings.bool("sound", true);
	private final boolean[] warned = new boolean[SLOTS.length];

	public ArmorWarningModule() {
		super("armor_warning", ModuleCategory.COMBAT, Icons.ALERT, false);
	}

	@Override
	protected void onEnable() {
		java.util.Arrays.fill(warned, false);
		on(TickEvent.class, e -> tick(e.client));
		on(WorldChangeEvent.class, e -> java.util.Arrays.fill(warned, false));
	}

	private void tick(Minecraft mc) {
		if (mc == null || mc.player == null) return;
		for (int i = 0; i < SLOTS.length; i++) {
			if (SLOTS[i] == EquipmentSlot.MAINHAND && !held.value()) continue;
			ItemStack stack = mc.player.getItemBySlot(SLOTS[i]);
			if (stack.isEmpty() || !stack.isDamageableItem() || stack.getMaxDamage() <= 0) {
				warned[i] = false;
				continue;
			}
			float left = 1 - stack.getDamageValue() / (float) stack.getMaxDamage();
			boolean low = left * 100 <= threshold.value();
			if (low && !warned[i]) {
				warned[i] = true;
				Nocturne nocturne = Nocturne.get();
				if (nocturne != null) {
					nocturne.notifications().push(Lang.t("nocturne.module.armor_warning"),
							Lang.t("nocturne.armor_warning.low", stack.getHoverName().getString(), Math.round(left * 100)), Icons.ALERT, Theme.DANGER);
				}
				if (sound.value()) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.ANVIL_LAND, 1.6f, 0.4f));
			} else if (!low) {
				warned[i] = false;
			}
		}
	}
}
