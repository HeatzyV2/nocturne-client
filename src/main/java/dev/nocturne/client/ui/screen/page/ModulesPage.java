package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.rendering.Stars;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The modules of a category, of the HUD or of a search, as satellites of a planet: one orb each with its icon and
 * name, dark while the module is off, bright while it is on. The orbits are arcs around the planet at the left edge, so
 * every module keeps its place and stays in sight. A click switches the module and shows its settings on the card next to them.
 */
public final class ModulesPage extends Page {
	public enum Mode { CATEGORY, HUD, SEARCH }

	/** Text straight on the sky, without a panel behind it. */
	private static final int LABEL = 0xFFC3C4D4;
	private final Mode mode;
	private final ModuleCategory category;
	private final ScrollArea scroll = new ScrollArea();
	private final Map<Module, Orb> orbs = new HashMap<>();
	private final Map<Module, ModuleDetail> details = new HashMap<>();
	private final Button openEditor;
	private Module selected;
	private boolean revealSelected;
	private int orbits = 1;
	/** The orbs travel along their orbit to their place when the page opens. */
	private final Anim arrival = new Anim(0, 8);
	/** The module under the pointer this frame: its description replaces the legend. */
	private Module pointed;
	private List<Module> visible = List.of();

	public ModulesPage(ClickGuiScreen screen, Mode mode, ModuleCategory category) {
		super(screen);
		this.mode = mode;
		this.category = category;
		this.openEditor = new Button(() -> Lang.t("nocturne.hud.open_editor"), Icons.MOVE, Button.Style.PRIMARY,
				() -> Minecraft.getInstance().setScreen(new HudEditorScreen(screen)));
	}

	@Override
	public String eyebrow() {
		return switch (mode) {
			case CATEGORY -> Lang.t("nocturne.page.modules.eyebrow");
			case HUD -> Lang.t("nocturne.page.hud.eyebrow");
			case SEARCH -> Lang.t("nocturne.page.search.eyebrow");
		};
	}

	@Override
	public String title() {
		return switch (mode) {
			case CATEGORY -> Lang.t(category.translationKey());
			case HUD -> Lang.t("nocturne.nav.hud");
			case SEARCH -> Lang.t("nocturne.page.search.title", screen.query().trim());
		};
	}

	@Override
	public void onOpen() {
		scroll.reset();
		arrival.snap(0);
	}

	@Override
	public void onClose() {
		for (ModuleDetail detail : details.values()) detail.close();
	}

	@Override
	public float headerActionsWidth() {
		return mode == Mode.HUD ? openEditor.preferredWidth() : 0;
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		float w = openEditor.preferredWidth();
		openEditor.bounds(right - w, y, w, h);
		screen.draw(g, openEditor);
	}

	public void select(Module module) {
		selected = module;
		revealSelected = true;
	}

	private List<Module> computeModules() {
		var manager = screen.nocturne().modules();
		return switch (mode) {
			case CATEGORY -> manager.byCategory(category);
			case HUD -> {
				List<Module> list = new ArrayList<>();
				for (HudModule hud : screen.nocturne().hud().hudModules()) list.add(hud);
				yield list;
			}
			case SEARCH -> manager.search(screen.query(), Lang::t);
		};
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		visible = computeModules();
		if (selected == null || !visible.contains(selected)) selected = visible.isEmpty() ? null : visible.getFirst();

		float detailW = Math.max(236, Math.min(330, w * 0.34f));
		float gridW = w - detailW - 14;

		if (visible.isEmpty()) {
			Text.icon(g, Icons.SEARCH, FontRole.ICONS_LARGE, x + w / 2f, y + 60, Theme.TEXT_MUTED);
			Text.drawCentered(g, Lang.t("nocturne.search.empty"), FontRole.MEDIUM, x + w / 2f, y + 80, Theme.TEXT_SECONDARY);
			Text.drawCentered(g, Lang.t("nocturne.search.empty.hint"), FontRole.SMALL, x + w / 2f, y + 94, Theme.TEXT_MUTED);
			return;
		}

		pointed = null;
		renderSky(g, x, y, gridW, h - 20, mx, my);
		renderLegend(g, x, y + h - 8, gridW);
		ModuleDetail detail = details.computeIfAbsent(selected, m -> new ModuleDetail(screen, m));
		detail.render(g, x + w - detailW, y, detailW, h, mx, my);
	}

	private void renderSky(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		float planet = Math.min(h * 0.42f, 190);
		float cx = x - planet * 0.45f, cy = y + h / 2;
		// Orbits are measured level with the planet; they only get further apart above and below.
		float first = planet + 46, room = x + w - 46 - (cx + first);
		orbits = Math.max(1, (int) (room / 92) + 1);
		float spacing = orbits > 1 ? Math.min(118, room / (orbits - 1)) : 0;
		int lines = (visible.size() + orbits - 1) / orbits;
		float cellH = Math.max(52, Math.min(74, (h - 30) / lines));
		float t = arrival.update(1f);

		float content = lines * cellH + 26;
		scroll.viewport(x, y, w, h);
		scroll.setContentHeight(content);
		if (revealSelected) {
			int line = visible.indexOf(selected) / orbits;
			scroll.reveal(line * cellH, (line + 1) * cellH + 26);
			revealSelected = false;
		}
		float offset = scroll.offset();
		// Few modules gather level with the planet.
		float top = y + 18 + Math.max(0, h - content) / 2 - offset;

		renderPlanet(g, cx, cy, planet * (0.9f + 0.1f * t), offset);
		// The orbits run on behind the page, out of the clipped area.
		for (int k = 0; k < orbits; k++) {
			float previous = Render2D.pushAlpha(t);
			Render2D.ring(g, cx, cy, first + k * spacing, Render2D.pixel(g) * 1.5f, Colors.withAlpha(0xFFFFFFFF, 0.10f));
			Render2D.setAlpha(previous);
		}

		screen.pushClip(g, x - 8, y - 4, w + 16, h + 4);
		for (int i = 0; i < visible.size(); i++) {
			Orb orb = orbs.computeIfAbsent(visible.get(i), Orb::new);
			int k = i % orbits;
			float radius = first + k * spacing;
			float oy = top + (i / orbits + (k % 2 == 1 ? 0.32f : 0f)) * cellH - (1 - t) * (70 + 30 * k);
			orb.place(cx, cy, radius, oy, Math.min(spacing == 0 ? 100 : spacing, 104) - 6);
			if (orb.y + orb.h >= y - 4 && orb.y <= y + h) screen.draw(g, orb);
		}
		screen.popClip(g);
		scroll.end(g, mx, my);
		renderCount(g, x, cy);
	}

	/** Each section has its own world; scrolling turns it a little. */
	private void renderPlanet(GuiGraphics g, float cx, float cy, float r, float offset) {
		// Kinds of planet.fsh; 128 brings a few clouds.
		int look, air;
		if (mode == Mode.HUD) {
			look = 10;
			air = 0xFF4FC8FF;
		} else if (mode == Mode.SEARCH) {
			look = 0;
			air = 0xFF7CB8FF;
		} else {
			look = switch (category) {
				case COMBAT -> 6;
				case VISUAL -> 7;
				case UTILITY -> 128;
				case CRYSTAL_PVP -> 8;
				case ANCHOR_PVP -> 9;
			};
			air = switch (category) {
				case COMBAT -> 0xFFFF5A45;
				case VISUAL -> 0xFFFFA8C4;
				case UTILITY -> 0xFF7CB8FF;
				case CRYSTAL_PVP -> 0xFFD080FF;
				case ANCHOR_PVP -> 0xFFFFB45A;
			};
		}
		Render2D.glow(g, cx, cy, r * 1.9f, Colors.withAlpha(air, 0.20f));
		int turn = (int) (System.nanoTime() / 1_000_000 % 120_000 * 65536 / 120_000 + offset * 24);
		Render2D.planet(g, cx, cy, r, 11 + look, look, turn);
	}

	/** How many are on, written on the planet. */
	private void renderCount(GuiGraphics g, float x, float cy) {
		int on = 0, all = 0;
		for (Module module : visible) {
			if (!module.isToggleable()) continue;
			all++;
			if (module.isEnabled()) on++;
		}
		// Some worlds are bright: the figures bring their own shade.
		Render2D.glow(g, x + 28, cy, 92, 62, 0xD005050C);
		Render2D.glow(g, x + 28, cy + 4, 60, 36, 0xC005050C);
		Text.draw(g, Integer.toString(on), FontRole.DISPLAY, x + 4, cy - 17, 0xFFFFFFFF);
		Text.draw(g, Lang.t("nocturne.sky.count", all), FontRole.SMALL, x + 5, cy + 8, 0xFFFFFFFF);
	}

	/** What bright and dark mean, and what the mouse buttons do. */
	private void renderLegend(GuiGraphics g, float x, float y, float w) {
		if (pointed != null) {
			String where = mode == Mode.SEARCH ? Lang.t(pointed.category().translationKey()) + " · " : "";
			Text.draw(g, Text.ellipsize(where + Lang.t(pointed.descriptionKey()), FontRole.SMALL, w), FontRole.SMALL, x + 1, y, 0xFFFFFFFF);
			return;
		}
		float mid = y + Text.capHeight(FontRole.SMALL) / 2, at = x + 5;
		String on = Lang.t("nocturne.state.on"), off = Lang.t("nocturne.state.off");
		body(g, at, mid, 4, 1);
		Text.draw(g, on, FontRole.SMALL, at + 9, y, Theme.TEXT_PRIMARY);
		at += 9 + Text.width(on, FontRole.SMALL) + 14;
		body(g, at, mid, 4, 0);
		Text.draw(g, off, FontRole.SMALL, at + 9, y, LABEL);
		at += 9 + Text.width(off, FontRole.SMALL) + 14;
		Text.draw(g, Text.ellipsize(Lang.t("nocturne.sky.hint"), FontRole.SMALL, x + w - at), FontRole.SMALL, at, y, LABEL);
	}

	/** Dark glass, or a small sun. */
	private static void body(GuiGraphics g, float cx, float cy, float r, float light) {
		if (light > 0) Render2D.glow(g, cx, cy, r * 3, Colors.withAlpha(Theme.accent2(), 0.50f * light));
		Render2D.circle(g, cx, cy, r, Colors.mix(Colors.withAlpha(0xFF0B0C18, 0.78f), Colors.mix(Theme.accent2(), 0xFFFFFFFF, 0.62f), light));
		Render2D.ring(g, cx, cy, r, Render2D.pixel(g), Colors.mix(Colors.withAlpha(0xFFFFFFFF, 0.30f), 0xFFFFFFFF, light));
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		if (scroll.scroll(mx, my, amount)) return true;
		ModuleDetail detail = selected == null ? null : details.get(selected);
		return detail != null && detail.scroll(mx, my, amount);
	}

	@Override
	public boolean key(KeyEvent event) {
		if (screen.focused() != null || visible.isEmpty()) return false;
		int index = Math.max(0, visible.indexOf(selected));
		switch (event.key()) {
			case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_RIGHT -> {
				select(visible.get(Math.min(visible.size() - 1, index + (event.key() == GLFW.GLFW_KEY_DOWN ? orbits : 1))));
				return true;
			}
			case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_LEFT -> {
				select(visible.get(Math.max(0, index - (event.key() == GLFW.GLFW_KEY_UP ? orbits : 1))));
				return true;
			}
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
				if (selected != null && selected.isToggleable()) selected.toggle();
				return true;
			}
			default -> {
				return false;
			}
		}
	}

	// ================================================================== orb

	/** Where a module's orb is on screen, in Nocturne's units. */
	public float[] orbForTest(Module module) {
		return new float[]{orbs.get(module).cx, orbs.get(module).cy};
	}

	private final class Orb extends Widget {
		private static final float RADIUS = 12.5f;
		private final Module module;
		private final Anim lit = new Anim(0, 8), ring = new Anim(0, 12);
		private float cx, cy, labelW, tailX, tailY;

		Orb(Module module) {
			this.module = module;
			lit.snap(on() ? 1 : 0);
		}

		/** On the orbit of {@code radius} around (px, py), at height {@code oy}. */
		void place(float px, float py, float radius, float oy, float labelW) {
			cx = across(px, py, radius, oy);
			cy = oy;
			tailY = oy - 34;
			tailX = across(px, py, radius, tailY);
			this.labelW = labelW;
			float half = Math.max(RADIUS + 3, Math.min(labelW, Text.width(Lang.t(module.nameKey()), FontRole.MEDIUM)) / 2);
			bounds(cx - half, cy - RADIUS - 3, half * 2, RADIUS * 2 + 16);
		}

		private static float across(float px, float py, float radius, float oy) {
			float dy = oy - py;
			return px + (float) Math.sqrt(Math.max(0, radius * radius - dy * dy));
		}

		boolean on() {
			return module.isEnabled() && module.isToggleable();
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = Math.max(hoverAmount(mx, my), focused ? 1 : 0);
			float light = lit.update(on()), chosen = ring.update(module == selected);
			float r = RADIUS * (1 + 0.08f * hv);
			float breath = 0.9f + 0.1f * (float) Math.sin(System.nanoTime() / 1e9 * 1.6 + (module.id().hashCode() & 63));
			// Modules that are on leave a trail along their orbit.
			if (light > 0.01f) Stars.link(g, tailX, tailY, cx, cy, 2.2f, Colors.withAlpha(Theme.accent2(), 0.8f * light));
			body(g, cx, cy, r, light * breath);
			if (hv > 0) Render2D.circle(g, cx, cy, r, Colors.withAlpha(0xFFFFFFFF, 0.10f * hv * (1 - light)));
			if (chosen > 0.01f) {
				float orbit = r + 4.5f;
				Render2D.glow(g, cx, cy, r * 2.8f, Colors.withAlpha(Theme.accent(), 0.30f * chosen));
				Render2D.ring(g, cx, cy, orbit, Render2D.pixel(g) * 2, Colors.withAlpha(Theme.accent(), chosen));
				// A satellite turns around the module whose settings are open.
				double a = System.nanoTime() / 1e9 * 1.1;
				Render2D.circle(g, cx + (float) Math.cos(a) * orbit, cy + (float) Math.sin(a) * orbit, 2f * chosen, 0xFFFFFFFF);
			}
			Text.icon(g, module.icon(), FontRole.ICONS, cx, cy, Colors.mix(Colors.mix(LABEL, 0xFFFFFFFF, hv), 0xFF14152B, light));
			String name = Text.ellipsize(Lang.t(module.nameKey()), FontRole.MEDIUM, labelW);
			Text.drawCentered(g, name, FontRole.MEDIUM, cx, cy + RADIUS + 8, Colors.mix(LABEL, 0xFFFFFFFF, Math.max(light, Math.max(hv, chosen))));
			if (module.isFavorite()) Text.icon(g, Icons.STAR, FontRole.ICONS_SMALL, cx + r + 4, cy - r + 1, Theme.WARNING);
			if (screen.nocturne().appearance().showDescriptions.value() && UiHost.isHoverable(this, mx, my)) pointed = module;
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public void setFocused(boolean value) {
			super.setFocused(value);
			if (value) selected = module;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!UiHost.isHoverable(this, mx, my)) return false;
			// The other buttons show the settings and leave the module as it is.
			selected = module;
			if (button == 0 && module.isToggleable()) module.toggle();
			return true;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (focused && (event.isConfirmation() || event.key() == GLFW.GLFW_KEY_SPACE) && module.isToggleable()) {
				module.toggle();
				return true;
			}
			return false;
		}
	}
}
