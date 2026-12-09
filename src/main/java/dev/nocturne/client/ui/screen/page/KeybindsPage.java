package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.KeybindRegistry;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.KeybindButton;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.Segmented;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Every Nocturne binding in one table, grouped like the ClickGUI. Conflicts with other Nocturne bindings or with
 * vanilla controls are shown inline; nothing here ever rebinds a vanilla key.
 */
public final class KeybindsPage extends Page {
	private enum Filter { ALL, BOUND, CONFLICTS }

	private final KeybindRegistry registry;
	private final Map<KeybindRegistry.Entry, KeybindButton> buttons = new HashMap<>();
	private final Map<KeybindRegistry.Entry, IconButton> clearButtons = new HashMap<>();
	private final Segmented<Filter> filter;
	private final Button resetAll;
	private final ScrollArea scroll = new ScrollArea();
	private Filter current = Filter.ALL;
	private long resetArmedUntil;

	public KeybindsPage(ClickGuiScreen screen) {
		super(screen);
		this.registry = screen.nocturne().keybinds().registry();
		this.filter = new Segmented<>(List.of(Filter.values()), () -> current, v -> {
			current = v;
			scroll.reset();
		}, v -> Lang.t("nocturne.keybinds.filter." + v.name().toLowerCase(Locale.ROOT)));
		this.resetAll = new Button(() -> Lang.t(armed() ? "nocturne.keybinds.reset_all.confirm" : "nocturne.keybinds.reset_all"),
				Icons.ROTATE_CCW, Button.Style.GHOST, this::onResetAll);
	}

	private boolean armed() {
		return System.currentTimeMillis() < resetArmedUntil;
	}

	private void onResetAll() {
		if (!armed()) {
			resetArmedUntil = System.currentTimeMillis() + 3000;
			return;
		}
		resetArmedUntil = 0;
		for (KeybindRegistry.Entry entry : registry.entries()) entry.setting().reset();
		screen.nocturne().notifications().push(Lang.t("nocturne.nav.keybinds"), Lang.t("nocturne.keybinds.reset_all.done"), Icons.KEYBOARD, Theme.accent());
	}

	@Override
	public String eyebrow() {
		return Lang.t("nocturne.page.keybinds.eyebrow");
	}

	@Override
	public String title() {
		return Lang.t("nocturne.nav.keybinds");
	}

	@Override
	public float headerActionsWidth() {
		return resetAll.preferredWidth();
	}

	@Override
	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
		float w = resetAll.preferredWidth();
		resetAll.setStyle(armed() ? Button.Style.DANGER : Button.Style.GHOST);
		resetAll.bounds(right - w, y, w, h);
		screen.draw(g, resetAll);
	}

	@Override
	public void onOpen() {
		scroll.reset();
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		return scroll.scroll(mx, my, amount);
	}

	private Map<String, List<KeybindRegistry.Entry>> grouped() {
		Map<String, List<KeybindRegistry.Entry>> groups = new LinkedHashMap<>();
		for (KeybindRegistry.Entry entry : registry.entries()) {
			boolean bound = entry.setting().bind().isBound();
			if (current == Filter.BOUND && !bound) continue;
			if (current == Filter.CONFLICTS && registry.conflictsOf(entry).isEmpty()) continue;
			groups.computeIfAbsent(entry.groupKey(), k -> new ArrayList<>()).add(entry);
		}
		return groups;
	}

	@Override
	public void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		filter.bounds(x, y, 210, 20);
		screen.draw(g, filter);
		int conflicts = registry.conflictCount();
		String summary = conflicts == 0 ? Lang.t("nocturne.keybinds.no_conflicts")
				: conflicts == 1 ? Lang.t("nocturne.keybinds.conflict_one") : Lang.t("nocturne.keybinds.conflicts", conflicts);
		Render2D.circle(g, x + 224, y + 10, 2, conflicts == 0 ? Theme.SUCCESS : Theme.WARNING);
		Text.drawMiddle(g, summary, FontRole.SMALL, x + 231, y, 20, conflicts == 0 ? Theme.TEXT_SECONDARY : Theme.WARNING);
		float top = y + 30;
		float listH = h - 30;

		scroll.viewport(x - 4, top, w + 8, listH);
		float offset = scroll.offset();
		screen.pushClip(g, x - 4, top, w + 8, listH);
		float cy = top - offset;
		Map<String, List<KeybindRegistry.Entry>> groups = grouped();
		if (groups.isEmpty()) {
			Text.drawCentered(g, Lang.t("nocturne.keybinds.empty"), FontRole.BODY, x + w / 2f, cy + 30, Theme.TEXT_SECONDARY);
		}
		float rowH = screen.nocturne().appearance().compact() ? 28 : 32;
		for (Map.Entry<String, List<KeybindRegistry.Entry>> group : groups.entrySet()) {
			String title = Lang.t(group.getKey()).toUpperCase(Locale.ROOT);
			Text.drawTracked(g, title, FontRole.SMALL, x, cy + 6, Theme.TEXT_MUTED, 1.2f);
			float tw = Text.trackedWidth(title, FontRole.SMALL, 1.2f);
			Render2D.sectionRule(g, x + tw + 8, cy + 8.5f, w - tw - 8);
			cy += 18;
			// Each group sits on one glass card; rows are separated by hairlines instead of stripes.
			int count = group.getValue().size();
			float cardH = count * rowH + 4;
			if (cy + cardH >= top && cy <= top + listH) Render2D.glassCard(g, x, cy, w, cardH, 10);
			cy += 2;
			int index = 0;
			for (KeybindRegistry.Entry entry : group.getValue()) {
				if (cy + rowH >= top && cy <= top + listH) {
					if (index > 0) Render2D.hline(g, x + 10, cy, w - 20, 0x0DFFFFFF);
					boolean over = mx >= x && mx < x + w && my >= cy && my < cy + rowH && my >= top && my < top + listH;
					if (over)Render2D.roundRect(g, x + 3, cy + 1, w - 6, rowH - 2, 7, 0x0AFFFFFF);
					renderRow(g, entry, x, cy, w, rowH, false);
				}
				index++;
				cy += rowH;
			}
			cy += 2 + 10;
		}
		screen.popClip(g);
		scroll.setContentHeight(cy + offset - top);
		scroll.end(g, mx, my);
	}

	private void renderRow(GuiGraphics g, KeybindRegistry.Entry entry, float x, float y, float w, float h, boolean even) {
		List<KeybindRegistry.Conflict> conflicts = registry.conflictsOf(entry);
		String label = Lang.t(entry.labelKey());
		float buttonW = 104;
		float textW = w - buttonW - 44;
		if (conflicts.isEmpty()) {
			Text.drawMiddle(g, Text.ellipsize(label, FontRole.MEDIUM, textW), FontRole.MEDIUM, x + 10, y, h, Theme.TEXT_PRIMARY);
		} else {
			float top = y + (h - Text.capHeight(FontRole.MEDIUM) - 5 - Text.capHeight(FontRole.SMALL)) / 2f;
			Text.draw(g, Text.ellipsize(label, FontRole.MEDIUM, textW), FontRole.MEDIUM, x + 10, top, Theme.TEXT_PRIMARY);
			StringBuilder names = new StringBuilder();
			for (KeybindRegistry.Conflict c : conflicts) {
				if (!names.isEmpty()) names.append(", ");
				names.append(c.external() ? I18n.get(c.labelKey()) : Lang.t(c.labelKey()));
			}
			Text.icon(g, Icons.ALERT, FontRole.ICONS_SMALL, x + 14, top + Text.capHeight(FontRole.MEDIUM) + 5 + Text.capHeight(FontRole.SMALL) / 2f, Theme.WARNING);
			Text.draw(g, Text.ellipsize(Lang.t("nocturne.keybind.conflict", names.toString()), FontRole.SMALL, textW - 12), FontRole.SMALL,
					x + 22, top + Text.capHeight(FontRole.MEDIUM) + 5, Theme.WARNING);
		}
		KeybindButton button = buttons.computeIfAbsent(entry, e -> new KeybindButton(e.setting()));
		button.setConflict(!conflicts.isEmpty());
		button.bounds(x + w - buttonW - 30, y + (h - 18) / 2f, buttonW, 18);
		screen.draw(g, button);
		IconButton clear = clearButtons.computeIfAbsent(entry, e -> new IconButton(Icons.X, () -> Lang.t("nocturne.keybind.clear"), () -> e.setting().clear()));
		clear.setEnabled(entry.setting().bind().isBound());
		clear.bounds(x + w - 24, y + (h - 18) / 2f, 18, 18);
		if (clear.isEnabled()) screen.draw(g, clear);
	}
}
