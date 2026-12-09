package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.TextHudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Counts consecutive hits that the client can observe, using only information the client already has:
 * <ol>
 *   <li>the local player attacks an entity (client-side attack callback),</li>
 *   <li>within {@value #CONFIRM_WINDOW_MS} ms, that entity starts its hurt animation (its {@code hurtTime} jumps up,
 *   which happens when the server confirms damage).</li>
 * </ol>
 * The combo resets when the player is hurt, or when no confirmed hit happens for the configured timeout.
 */
public final class ComboModule extends TextHudModule {
	static final long CONFIRM_WINDOW_MS = 600;

	private final NumberSetting timeout = settings.number("timeout", 3, 1, 10, 0.5).unit(" s");
	private final BoolSetting showZero = settings.bool("show_zero", false);

	private final ComboLogic logic = new ComboLogic(CONFIRM_WINDOW_MS);
	private int pendingTarget = -1;
	private int lastTargetHurt;
	private int lastPlayerHurt;

	public ComboModule() {
		super("combo", ModuleCategory.COMBAT, Icons.FLAME, false, HudAnchor.TOP_LEFT, 4, 18);
	}

	@Override
	protected void onEnable() {
		on(AttackEvent.class, e -> {
			if (!(e.target() instanceof LivingEntity living)) return;
			pendingTarget = e.target().getId();
			lastTargetHurt = living.hurtTime;
			logic.onAttack(e.timeMillis());
		});
		on(WorldChangeEvent.class, e -> logic.reset());
	}

	@Override
	protected void onDisable() {
		logic.reset();
	}

	@Override
	protected String computeValue(Minecraft mc) {
		long now = System.currentTimeMillis();
		if (mc.player != null && mc.level != null) {
			int playerHurt = mc.player.hurtTime;
			if (playerHurt > lastPlayerHurt) logic.onPlayerHurt();
			lastPlayerHurt = playerHurt;
			if (pendingTarget >= 0) {
				Entity target = mc.level.getEntity(pendingTarget);
				if (target instanceof LivingEntity living) {
					int hurt = living.hurtTime;
					if (hurt > lastTargetHurt) logic.onTargetHurt(now);
					lastTargetHurt = hurt;
				}
			}
		}
		logic.expire(now, (long) (timeout.value() * 1000));
		return Integer.toString(logic.combo());
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return showZero.value() || logic.combo() > 0;
	}

	@Override
	protected String previewValue() {
		return "3";
	}
}
