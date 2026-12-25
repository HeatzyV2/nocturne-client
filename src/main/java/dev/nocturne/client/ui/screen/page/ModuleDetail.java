package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.hud.HudElement;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.KeybindRegistry;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.combat.CrosshairModule;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.module.utility.ScreenshotsModule;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.KeybindButton;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.SettingRow;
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
import net.minecraft.client.resources.language.I18n;
import org.joml.Matrix3x2fStack;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Settings panel of one module. Widgets are created once; only their positions are computed per frame. */
final class ModuleDetail {
	private final ClickGuiScreen screen;
	private final Module module;
	private final Toggle toggle;
	private final IconButton star;
	private final KeybindButton keybind;
	private final List<SettingRow> rows = new ArrayList<>();
	private final List<SettingRow> layoutRows = new ArrayList<>();
	private final List<SettingRow> styleRows = new ArrayList<>();
	private final Button reset;
	private final Button editor;
	private final ScrollArea scroll = new ScrollArea();
	private final Anim height = new Anim(0, 14);
	private float contentHeight;
	private KeybindRegistry.Entry bindEntry;
	// Screenshots
	private final Button openFolder;
	private final Button refresh;
	private final List<ShotTile> tiles = new ArrayList<>();
	private boolean shotsLoaded;

	ModuleDetail(ClickGuiScreen screen, Module module) {
		this.screen = screen;
		this.module = module;
		this.toggle = new Toggle(module::isEnabled, module::setEnabled);
		this.star = new IconButton(Icons.STAR, () -> Lang.t(module.isFavorite() ? "nocturne.action.unfavorite" : "nocturne.action.favorite"),
				() -> module.setFavorite(!module.isFavorite())).activeWhen(module::isFavorite, Theme.WARNING);
		this.keybind = new KeybindButton(module.toggleKey());
		for (Setting<?> s : module.settings().all()) if (!s.isHidden()) rows.add(new SettingRow(s));
		if (module instanceof HudModule hud) {
			HudElement el = hud.hud();
			layoutRows.add(new SettingRow(el.anchor));
			layoutRows.add(new SettingRow(el.x));
			layoutRows.add(new SettingRow(el.y));
			for (Setting<?> s : el.settings.all()) if (!s.isHidden()) styleRows.add(new SettingRow(s));
		}
		this.reset = new Button(() -> Lang.t("nocturne.action.reset"), Icons.ROTATE_CCW, Button.Style.GHOST, this::resetModule);
		this.editor = new Button(() -> Lang.t("nocturne.hud.open_editor"), Icons.MOVE, Button.Style.SECONDARY,
				() -> Minecraft.getInstance().setScreen(new HudEditorScreen(screen)));
		for (KeybindRegistry.Entry entry : screen.nocturne().keybinds().registry().entries()) {
			if (entry.setting() == module.toggleKey()) bindEntry = entry;
		}
		ScreenshotsModule shots = module instanceof ScreenshotsModule s ? s : null;
		this.openFolder = new Button(() -> Lang.t("nocturne.screenshots.open_folder"), Icons.FOLDER_OPEN, Button.Style.SECONDARY,
				() -> {
					if (shots != null) shots.openFolder();
				});
		this.refresh = new Button(() -> Lang.t("nocturne.screenshots.refresh"), Icons.ROTATE_CCW, Button.Style.GHOST, () -> shotsLoaded = false);
	}

	private void resetModule() {
		module.settings().resetAll();
		module.toggleKey().reset();
		if (module instanceof HudModule hud) hud.hud().settings.resetAll();
	}

	boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		// The panel is as tall as its settings, so a short module does not leave an empty wall.
		float available = h;
		h = contentHeight == 0 ? h : height.update(Math.min(h, contentHeight));
		int accent = Theme.accent();
		Render2D.glow(g, x + w / 2, y + 10, w * 0.7f, 60, Colors.withAlpha(accent, 0.16f));
		Render2D.roundRect(g, x, y, w, h, 12, Colors.withAlpha(Theme.MIDNIGHT, screen.nocturne().appearance().panelAlpha() * 0.82f));
		Render2D.roundOutline(g, x, y, w, h, 12, Colors.withAlpha(accent, 0.38f));
		Render2D.gradientH(g, x + 12, y, w * 0.5f, Render2D.pixel(g) * 2, Colors.withAlpha(accent, 0.9f), 0);
		float pad = w < 260 ? 12 : 16;
		float ix = x + pad;
		float iw = w - pad * 2;

		// Header (fixed)
		float tile = 30;
		float tx = ix;
		Text.drawTracked(g, Lang.t(module.category().translationKey()).toUpperCase(Locale.ROOT), FontRole.SMALL, tx, y + pad + 2, Theme.TEXT_MUTED, 1.0f);
		Text.draw(g, Text.ellipsize(Lang.t(module.nameKey()), FontRole.TITLE, iw - 50), FontRole.TITLE, tx, y + pad + 14, Theme.TEXT_PRIMARY);
		star.bounds(x + w - pad - 16, y + pad - 5, 16, 16);
		screen.draw(g, star);
		if (module.isToggleable()) {
			toggle.bounds(x + w - pad - Toggle.WIDTH, y + pad + 14 + Text.capHeight(FontRole.TITLE) / 2f - 8, Toggle.WIDTH, 16);
			screen.draw(g, toggle);
		}

		// Scrollable body
		float bodyTop = y + pad + tile + 12;
		float bodyH = y + h - bodyTop - 8;
		scroll.viewport(x, bodyTop, w, bodyH);
		float offset = scroll.offset();
		screen.pushClip(g, x, bodyTop, w, bodyH);
		float cy = bodyTop - offset;
		for (String line : Text.wrap(Lang.t(module.descriptionKey()), FontRole.BODY, iw)) {
			Text.draw(g, line, FontRole.BODY, ix, cy, Theme.TEXT_SECONDARY);
			cy += 11;
		}
		cy += 8;

		boolean compact = screen.nocturne().appearance().compact();
		if (module instanceof ScreenshotsModule shots) {
			cy = renderScreenshots(g, shots, ix, cy, iw, mx, my);
		} else {
			if (module.isToggleable()) {
				cy = section(g, Lang.t("nocturne.section.keybind"), ix, cy, iw);
				cy = keybindRow(g, ix, cy, iw);
			}
			if (module instanceof CrosshairModule crosshair) cy = crosshairPreview(g, crosshair, ix, cy, iw);
			if (!rows.isEmpty()) {
				cy = section(g, Lang.t("nocturne.section.settings"), ix, cy, iw);
				cy = renderRows(g, rows, ix, cy, iw, compact, mx, my);
			}
			if (module instanceof HudModule) {
				cy = section(g, Lang.t("nocturne.section.layout"), ix, cy, iw);
				editor.bounds(ix, cy + 2, editor.preferredWidth(), 20);
				screen.draw(g, editor);
				cy += 28;
				cy = renderRows(g, layoutRows, ix, cy, iw, compact, mx, my);
				cy = section(g, Lang.t("nocturne.section.style"), ix, cy, iw);
				cy = renderRows(g, styleRows, ix, cy, iw, compact, mx, my);
			}
			cy += 6;
			reset.bounds(ix - 6, cy, reset.preferredWidth(), 20);
			screen.draw(g, reset);
			cy += 28;
		}
		screen.popClip(g);
		contentHeight = cy + offset - y + 8;
		if (height.get() == 0) height.snap(Math.min(available, contentHeight));
		scroll.setContentHeight(cy + offset - bodyTop);
		scroll.end(g, mx, my);
	}

	private float section(GuiGraphics g, String title, float x, float y, float w) {
		y += 6;
		Text.drawTracked(g, title.toUpperCase(Locale.ROOT), FontRole.SMALL, x, y, Theme.TEXT_MUTED, 1.2f);
		float tw = Text.trackedWidth(title.toUpperCase(Locale.ROOT), FontRole.SMALL, 1.2f);
		Render2D.sectionRule(g, x + tw + 8, y + 2.5f, w - tw - 8);
		return y + 12;
	}

	private float renderRows(GuiGraphics g, List<SettingRow> list, float x, float y, float w, boolean compact, double mx, double my) {
		for (SettingRow row : list) {
			if (list != layoutRows && !row.setting.isVisible()) continue;
			boolean narrow = w < 250;
			if (narrow) row.renderStacked(g, x, y, w, mx, my);
			else row.render(g, x, y, w, compact, mx, my);
			screen.draw(g, row.control);
			y += narrow ? row.stackedHeight() : row.height(compact);
		}
		return y;
	}

	private float keybindRow(GuiGraphics g, float x, float y, float w) {
		float h = 26;
		List<KeybindRegistry.Conflict> conflicts = bindEntry == null ? List.of() : screen.nocturne().keybinds().registry().conflictsOf(bindEntry);
		Text.drawMiddle(g, Lang.t("nocturne.keybind.toggle"), FontRole.MEDIUM, x, y, conflicts.isEmpty() ? h : h - 8, Theme.TEXT_PRIMARY);
		if (!conflicts.isEmpty()) {
			KeybindRegistry.Conflict c = conflicts.getFirst();
			String label = c.external() ? I18n.get(c.labelKey()) : Lang.t(c.labelKey());
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.keybind.conflict", label), FontRole.SMALL, w - 110), FontRole.SMALL, x, y + 15, Theme.WARNING);
		}
		keybind.setConflict(!conflicts.isEmpty());
		keybind.bounds(x + w - 96, y + 4, 96, 18);
		screen.draw(g, keybind);
		return y + h + 4;
	}

	private float crosshairPreview(GuiGraphics g, CrosshairModule crosshair, float x, float y, float w) {
		y = section(g, Lang.t("nocturne.section.preview"), x, y, w);
		float h = 64;
		Render2D.roundRect(g, x, y, w, h, 8, Theme.OBSIDIAN);
		// Draw at the in-game pixel density so the preview matches what the player sees.
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		float scale = 2.0f;
		pose.translate(x + w / 2f, y + h / 2f);
		pose.scale(scale, scale);
		crosshair.draw(g, 0, 0, false);
		pose.popMatrix();
		return y + h + 8;
	}

	// ------------------------------------------------------------------ screenshots

	private float renderScreenshots(GuiGraphics g, ScreenshotsModule shots, float x, float y, float w, double mx, double my) {
		if (!shotsLoaded) {
			shots.refresh();
			tiles.clear();
			for (ScreenshotsModule.Shot shot : shots.shots()) {
				if (tiles.size() >= 24) break;
				tiles.add(new ShotTile(shots, shot));
			}
			shotsLoaded = true;
		}
		openFolder.bounds(x, y, openFolder.preferredWidth(), 20);
		screen.draw(g, openFolder);
		refresh.bounds(x + openFolder.preferredWidth() + 6, y, refresh.preferredWidth(), 20);
		screen.draw(g, refresh);
		y += 30;
		if (tiles.isEmpty()) {
			Text.draw(g, Lang.t("nocturne.screenshots.empty"), FontRole.BODY, x, y + 4, Theme.TEXT_SECONDARY);
			return y + 24;
		}
		Text.draw(g, Lang.t("nocturne.screenshots.count", shots.shots().size()), FontRole.SMALL, x, y, Theme.TEXT_MUTED);
		y += 12;
		int columns = 2;
		float gap = 8;
		float tileW = (w - gap * (columns - 1)) / columns;
		float tileH = tileW * 9f / 16f + 16;
		for (int i = 0; i < tiles.size(); i++) {
			float tx = x + (i % columns) * (tileW + gap);
			float ty = y + (i / columns) * (tileH + gap);
			tiles.get(i).bounds(tx, ty, tileW, tileH);
			screen.draw(g, tiles.get(i));
		}
		int rowsCount = (tiles.size() + columns - 1) / columns;
		return y + rowsCount * (tileH + gap);
	}

	void close() {
		if (module instanceof ScreenshotsModule shots) shots.releaseThumbnails();
		shotsLoaded = false;
	}

	private static final class ShotTile extends Widget {
		private final ScreenshotsModule module;
		private final ScreenshotsModule.Shot shot;

		ShotTile(ScreenshotsModule module, ScreenshotsModule.Shot shot) {
			this.module = module;
			this.shot = shot;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			float imgH = h - 16;
			Render2D.roundRect(g, x, y, w, imgH, 6, Theme.OBSIDIAN);
			ScreenshotsModule.Thumbnail thumb = module.thumbnail(shot);
			if (thumb != null) {
				// Cover-fit inside the tile.
				float ratio = thumb.width / (float) thumb.height;
				float dw = w, dh = w / ratio;
				if (dh < imgH) {
					dh = imgH;
					dw = imgH * ratio;
				}
				Render2D.clip(g, x, y, w, imgH);
				Matrix3x2fStack pose = g.pose();
				pose.pushMatrix();
				pose.translate(x + (w - dw) / 2f, y + (imgH - dh) / 2f);
				pose.scale(dw / thumb.width, dh / thumb.height);
				g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, thumb.id, 0, 0, 0, 0, thumb.width, thumb.height, thumb.width, thumb.height);
				pose.popMatrix();
				Render2D.unclip(g);
			} else {
				Text.icon(g, Icons.IMAGE, FontRole.ICONS, x + w / 2f, y + imgH / 2f, Theme.TEXT_MUTED);
			}
			if (hv > 0) {
				Render2D.rect(g, x, y, w, imgH, Colors.withAlpha(0xFF000000, 0.35f * hv));
				Text.icon(g, Icons.EXTERNAL_LINK, FontRole.ICONS, x + w / 2f, y + imgH / 2f, Colors.withAlpha(Theme.TEXT_PRIMARY, hv));
			}
			String date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(new Date(shot.modified()));
			Text.draw(g, Text.ellipsize(date, FontRole.SMALL, w), FontRole.SMALL, x, y + imgH + 5, Theme.TEXT_SECONDARY);
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			module.open(shot);
			return true;
		}
	}
}
