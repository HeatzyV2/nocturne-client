package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.profile.ProfileManager;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.Dropdown;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The home page: an editorial hero, the live state of the client, the active profile with quick switching,
 * pinned modules and a shortcut into the HUD editor with a miniature of the current layout.
 */
public final class OverviewPage extends Page {
	private static final int MAX_QUICK = 6;

	private final Dropdown<String> profilePicker;
	private final Button load;
	private final Button create;
	private final Button editHud;
	private final Map<Module, QuickRow> quickRows = new HashMap<>();
	private final Map<Module, RecentChip> recentChips = new HashMap<>();
	private final HudTile hudTile;
	private String pickedProfile;

	public OverviewPage(ClickGuiScreen screen) {
		super(screen);
		ProfileManager profiles = screen.nocturne().profiles();
		this.profilePicker = new Dropdown<>(profiles::names, () -> pickedProfile, v -> pickedProfile = v, v -> v);
		this.load = new Button(() -> Lang.t("nocturne.profile.load"), Icons.PLAY, Button.Style.PRIMARY, () -> {
			if (pickedProfile != null && !pickedProfile.equals(profiles.active())) screen.report(screen.nocturne().loadProfile(pickedProfile));
		});
		this.create = new Button(() -> Lang.t("nocturne.profile.new"), Icons.PLUS, Button.Style.SECONDARY, () -> {
			ProfileManager.Result result = profiles.create(profiles.uniqueName(Lang.t("nocturne.profile.default_name")));
			screen.report(result);
			if (result.success()) pickedProfile = result.argument();
		});
		this.editHud = new Button(() -> Lang.t("nocturne.hud.open_editor"), Icons.MOVE, Button.Style.SECONDARY,
				() -> Minecraft.getInstance().setScreen(new HudEditorScreen(screen)));
		this.hudTile = new HudTile();
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.nav.overview");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.overview");
	}

	@Override
	public boolean customHeader() {
		return true;
	}

	@Override
	public void onOpen() {
		pickedProfile = screen.nocturne().profiles().active();
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		Nocturne n = screen.nocturne();
		if (pickedProfile == null || !n.profiles().names().contains(pickedProfile)) pickedProfile = n.profiles().active();

		// ---------------------------------------------------------------- header
		// Typography carries the page: one strong line, one quiet line, no illustration.
		Text.drawTracked(g, (Lang.t("nocturne.overview.eyebrow") + "  ·  v" + n.version()).toUpperCase(Locale.ROOT), FontRole.SMALL, x, y + 3, Theme.TEXT_MUTED, 1.0f);
		String headline = Lang.t("nocturne.overview.welcome") + " " + Lang.t("nocturne.overview.brand");
		Text.draw(g, headline, FontRole.DISPLAY, x, y + 20, Theme.TEXT_PRIMARY);
		float subY = y + 20 + Text.capHeight(FontRole.DISPLAY) + 15;
		Text.draw(g, Text.ellipsize(Lang.t("nocturne.overview.subtitle"), FontRole.BODY, w - 200), FontRole.BODY, x, subY, Theme.TEXT_SECONDARY);
		float heroH = subY + Text.capHeight(FontRole.BODY) + 22 - y;

		// ---------------------------------------------------------------- status
		// Four figures in one row, separated by hairlines; colour only where a value needs attention.
		float stripY = y + heroH;
		float stripH = 52;
		Render2D.hline(g, x, stripY, w, Theme.BORDER);
		Render2D.hline(g, x, stripY + stripH, w, Theme.BORDER);
		int conflicts = n.keybinds().registry().conflictCount();
		boolean dirty = n.config().isDirty();
		String[] values = {
				n.modules().enabledCount() + " / " + n.modules().toggleableCount(),
				n.hud().enabledCount() + " / " + n.hud().hudModules().size(),
				Integer.toString(conflicts),
				dirty ? Lang.t("nocturne.overview.state.pending") : Lang.t("nocturne.overview.state.saved")
		};
		String[] labels = {
				Lang.t("nocturne.overview.stat.modules"), Lang.t("nocturne.overview.stat.hud"),
				Lang.t("nocturne.overview.stat.conflicts"), Lang.t("nocturne.overview.stat.config")
		};
		int[] tones = {Theme.TEXT_PRIMARY, Theme.TEXT_PRIMARY, conflicts > 0 ? Theme.WARNING : Theme.TEXT_PRIMARY, dirty ? Theme.WARNING : Theme.TEXT_PRIMARY};
		float cell = w / values.length;
		for (int i = 0; i < values.length; i++) {
			float cx = x + i * cell + (i == 0 ? 0 : 16);
			if (i > 0) Render2D.vline(g, x + i * cell, stripY + 10, stripH - 20, Theme.BORDER);
			Text.draw(g, values[i], FontRole.TITLE, cx, stripY + 12, tones[i]);
			Text.draw(g, Text.ellipsize(labels[i], FontRole.SMALL, cell - 24), FontRole.SMALL, cx, stripY + 33, Theme.TEXT_SECONDARY);
		}

		// ---------------------------------------------------------------- columns
		float colY = stripY + stripH + 16;
		float colH = y + h - colY;
		float gap = 12;
		float colW = (w - gap * 2) / 3f;
		renderProfileColumn(g, x, colY, colW, colH);
		renderQuickColumn(g, x + colW + gap, colY, colW, colH);
		renderHudColumn(g, x + (colW + gap) * 2, colY, colW, colH);
	}

	// ------------------------------------------------------------------ columns

	private float columnHeader(GuiGraphics g, String title, char icon, float x, float y, float w) {
		Text.draw(g, title, FontRole.SEMIBOLD, x + 14, y + 14, Theme.TEXT_PRIMARY);
		return y + 34;
	}

	private void renderProfileColumn(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glassCard(g, x, y, w, h, 10);
		float cy = columnHeader(g, Lang.t("nocturne.overview.profile"), Icons.FOLDER, x, y, w);
		float ix = x + 14, iw = w - 28;
		profilePicker.bounds(ix, cy, iw, 20);
		screen.draw(g, profilePicker);
		cy += 26;
		float bw = (iw - 6) / 2f;
		load.bounds(ix, cy, bw, 20);
		load.setEnabled(pickedProfile != null && !pickedProfile.equals(screen.nocturne().profiles().active()));
		screen.draw(g, load);
		create.bounds(ix + bw + 6, cy, bw, 20);
		screen.draw(g, create);
		cy += 32;

		Text.draw(g, Lang.t("nocturne.overview.recent"), FontRole.SMALL, ix, cy, Theme.TEXT_SECONDARY);
		cy += 13;
		List<Module> recent = screen.nocturne().modules().recent(4);
		if (recent.isEmpty()) {
			for (String line : Text.wrap(Lang.t("nocturne.overview.recent.empty"), FontRole.SMALL, iw)) {
				Text.draw(g, line, FontRole.SMALL, ix, cy + 2, Theme.TEXT_MUTED);
				cy += 10;
			}
			return;
		}
		for (Module module : recent) {
			if (cy + 20 > y + h - 8) break;
			RecentChip chip = recentChips.computeIfAbsent(module, RecentChip::new);
			chip.bounds(ix - 4, cy, iw + 8, 20);
			screen.draw(g, chip);
			cy += 21;
		}
	}

	private List<Module> quickModules() {
		List<Module> favorites = screen.nocturne().modules().favorites();
		List<Module> list = new ArrayList<>();
		for (Module m : favorites) if (m.isToggleable() && list.size() < MAX_QUICK) list.add(m);
		if (!list.isEmpty()) return list;
		for (Module m : screen.nocturne().modules().all()) {
			if (m.isToggleable() && m.defaultEnabled() && list.size() < MAX_QUICK) list.add(m);
		}
		for (Module m : screen.nocturne().modules().all()) {
			if (m.isToggleable() && !list.contains(m) && list.size() < 4) list.add(m);
		}
		return list;
	}

	private void renderQuickColumn(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glassCard(g, x, y, w, h, 10);
		float cy = columnHeader(g, Lang.t("nocturne.overview.quick"), Icons.ZAP, x, y, w);
		boolean pinned = !screen.nocturne().modules().favorites().isEmpty();
		float rowH = 24;
		for (Module module : quickModules()) {
			if (cy + rowH > y + h - (pinned ? 8 : 26)) break;
			QuickRow row = quickRows.computeIfAbsent(module, QuickRow::new);
			row.bounds(x + 8, cy, w - 16, rowH);
			row.renderWithToggle(g);
			cy += rowH + 1;
		}
		if (!pinned) {
			float hy = y + h - 20;
			Text.icon(g, Icons.STAR, FontRole.ICONS_SMALL, x + 18, hy + 4, Theme.TEXT_MUTED);
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.overview.quick.hint"), FontRole.SMALL, w - 40), FontRole.SMALL, x + 26, hy + 2, Theme.TEXT_MUTED);
		}
	}

	private void renderHudColumn(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glassCard(g, x, y, w, h, 10);
		float cy = columnHeader(g, Lang.t("nocturne.overview.hud"), Icons.MONITOR, x, y, w);
		float ix = x + 14, iw = w - 28;
		float previewH = Math.max(40, Math.min(iw * 9f / 16f, h - 30 - 60));
		hudTile.bounds(ix, cy, iw, previewH);
		screen.draw(g, hudTile);
		cy += previewH + 8;
		Text.draw(g, Lang.t("nocturne.overview.hud.count", screen.nocturne().hud().enabledCount()), FontRole.SMALL, ix, cy, Theme.TEXT_SECONDARY);
		cy += 12;
		editHud.bounds(ix, Math.min(cy, y + h - 28), iw, 20);
		screen.draw(g, editHud);
	}

	// ------------------------------------------------------------------ widgets

	/** A pinned module: name and state, with an inline toggle. Clicking the name opens its settings. */
	private final class QuickRow extends Widget {
		private final Module module;
		private final Toggle toggle;

		QuickRow(Module module) {
			this.module = module;
			this.toggle = new Toggle(module::isEnabled, module::setEnabled);
		}

		void renderWithToggle(GuiGraphics g) {
			screen.draw(g, this);
			toggle.bounds(x + w - 6 - Toggle.WIDTH, y + (h - 16) / 2f, Toggle.WIDTH, 16);
			screen.draw(g, toggle);
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			if (hv > 0) Render2D.roundRect(g, x, y, w, h, 6, Colors.withAlpha(Theme.SURFACE_HOVER, hv));
			Text.icon(g, module.icon(), FontRole.ICONS_SMALL, x + 13, y + h / 2f, module.isEnabled() ? Theme.accent() : Theme.TEXT_MUTED);
			String name = Text.ellipsize(Lang.t(module.nameKey()), FontRole.MEDIUM, w - 34 - Toggle.WIDTH - 10);
			Text.drawMiddle(g, name, FontRole.MEDIUM, x + 26, y, h, module.isEnabled() ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
			if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!UiHost.isHoverable(this, mx, my)) return false;
			if (button == 1) module.toggle();
			else screen.openModule(module);
			return true;
		}

		@Override
		public void activate() {
			screen.openModule(module);
		}
	}

	/** A recently toggled module, with its current state. */
	private final class RecentChip extends Widget {
		private final Module module;

		RecentChip(Module module) {
			this.module = module;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			if (hv > 0) Render2D.roundRect(g, x, y, w, h, 6, Colors.withAlpha(Theme.SURFACE_HOVER, hv));
			Render2D.circle(g, x + 8, y + h / 2f, 2, module.isEnabled() ? Theme.SUCCESS : Theme.TEXT_MUTED);
			String state = Lang.t(module.isEnabled() ? "nocturne.state.on" : "nocturne.state.off");
			float sw = Text.width(state, FontRole.SMALL);
			Text.drawMiddle(g, Text.ellipsize(Lang.t(module.nameKey()), FontRole.BODY, w - sw - 30), FontRole.BODY, x + 16, y, h, Theme.TEXT_PRIMARY);
			Text.drawRight(g, state, FontRole.SMALL, x + w - 6, y + (h - Text.capHeight(FontRole.SMALL)) / 2f, Theme.TEXT_MUTED);
			if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
		}

		@Override
		public boolean focusable() {
			return true;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			screen.openModule(module);
			return true;
		}

		@Override
		public void activate() {
			screen.openModule(module);
		}
	}

	/** Miniature of the current HUD layout, drawn from the elements' last laid-out bounds. Opens the editor. */
	private final class HudTile extends Widget {
		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			Render2D.roundRect(g, x, y, w, h, 8, Theme.OBSIDIAN);
			Minecraft mc = Minecraft.getInstance();
			float sw = mc.getWindow().getGuiScaledWidth();
			float sh = mc.getWindow().getGuiScaledHeight();
			// Fit the screen's aspect ratio inside the tile.
			float scale = Math.min((w - 12) / sw, (h - 12) / sh);
			float fw = sw * scale, fh = sh * scale;
			float fx = x + (w - fw) / 2f, fy = y + (h - fh) / 2f;
			Render2D.roundRect(g, fx, fy, fw, fh, 4, Colors.mix(Theme.OBSIDIAN, Theme.SURFACE, 0.6f));
			boolean any = false;
			for (HudModule hud : screen.nocturne().hud().hudModules()) any |= hud.isEnabled() && hud.hud().boundsW() > 0;
			if (!any) {
				float ty = fy + fh / 2f - 8;
				for (String line : Text.wrap(Lang.t("nocturne.overview.hud.empty"), FontRole.SMALL, fw - 16)) {
					Text.drawCentered(g, line, FontRole.SMALL, fx + fw / 2f, ty, Theme.TEXT_MUTED);
					ty += 10;
				}
			}
			for (HudModule hud : screen.nocturne().hud().hudModules()) {
				if (!hud.isEnabled() || hud.hud().boundsW() <= 0) continue;
				float ex = fx + hud.hud().boundsX() * scale;
				float ey = fy + hud.hud().boundsY() * scale;
				float ew = Math.max(3, hud.hud().boundsW() * scale);
				float eh = Math.max(2, hud.hud().boundsH() * scale);
				Render2D.roundRect(g, ex, ey, ew, eh, 1.5f, Colors.withAlpha(Theme.accent(), 0.55f + 0.3f * hv));
			}
			// Crosshair marker for orientation.
			Render2D.rect(g, fx + fw / 2f - 2, fy + fh / 2f - 0.25f, 4, 0.5f, Theme.TEXT_MUTED);
			Render2D.rect(g, fx + fw / 2f - 0.25f, fy + fh / 2f - 2, 0.5f, 4, Theme.TEXT_MUTED);
			if (focused) Render2D.focusRing(g, x, y, w, h, 8, Theme.accent());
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
			Minecraft.getInstance().setScreen(new HudEditorScreen(screen));
		}
	}
}
