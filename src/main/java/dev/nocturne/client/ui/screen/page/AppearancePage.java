package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.SettingRow;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Appearance;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Interface, module list and HUD appearance, with a live preview that reflects every change immediately. */
public final class AppearancePage extends Page {
	/** Accent presets drawn from the Nocturne palette plus a few night-friendly hues. */
	private static final int[] PRESETS = {Theme.PRIMARY, Theme.LAVENDER, Theme.SECONDARY, 0xFF6FD8B0, 0xFFF2C46D, 0xFFF28FB1};

	private final Appearance appearance;
	private final List<Swatch> swatches = new ArrayList<>();
	private final List<PresetChip> presets = new ArrayList<>();
	private final List<SettingRow> interfaceRows = new ArrayList<>();
	private final List<SettingRow> ambientRows = new ArrayList<>();
	private final List<SettingRow> moduleRows = new ArrayList<>();
	private final List<SettingRow> hudRows = new ArrayList<>();
	private final Button reset;
	private final ScrollArea scroll = new ScrollArea();
	private final Toggle previewToggle;
	private boolean previewState = true;

	public AppearancePage(ClickGuiScreen screen) {
		super(screen);
		this.appearance = screen.nocturne().appearance();
		for (int preset : PRESETS) swatches.add(new Swatch(preset));
		for (dev.nocturne.client.ui.theme.ThemePreset p : dev.nocturne.client.ui.theme.ThemePreset.values()) presets.add(new PresetChip(p));
		add(interfaceRows, appearance.theme, appearance.accent, appearance.accent2, appearance.uiScale, appearance.animationSpeed,
				appearance.density, appearance.toggleStyle, appearance.uiFont, appearance.blur, appearance.seeThrough, appearance.glassOpacity);
		add(ambientRows, appearance.ambient, appearance.ambientMode, appearance.ambientPrimary, appearance.ambientSecondary,
				appearance.ambientIntensity, appearance.ambientOpacity, appearance.ambientRadius, appearance.ambientAnimation);
		add(moduleRows, appearance.showDescriptions, appearance.iconStyle);
		add(hudRows, appearance.hudFont, appearance.hudText, appearance.hudBackground, appearance.hudRadius, appearance.hudShadow);
		this.reset = new Button(() -> Lang.t("nocturne.appearance.reset"), Icons.ROTATE_CCW, Button.Style.SECONDARY, () -> {
			appearance.resetToDefault();
			screen.nocturne().notifications().push(Lang.t("nocturne.appearance.title"), Lang.t("nocturne.appearance.reset.done"), Icons.PALETTE, Theme.accent());
		});
		this.previewToggle = new Toggle(() -> previewState, v -> previewState = v);
	}

	private static void add(List<SettingRow> list, Setting<?>... settings) {
		for (Setting<?> s : settings) list.add(new SettingRow(s));
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.appearance.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.appearance");
	}

	@Override
	public float headerActionsWidth() {
		return reset.preferredWidth();
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		float w = reset.preferredWidth();
		reset.bounds(right - w, y, w, h);
		screen.draw(g, reset);
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		float previewW = Math.max(190, Math.min(240, w * 0.36f));
		float listW = w - previewW - 18;
		boolean compact = appearance.compact();

		scroll.viewport(x - 4, y, listW + 8, h);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, y, listW + 8, h);
		float cy = y - offset;

		cy = section(g, Lang.t("nocturne.appearance.section.palette"), x, cy, listW);
		float px = x;
		float py = cy;
		float chipW = 86, chipH = 30, gap = 8;
		for (PresetChip chip : presets) {
			if (px + chipW > x + listW) {
				px = x;
				py += chipH + gap;
			}
			chip.bounds(px, py, chipW, chipH);
			screen.draw(g, chip);
			px += chipW + gap;
		}
		cy = py + chipH + 12;

		cy = section(g, Lang.t("nocturne.appearance.section.accent"), x, cy, listW);
		float sx = x;
		for (Swatch swatch : swatches) {
			swatch.bounds(sx, cy, 22, 22);
			screen.draw(g, swatch);
			sx += 28;
		}
		cy += 30;

		cy = section(g, Lang.t("nocturne.appearance.section.interface"), x, cy, listW);
		cy = rows(g, interfaceRows, x, cy, listW, compact, mx, my);
		cy = section(g, Lang.t("nocturne.appearance.section.ambient"), x, cy, listW);
		cy = rows(g, ambientRows, x, cy, listW, compact, mx, my);
		cy = section(g, Lang.t("nocturne.appearance.section.modules"), x, cy, listW);
		cy = rows(g, moduleRows, x, cy, listW, compact, mx, my);
		cy = section(g, Lang.t("nocturne.appearance.section.hud"), x, cy, listW);
		cy = rows(g, hudRows, x, cy, listW, compact, mx, my);
		screen.popClip(g);
		scroll.setContentHeight(cy + offset - y + 8);
		scroll.end(g, mx, my);

		renderPreview(g, x + listW + 18, y, previewW, h);
	}

	private float section(GuiGraphics g, String title, float x, float y, float w) {
		String upper = title.toUpperCase(Locale.ROOT);
		Text.drawTracked(g, upper, FontRole.SMALL, x, y + 4, Theme.TEXT_MUTED, 1.2f);
		float tw = Text.trackedWidth(upper, FontRole.SMALL, 1.2f);
		Render2D.sectionRule(g, x + tw + 8, y + 6.5f, w - tw - 8);
		return y + 16;
	}

	private float rows(GuiGraphics g, List<SettingRow> list, float x, float y, float w, boolean compact, double mx, double my) {
		for (SettingRow row : list) {
			if (!row.setting.isVisible()) continue;
			row.render(g, x, y, w, compact, mx, my);
			screen.draw(g, row.control);
			y += row.height(compact);
		}
		return y + 6;
	}

	/** A small composition using the real components, so it shows exactly what the settings produce. */
	private void renderPreview(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glassCard(g, x, y, w, h, 10);
		float ix = x + 14, iw = w - 28;
		Text.drawTracked(g, Lang.t("nocturne.appearance.preview").toUpperCase(Locale.ROOT), FontRole.SMALL, ix, y + 14, Theme.TEXT_MUTED, 1.2f);
		float cy = y + 30;

		// A module row as it appears in the lists.
		boolean compact = appearance.compact();
		boolean desc = appearance.showDescriptions.value();
		float rowH = desc ? (compact ? 32 : 38) : (compact ? 24 : 28);
		Render2D.roundRect(g, ix, cy, iw, rowH, 8, Theme.SURFACE_ELEVATED);
		boolean mono = appearance.iconStyle.value() == Appearance.IconStyle.MONOCHROME;
		// Same anatomy as ModulesPage rows.
		Text.icon(g, Icons.CROSSHAIR, FontRole.ICONS, ix + 20, cy + rowH / 2f, previewState ? (mono ? Theme.TEXT_PRIMARY : Theme.accent()) : Theme.TEXT_MUTED);
		float tx = ix + 40;
		float textW = iw - 40 - Toggle.WIDTH - 16;
		if (desc) {
			float top = cy + (rowH - Text.capHeight(FontRole.MEDIUM) - 5 - Text.capHeight(FontRole.SMALL)) / 2f;
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.module.crosshair"), FontRole.MEDIUM, textW), FontRole.MEDIUM, tx, top, Theme.TEXT_PRIMARY);
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.module.crosshair.desc"), FontRole.SMALL, textW), FontRole.SMALL, tx, top + Text.capHeight(FontRole.MEDIUM) + 5, Theme.TEXT_SECONDARY);
		} else {
			Text.drawMiddle(g, Lang.t("nocturne.module.crosshair"), FontRole.MEDIUM, tx, cy, rowH, Theme.TEXT_PRIMARY);
		}
		previewToggle.bounds(ix + iw - 8 - Toggle.WIDTH, cy + (rowH - 16) / 2f, Toggle.WIDTH, 16);
		screen.draw(g, previewToggle);
		cy += rowH + 14;

		// Typography sample.
		Text.draw(g, Lang.t("nocturne.appearance.preview.title"), FontRole.TITLE, ix, cy, Theme.TEXT_PRIMARY);
		cy += Text.capHeight(FontRole.TITLE) + 8;
		for (String line : Text.wrap(Lang.t("nocturne.appearance.preview.body"), FontRole.BODY, iw)) {
			Text.draw(g, line, FontRole.BODY, ix, cy, Theme.TEXT_SECONDARY);
			cy += 11;
		}
		cy += 12;

		// HUD sample over a stylised world backdrop.
		Text.drawTracked(g, Lang.t("nocturne.appearance.section.hud").toUpperCase(Locale.ROOT), FontRole.SMALL, ix, cy, Theme.TEXT_MUTED, 1.2f);
		cy += 12;
		float sceneH = Math.min(70, y + h - cy - 14);
		if (sceneH < 30) return;
		// A flat, muted stand-in for the game world behind the HUD.
		Render2D.roundRect(g, ix, cy, iw, sceneH, 6, 0xFF2F3A4E);
		float pad = 4;
		String label = Lang.t("nocturne.hud.label.fps");
		String value = "144";
		Appearance.HudFont font = appearance.hudFont.value();
		float lw, vw, capH;
		if (font == Appearance.HudFont.MINECRAFT) {
			var mcFont = Minecraft.getInstance().font;
			lw = mcFont.width(label);
			vw = mcFont.width(value);
			capH = 7;
		} else {
			FontRole role = font == Appearance.HudFont.GEIST_MONO ? FontRole.MONO_HUD : FontRole.HUD;
			lw = Text.width(label, role);
			vw = Text.width(value, role);
			capH = Text.capHeight(role);
		}
		float bw = lw + 4 + vw + pad * 2 + 4;
		float bh = capH + pad * 2 + 4;
		float bx = ix + 8, by = cy + 8;
		Render2D.roundRect(g, bx, by, bw, bh, appearance.hudRadius.floatValue(), appearance.hudBackground.argb());
		int text = appearance.hudText.argb();
		float tyy = by + (bh - capH) / 2f;
		if (font == Appearance.HudFont.MINECRAFT) {
			var mcFont = Minecraft.getInstance().font;
			g.drawString(mcFont, Component.literal(label), Math.round(bx + pad + 2), Math.round(tyy), Colors.withAlpha(text, 0.6f), appearance.hudShadow.value());
			g.drawString(mcFont, Component.literal(value), Math.round(bx + pad + 2 + lw + 4), Math.round(tyy), text, appearance.hudShadow.value());
		} else {
			FontRole role = font == Appearance.HudFont.GEIST_MONO ? FontRole.MONO_HUD : FontRole.HUD;
			if (appearance.hudShadow.value()) Text.draw(g, label + " " + value, role, bx + pad + 2.5f, tyy + 0.5f, 0x88000000);
			Text.draw(g, label, role, bx + pad + 2, tyy, Colors.withAlpha(text, 0.6f));
			Text.draw(g, value, role, bx + pad + 2 + lw + 4, tyy, text);
		}
	}

	/** One accent preset. */
	private final class Swatch extends Widget {
		private final int color;

		Swatch(int color) {
			this.color = color;
		}

		private boolean selected() {
			return (appearance.accent.argb() & 0xFFFFFF) == (color & 0xFFFFFF);
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			if (selected()) Render2D.ring(g, x + w / 2f, y + h / 2f, w / 2f, Theme.TEXT_PRIMARY);
			float r = w / 2f - (selected() ? 3.5f : 2.5f - hv);
			Render2D.circle(g, x + w / 2f, y + h / 2f, r, color);
			if (focused) Render2D.focusRing(g, x, y, w, h, w / 2f, Theme.accent());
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
			appearance.accent.set(color);
		}
	}

	/** A palette preset: a rounded pill with two colour dots and the preset's name. */
	private final class PresetChip extends Widget {
		private final dev.nocturne.client.ui.theme.ThemePreset preset;

		PresetChip(dev.nocturne.client.ui.theme.ThemePreset preset) {
			this.preset = preset;
		}

		private boolean selected() {
			return appearance.theme.value() == preset;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			boolean sel = selected();
			int fill = sel ? Colors.withAlpha(Theme.accent(), 0.16f)
					: Colors.mix(Theme.SURFACE, Theme.SURFACE_HOVER, hv);
			int outline = sel ? Theme.accent() : Colors.withAlpha(Theme.BORDER, 0.8f);
			Render2D.roundRect(g, x, y, w, h, 8, fill);
			Render2D.roundOutline(g, x, y, w, h, 8, outline);
			float dotY = y + h / 2f;
			Render2D.circle(g, x + 10, dotY, 4.5f, preset.accent);
			Render2D.circle(g, x + 19, dotY, 4.5f, preset.secondary);
			String label = Lang.t(dev.nocturne.client.module.setting.EnumSetting.labelKey(preset));
			int textColor = sel ? Theme.TEXT_PRIMARY : Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv);
			Text.drawMiddle(g, label, FontRole.SMALL, x + 30, y, h, textColor);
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
			appearance.theme.set(preset);
		}
	}
}
