package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.fx.Ease;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.ColorSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** Kill title: an animated "You killed X" when the entity you are fighting dies. */
public final class KillTitleModule extends HudModule {
	private static final long SHOW_MS = 3000;

	private final ColorSetting color = settings.color("color", 0xFFFF4F64, false);
	private final BoolSetting playersOnly = settings.bool("players_only", false);

	private String name = "Steve";
	private long killAt;
	private int lastKilled = -1;

	public KillTitleModule() {
		super("kill_title", ModuleCategory.COMBAT, Icons.SWORDS, false, HudAnchor.CENTER, 0, -70);
		hud.background.set(false);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> tick(e.client));
	}

	private void tick(Minecraft mc) {
		LivingEntity target = CombatTracker.get().target(mc);
		if (target == null || !target.isDeadOrDying() || target.getId() == lastKilled) return;
		if (System.currentTimeMillis() - CombatTracker.get().lastAttack() > 3000) return;
		lastKilled = target.getId();
		if (!playersOnly.value() || target instanceof Player) show(target.getName().getString());
	}

	/** Also used by the self-test. */
	public void show(String victim) {
		name = victim;
		killAt = System.currentTimeMillis();
	}

	@Override
	public void update(Minecraft mc) {
	}

	@Override
	public void preview() {
		if (System.currentTimeMillis() - killAt > SHOW_MS + 200) show("Steve");
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return System.currentTimeMillis() - killAt < SHOW_MS;
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return ctx.width(Lang.t("nocturne.kill_title.text")) + 4 + ctx.width(name) + 24;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return ctx.capHeight() + 6;
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float w, float h) {
		float t = System.currentTimeMillis() - killAt;
		float in = Ease.backOut(t / 420), out = Ease.clamp01((SHOW_MS - t) / 450), alpha = Ease.clamp01(t / 150) * out;
		if (alpha <= 0.01f) return;
		int red = color.argb();
		float scale = (1 + 0.25f * (1 - Ease.ease(t / 260))) * (0.6f + 0.4f * in);
		g.pose().pushMatrix();
		g.pose().translate(x + w / 2, y + h / 2 - 16 * (1 - in) - 8 * (1 - out));
		g.pose().scale(scale, scale);
		g.pose().translate(-w / 2, -h / 2);
		float wave = Ease.ease(t / 500);
		if (wave < 1) Render2D.roundRect(g, -14 * wave, -6 * wave, w + 28 * wave, h + 12 * wave, 9, Colors.withAlpha(red, 0.38f * (1 - wave)));
		Render2D.gradientH(g, 0, 0, w * 0.5f, h, Colors.withAlpha(red, 0.25f * alpha), Colors.withAlpha(red, 0));
		float line = w * Ease.ease((t - 80) / 380);
		Render2D.roundRect(g, (w - line) / 2, h - 1, line, 2, 1, Colors.withAlpha(red, alpha));
		float ty = (h - ctx.capHeight()) / 2;
		Text.icon(g, Icons.SWORDS, FontRole.ICONS_SMALL, 9, h / 2, Colors.withAlpha(red, alpha));
		String text = Lang.t("nocturne.kill_title.text");
		ctx.text(text, 18, ty, Colors.fade(ctx.textColor(), alpha));
		int shown = Math.clamp((int) ((t - 120) / 35), 0, name.length());
		ctx.text(name.substring(0, shown), 22 + ctx.width(text), ty, Colors.withAlpha(red, alpha));
		float burst = Ease.clamp01(t / 700);
		for (int i = 0; i < 10 && burst < 1; i++) {
			double a = i * Math.PI * 2 / 10 + 0.3;
			float r = 8 + 40 * Ease.ease(burst);
			Render2D.circle(g, w / 2 + (float) Math.cos(a) * r * 1.8f, h / 2 + (float) Math.sin(a) * r * 0.6f, 1.3f * (1 - burst) + 0.3f,
					Colors.withAlpha(i % 2 == 0 ? red : 0xFFFFE0A0, 0.8f * (1 - burst)));
		}
		g.pose().popMatrix();
	}
}
