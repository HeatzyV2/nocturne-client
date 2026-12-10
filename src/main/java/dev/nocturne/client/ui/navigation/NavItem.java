package dev.nocturne.client.ui.navigation;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Sidebar entry. The active entry gets a soft accent fill and a short accent marker. */
public final class NavItem extends Widget {
	private final Nav nav;
	private final BooleanSupplier active;
	private final Consumer<Nav> select;
	private final Anim activeAnim = new Anim(0, 16);
	private String badge;
	private int badgeColor = Theme.WARNING;

	public NavItem(Nav nav, BooleanSupplier active, Consumer<Nav> select) {
		this.nav = nav;
		this.active = active;
		this.select = select;
	}

	public void setBadge(String badge) {
		setBadge(badge, Theme.WARNING);
	}

	public void setBadge(String badge, int color) {
		this.badge = badge;
		this.badgeColor = color;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		float a = activeAnim.update(active.getAsBoolean());
		if (hv > 0 && a < 1) Render2D.roundRect(g, x, y, w, h, 7, Colors.withAlpha(0xFFFFFFFF, 0.05f * hv * (1 - a)));
		// Selection: accent light fading to the right, a lit rim and a glowing marker on the left edge.
		if (a > 0) {
			int accent = Theme.accent();
			Render2D.roundRect(g, x, y, w, h, 7, Colors.withAlpha(accent, 0.10f * a));
			Render2D.gradientH(g, x + 3, y + 1, w * 0.6f, h - 2, Colors.withAlpha(accent, 0.16f * a), 0);
			Render2D.roundOutline(g, x, y, w, h, 7, Colors.withAlpha(accent, 0.28f * a));
			float mh = (h - 10) * a;
			Render2D.glow(g, x + 1.5f, y + h / 2f, 8, mh, Colors.withAlpha(accent, 0.5f * a));
			Render2D.roundRect(g, x, y + (h - mh) / 2f, 2.5f, mh, 1.25f, accent);
		}
		int iconColor = Colors.mix(Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv), Theme.accent(), a);
		int textColor = Colors.mix(Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv), Theme.TEXT_PRIMARY, a);
		Text.icon(g, nav.icon, FontRole.ICONS, x + 15, y + h / 2f, iconColor);
		Text.drawMiddle(g, Lang.t(nav.translationKey()), FontRole.MEDIUM, x + 30, y, h, textColor);
		if (badge != null) {
			float bw = Text.width(badge, FontRole.SMALL) + 8;
			Render2D.roundRect(g, x + w - bw - 8, y + (h - 11) / 2f, bw, 11, 5.5f, Colors.withAlpha(badgeColor, 0.16f));
			Text.drawMiddle(g, badge, FontRole.SMALL, x + w - bw - 4, y + (h - 11) / 2f, 11, badgeColor);
		}
		if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		activate();
		return true;
	}

	@Override
	public void activate() {
		UiSounds.click();
		select.accept(nav);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (focused && (event.isConfirmation() || event.key() == 32)) {
			activate();
			return true;
		}
		return false;
	}
}
