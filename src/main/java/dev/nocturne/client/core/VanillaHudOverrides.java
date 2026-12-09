package dev.nocturne.client.core;

import dev.nocturne.client.module.ModuleManager;
import dev.nocturne.client.module.combat.AttackIndicatorModule;
import dev.nocturne.client.module.combat.CrosshairModule;
import dev.nocturne.client.module.visual.PotionHudModule;
import dev.nocturne.client.module.visual.ScoreboardModule;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.GameType;

/**
 * Wraps three vanilla HUD layers through Fabric's HUD registry. Each wrapper calls the original layer unchanged
 * whenever the corresponding Nocturne module is disabled, so vanilla behaviour is the default.
 */
final class VanillaHudOverrides {
	private static final Identifier CROSSHAIR = Identifier.withDefaultNamespace("hud/crosshair");
	private static final Identifier INDICATOR_FULL = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_full");
	private static final Identifier INDICATOR_BACKGROUND = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
	private static final Identifier INDICATOR_PROGRESS = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");

	private VanillaHudOverrides() {
	}

	static void install(Nocturne nocturne) {
		ModuleManager modules = nocturne.modules();
		CrosshairModule crosshair = modules.get(CrosshairModule.class);
		AttackIndicatorModule indicator = modules.get(AttackIndicatorModule.class);
		ScoreboardModule scoreboard = modules.get(ScoreboardModule.class);
		PotionHudModule potions = modules.get(PotionHudModule.class);

		HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (g, delta) -> {
			// The ported Nocturne 1.1 crosshair draws from the vanilla element: let it through when it is on.
			boolean ownCrosshair = crosshair.isEnabled() && !PortBridge.crosshair();
			if (!ownCrosshair && !indicator.isEnabled()) {
				original.render(g, delta);
				return;
			}
			Minecraft mc = Minecraft.getInstance();
			if (!mc.options.getCameraType().isFirstPerson() || mc.player == null) return;
			if (mc.gameMode.getPlayerMode() == GameType.SPECTATOR && mc.crosshairPickEntity == null) return;
			g.nextStratum();
			float cx = g.guiWidth() / 2f;
			float cy = g.guiHeight() / 2f;
			boolean onTarget = mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive();
			if (ownCrosshair) {
				crosshair.draw(g, cx, cy, onTarget);
			} else if (PortBridge.crosshair()) {
				original.render(g, delta);
			} else {
				g.blitSprite(RenderPipelines.CROSSHAIR, CROSSHAIR, (g.guiWidth() - 15) / 2, (g.guiHeight() - 15) / 2, 15, 15);
			}
			float strength = mc.player.getAttackStrengthScale(0.0F);
			if (indicator.isEnabled()) {
				indicator.draw(g, cx, cy, strength);
			} else if (mc.options.attackIndicator().get() == AttackIndicatorStatus.CROSSHAIR) {
				int x = g.guiWidth() / 2 - 8;
				int y = g.guiHeight() / 2 - 7 + 16;
				if (onTarget && strength >= 1.0F && mc.player.getCurrentItemAttackStrengthDelay() > 5.0F) {
					g.blitSprite(RenderPipelines.CROSSHAIR, INDICATOR_FULL, x, y, 16, 16);
				} else if (strength < 1.0F) {
					int progress = (int) (strength * 17.0F);
					g.blitSprite(RenderPipelines.CROSSHAIR, INDICATOR_BACKGROUND, x, y, 16, 4);
					g.blitSprite(RenderPipelines.CROSSHAIR, INDICATOR_PROGRESS, 16, 4, 0, 0, x, y, progress, 4);
				}
			}
		});

		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (g, delta) -> {
			if (scoreboard.isEnabled()) scoreboard.render(g, Minecraft.getInstance());
			else original.render(g, delta);
		});

		HudElementRegistry.replaceElement(VanillaHudElements.STATUS_EFFECTS, original -> (g, delta) -> {
			if (!(potions.isEnabled() && potions.hideVanilla.value())) original.render(g, delta);
		});
	}
}
