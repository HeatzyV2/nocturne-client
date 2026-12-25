package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.fx.SpriteParticle;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.theme.Colors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Broken shield effect: a burst, a message and a red shield while the shield you broke is disabled. */
public final class ShieldBreakModule extends Module {
	/** How long vanilla disables a shield hit by an axe. */
	private static final long DISABLED_MS = 5000;
	private static final long MESSAGE_MS = 1200;

	private final ColorSetting color = settings.color("color", 0xFFFF4040, false);
	private final BoolSetting message = settings.bool("message", true);
	private final BoolSetting tint = settings.bool("tint", true);

	private long brokenAt;
	private int brokenId = -1;

	public ShieldBreakModule() {
		super("shield_break", ModuleCategory.COMBAT, Icons.SHIELD, false);
		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, "shield_break"), (g, delta) -> render(g));
	}

	/** The shield-break sound was heard: is it the player you just hit? */
	public void onBreakSound(double x, double y, double z) {
		if (!isEnabled()) return;
		LivingEntity target = CombatTracker.get().target(Minecraft.getInstance());
		if (target instanceof Player && System.currentTimeMillis() - CombatTracker.get().lastAttack() < 1500 && target.distanceToSqr(x, y, z) < 9) {
			broken(target);
		}
	}

	/** Also used by the self-test. */
	public void broken(LivingEntity target) {
		brokenAt = System.currentTimeMillis();
		brokenId = target.getId();
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || dev.nocturne.client.core.PerformanceMode.active()) return;
		RandomSource random = mc.level.random;
		int c = color.argb();
		for (int i = 0; i < 40; i++) {
			double angle = random.nextDouble() * Math.PI * 2, speed = 0.12 + random.nextDouble() * 0.18;
			SpriteParticle p = new SpriteParticle(mc.level, target.getX(), target.getY() + 1, target.getZ(), "glow", 1, 14 + random.nextInt(10),
					Colors.r(c) / 255f, Colors.g(c) / 255f, Colors.b(c) / 255f);
			p.setSize(0.06f + random.nextFloat() * 0.06f);
			p.setVel(Math.cos(angle) * speed, (random.nextDouble() - 0.3) * 0.24, Math.sin(angle) * speed);
			p.drag = 0.86;
			p.gravityAcc = 0.01;
			mc.particleEngine.add(p);
		}
	}

	/** Whether this held item is a disabled shield to draw in red. */
	public boolean tints(int entityId, ItemStack held) {
		return isEnabled() && tint.value() && entityId == brokenId && held.is(Items.SHIELD) && System.currentTimeMillis() - brokenAt < DISABLED_MS;
	}

	private void render(GuiGraphics g) {
		long t = System.currentTimeMillis() - brokenAt;
		if (!isEnabled() || !message.value() || t >= MESSAGE_MS || Minecraft.getInstance().options.hideGui) return;
		float scale = 1.2f * (1 + 0.5f * (1 - Ease.elastic(t / 600f)));
		float shake = (float) Math.sin(t * 0.08) * 3 * Math.max(0, 1 - t / 400f);
		TrainingDummyModule.label(g, Lang.t("nocturne.shield_break.text"), g.guiWidth() / 2f + shake, g.guiHeight() * 0.58f, scale,
				Colors.withAlpha(color.argb(), 1 - t / (float) MESSAGE_MS));
	}
}
