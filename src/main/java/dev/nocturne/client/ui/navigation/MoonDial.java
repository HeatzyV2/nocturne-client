package dev.nocturne.client.ui.navigation;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.rendering.Stars;
import dev.nocturne.client.ui.screen.NocturneScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Navigation of the Nocturne menu: one night after the other along the moon's path. The page on screen is the full
 * moon; the others wax towards it and wane after it, so every phase shifts when the page changes.
 */
public final class MoonDial {
	/** Room the dial takes at the bottom of the screen. */
	public static final float HEIGHT = 70;
	private static final int COUNT = Nav.values().length;

	private final NocturneScreen screen;
	private final Supplier<Nav> current;
	private final Consumer<Nav> select;
	private final List<Moon> moons = new ArrayList<>();
	private final Anim position = new Anim(-1, 7);
	private float left, base, step;

	/** {@code current} gives null while no page is selected (search results): every moon is then a thin crescent. */
	public MoonDial(NocturneScreen screen, Supplier<Nav> current, Consumer<Nav> select) {
		this.screen = screen;
		this.current = current;
		this.select = select;
		for (Nav nav : Nav.values()) moons.add(new Moon(nav));
	}

	public void render(GuiGraphics g, float w, float h, float open) {
		step = Math.min(64, (w - 40) / COUNT);
		left = w / 2 - step * (COUNT - 1) / 2;
		base = h - 46 + (1 - open) * 24;
		Nav nav = current.get();
		if (nav != null) {
			if (position.get() < 0) position.snap(nav.ordinal());
			position.update(nav.ordinal());
		}
		// The path itself: short segments following the arc.
		for (int i = 0; i < COUNT - 1; i++) {
			Stars.link(g, x(i), y(i), x(i + 1), y(i + 1), 0.9f, Colors.withAlpha(Theme.accent2(), 0.30f));
		}
		for (Moon moon : moons) screen.draw(g, moon);
	}

	private float x(float i) {
		return left + i * step;
	}

	/** The moon's path: highest in the middle. */
	private float y(float i) {
		float u = (i - (COUNT - 1) / 2f) / (COUNT / 2f);
		return base + 9 * u * u;
	}

	public boolean contains(double mx, double my) {
		return my > base - 24;
	}

	/** The next or the previous page (mouse wheel). */
	public void turn(int steps) {
		Nav nav = current.get();
		if (nav == null) return;
		int target = Math.max(0, Math.min(COUNT - 1, nav.ordinal() + steps));
		if (target != nav.ordinal()) select.accept(Nav.values()[target]);
	}

	/** The middle of a moon (self-test). */
	public float[] centre(Nav nav) {
		return new float[]{x(nav.ordinal()), y(nav.ordinal())};
	}

	private final class Moon extends Widget {
		private final Nav nav;
		private final Anim chosen = new Anim(0, 9);

		Moon(Nav nav) {
			this.nav = nav;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			int i = nav.ordinal();
			float cx = x(i), cy = y(i);
			bounds(cx - step / 2, cy - 18, step, 42);
			float hv = hoverAmount(mx, my), on = chosen.update(current.get() == nav);
			float away = i - position.get();
			float lit = current.get() == null ? 0.1f : 1f / (1f + 0.55f * away * away);
			lit = Math.max(Math.max(0.08f, lit), 0.8f * hv);
			float r = Math.min(13, step * 0.24f) * (1 + 0.32f * on + 0.10f * hv);
			cy -= 3 * on;
			if (on > 0) Render2D.glow(g, cx, cy, r * 3.4f, Colors.withAlpha(Theme.accent(), 0.38f * on));
			// Before the full moon the lit side faces right, after it left.
			NightScene.moon(g, cx, cy, r, lit, away <= 0 ? 2 * i : 2 * i + 1, 1);
			float bright = Math.max(0, Math.min(1, (lit - 0.55f) * 4));
			Render2D.circle(g, cx, cy, r, Colors.withAlpha(0xFF07070F, 0.40f * (1 - bright)));
			Text.icon(g, nav.icon, step > 52 ? FontRole.ICONS : FontRole.ICONS_SMALL, cx, cy, Colors.mix(0xFFFFFFFF, 0xFF141328, bright));
			int ink = Colors.mix(Theme.TEXT_SECONDARY, 0xFFFFFFFF, Math.max(hv, on));
			Text.drawCentered(g, Text.ellipsize(label(), FontRole.SMALL, step - 3), FontRole.SMALL, cx, y(i) + 21, ink);
			if (focused && current.get() != nav) Render2D.ring(g, cx, cy, r + 3, Render2D.pixel(g) * 2, Theme.accent());
			badge(g, cx + r * 0.8f, cy - r * 0.8f);
		}

		private String label() {
			return Lang.t(nav == Nav.RESOURCE_PACKS ? "nocturne.nav.resource_packs.short" : nav.translationKey());
		}

		private void badge(GuiGraphics g, float bx, float by) {
			int count = nav == Nav.KEYBINDS ? Nocturne.get().keybinds().recentConflictCount()
					: nav == Nav.CHAT ? dev.nocturne.client.online.ChatService.get().totalUnread() : 0;
			if (count <= 0) return;
			String text = count > 99 ? "99+" : Integer.toString(count);
			float bw = Math.max(11, Text.width(text, FontRole.SMALL) + 6);
			Render2D.roundRect(g, bx - bw / 2, by - 5.5f, bw, 11, 5.5f, nav == Nav.CHAT ? Theme.accent() : Theme.WARNING);
			Text.drawCentered(g, text, FontRole.SMALL, bx, by - Text.capHeight(FontRole.SMALL) / 2, 0xFF141328);
		}

		@Override
		public boolean focusable() {
			return true;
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
			if (!focused || !event.isConfirmation() && event.key() != 32) return false;
			activate();
			return true;
		}
	}
}
