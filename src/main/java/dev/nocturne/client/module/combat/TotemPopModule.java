package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Counts the totems each player pops (the totem animation the server sends to everyone nearby). Shows the count of
 * the player you are fighting, and can notify every pop. Counts reset when a player dies or you change world.
 */
public final class TotemPopModule extends TextHudModule {
	private static TotemPopModule instance;

	private final BoolSetting notify = settings.bool("notify", true);
	private final BoolSetting notifySelf = settings.bool("notify_self", false);
	private final Map<Integer, Integer> pops = new HashMap<>();
	private boolean active;

	public TotemPopModule() {
		super("totem_pops", ModuleCategory.COMBAT, Icons.SHIELD, false, HudAnchor.TOP_LEFT, 4, 46);
		instance = this;
		notifySelf.visibleWhen(notify::value);
	}

	/** Called by ClientPacketListenerMixin for entity event 35 (totem used). */
	public static void onTotem(Entity entity) {
		TotemPopModule m = instance;
		if (m == null || !m.isEnabled() || !(entity instanceof Player player)) return;
		int count = m.pops.merge(player.getId(), 1, Integer::sum);
		Minecraft mc = Minecraft.getInstance();
		boolean self = player == mc.player;
		if (m.notify.value() && (!self || m.notifySelf.value())) {
			Nocturne nocturne = Nocturne.get();
			if (nocturne != null) {
				nocturne.notifications().push(Lang.t("nocturne.module.totem_pops"),
						Lang.t("nocturne.totem_pops.popped", player.getName().getString(), count), Icons.SHIELD, Theme.WARNING);
			}
		}
	}

	@Override
	protected void onEnable() {
		on(WorldChangeEvent.class, e -> pops.clear());
		on(TickEvent.class, e -> {
			Minecraft mc = e.client;
			if (mc == null || mc.level == null || pops.isEmpty()) return;
			pops.keySet().removeIf(id -> {
				Entity entity = mc.level.getEntity(id);
				return entity instanceof LivingEntity living && living.isDeadOrDying();
			});
		});
	}

	@Override
	protected void onDisable() {
		pops.clear();
	}

	@Override
	protected String computeValue(Minecraft mc) {
		LivingEntity target = CombatTracker.get().target(mc);
		Integer count = target == null ? null : pops.get(target.getId());
		active = count != null && count > 0;
		return active ? Integer.toString(count) : "";
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return active;
	}

	@Override
	protected String previewValue() {
		active = true;
		return "2";
	}
}
