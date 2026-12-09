package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.core.Preferences;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.SettingRow;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.util.Util;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Client preferences, storage and about/licences. */
public final class SettingsPage extends Page {
	private final List<SettingRow> rows = new ArrayList<>();
	private final ScrollArea scroll = new ScrollArea();
	private final Button openFolder;
	private final Button saveNow;

	public SettingsPage(ClickGuiScreen screen) {
		super(screen);
		Preferences preferences = screen.nocturne().preferences();
		for (Setting<?> s : preferences.all()) if (!s.isHidden()) rows.add(new SettingRow(s));
		this.openFolder = new Button(() -> Lang.t("nocturne.settings.open_folder"), Icons.FOLDER_OPEN, Button.Style.SECONDARY,
				() -> Util.getPlatform().openPath(screen.nocturne().root()));
		this.saveNow = new Button(() -> Lang.t("nocturne.settings.save_now"), Icons.CHECK, Button.Style.SECONDARY, () -> {
			screen.nocturne().config().flush();
			screen.report(screen.nocturne().profiles().saveActive());
		});
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.settings.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.settings");
	}

	@Override
	public void onOpen() {
		scroll.reset();
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		float colW = Math.min(w, 460);
		boolean compact = screen.nocturne().appearance().compact();
		scroll.viewport(x - 4, y, w + 8, h);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, y, w + 8, h);
		float cy = y - offset;

		// Every section sits on a glass card; content is inset by PAD.
		final float pad = 12;
		float ix = x + pad, iw = colW - pad * 2;

		cy = section(g, Lang.t("nocturne.settings.section.general"), x, cy, colW);
		float generalH = 0;
		for (SettingRow row : rows) if (row.setting.isVisible()) generalH += row.height(compact);
		Render2D.glassCard(g, x, cy, colW, generalH + 8, 10);
		cy += 4;
		for (SettingRow row : rows) {
			if (!row.setting.isVisible()) continue;
			row.render(g, ix, cy, iw, compact, mx, my);
			screen.draw(g, row.control);
			cy += row.height(compact);
		}
		cy += 4 + 12;

		cy = section(g, Lang.t("nocturne.settings.section.storage"), x, cy, colW);
		Render2D.glassCard(g, x, cy, colW, 66, 10);
		cy += pad;
		String path = screen.nocturne().root().toAbsolutePath().toString();
		Render2D.roundRect(g, ix, cy, iw, 22, 6, Colors.withAlpha(Theme.OBSIDIAN, 0.8f));
		Text.drawMiddle(g, Text.ellipsize(path, FontRole.MONO_SMALL, iw - 16), FontRole.MONO_SMALL, ix + 8, cy, 22, Theme.TEXT_SECONDARY);
		cy += 28;
		openFolder.bounds(ix, cy, openFolder.preferredWidth(), 20);
		screen.draw(g, openFolder);
		saveNow.bounds(ix + openFolder.preferredWidth() + 6, cy, saveNow.preferredWidth(), 20);
		screen.draw(g, saveNow);
		boolean dirty = screen.nocturne().config().isDirty();
		float sx = ix + openFolder.preferredWidth() + saveNow.preferredWidth() + 20;
		Render2D.circle(g, sx, cy + 10, 2, dirty ? Theme.WARNING : Theme.SUCCESS);
		Text.drawMiddle(g, Lang.t(dirty ? "nocturne.overview.state.pending" : "nocturne.overview.state.saved"), FontRole.SMALL, sx + 7, cy, 20, Theme.TEXT_SECONDARY);
		cy += 20 + pad + 12;

		cy = section(g, Lang.t("nocturne.settings.section.about"), x, cy, colW);
		List<String> about = Text.wrap(Lang.t("nocturne.settings.about.text"), FontRole.BODY, iw);
		String[][] credits = {
				{"Geist, Geist Mono", "SIL Open Font License 1.1"},
				{"Inter", "SIL Open Font License 1.1"},
				{"Lucide Icons", "ISC License"},
				{"Fabric API", "Apache License 2.0"}
		};
		float aboutH = pad + 36 + about.size() * 11 + 8 + credits.length * 19 + 6 + 10 + pad;
		Render2D.glassCard(g, x, cy, colW, aboutH, 10);
		cy += pad;
		Render2D.glow(g, ix + 13, cy + 13, 24, Colors.withAlpha(Theme.accent(), 0.30f));
		Render2D.image(g, Render2D.LOGO, ix, cy, 26, 26, 0xFFFFFFFF);
		Text.draw(g, "Nocturne Client", FontRole.SEMIBOLD, ix + 34, cy + 4, Theme.TEXT_PRIMARY);
		Text.draw(g, Lang.t("nocturne.settings.about.version", screen.nocturne().version()), FontRole.SMALL, ix + 34, cy + 16, Theme.TEXT_SECONDARY);
		cy += 36;
		for (String line : about) {
			Text.draw(g, line, FontRole.BODY, ix, cy, Theme.TEXT_SECONDARY);
			cy += 11;
		}
		cy += 8;
		for (String[] credit : credits) {
			Text.draw(g, credit[0], FontRole.MEDIUM, ix, cy, Theme.TEXT_PRIMARY);
			Text.drawRight(g, credit[1], FontRole.SMALL, ix + iw, cy + 1, Theme.TEXT_MUTED);
			Render2D.hline(g, ix, cy + 13, iw, 0x0DFFFFFF);
			cy += 19;
		}
		cy += 6;
		Text.draw(g, Lang.t("nocturne.settings.about.licences"), FontRole.SMALL, ix, cy, Theme.TEXT_MUTED);
		cy += 10 + pad + 8;

		screen.popClip(g);
		scroll.setContentHeight(cy + offset - y);
		scroll.end(g, mx, my);
	}

	private float section(GuiGraphics g, String title, float x, float y, float w) {
		String upper = title.toUpperCase(Locale.ROOT);
		Text.drawTracked(g, upper, FontRole.SMALL, x, y + 4, Theme.TEXT_MUTED, 1.2f);
		float tw = Text.trackedWidth(upper, FontRole.SMALL, 1.2f);
		Render2D.sectionRule(g, x + tw + 8, y + 6.5f, w - tw - 8);
		return y + 16;
	}
}
