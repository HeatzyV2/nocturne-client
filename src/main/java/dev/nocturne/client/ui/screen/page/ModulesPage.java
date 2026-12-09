package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.KeybindManager;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.ScrollArea;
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
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Master/detail module browser used for the three categories, the HUD section and global search. Settings open
 * in the detail panel on the right: one coherent zone, no floating windows.
 */
public final class ModulesPage extends Page {
	public enum Mode { CATEGORY, HUD, SEARCH }

	private final Mode mode;
	private final ModuleCategory category;
	private final ScrollArea listScroll = new ScrollArea();
	private final Map<Module, ModuleRow> rows = new HashMap<>();
	private final Map<Module, ModuleDetail> details = new HashMap<>();
	private final Button openEditor;
	private Module selected;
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
		listScroll.reset();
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
		ModuleRow row = rows.get(module);
		if (row != null) listScroll.reveal(row.y - listScroll.y + listScroll.offset(), row.y - listScroll.y + listScroll.offset() + row.h);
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

		float listW = Math.max(232, Math.min(320, w * 0.47f));
		float detailX = x + listW + 16;
		float detailW = w - listW - 16;

		if (visible.isEmpty()) {
			Text.icon(g, Icons.SEARCH, FontRole.ICONS_LARGE, x + listW / 2f, y + 60, Theme.TEXT_MUTED);
			Text.drawCentered(g, Lang.t("nocturne.search.empty"), FontRole.MEDIUM, x + listW / 2f, y + 80, Theme.TEXT_SECONDARY);
			Text.drawCentered(g, Lang.t("nocturne.search.empty.hint"), FontRole.SMALL, x + listW / 2f, y + 94, Theme.TEXT_MUTED);
			return;
		}

		// List
		listScroll.viewport(x - 4, y, listW + 8, h);
		float offset = listScroll.offset();
		screen.pushClip(g, x - 4, y, listW + 8, h);
		float cy = y - offset;
		Appearance appearance = screen.nocturne().appearance();
		float rowH = appearance.showDescriptions.value() ? (appearance.compact() ? 32 : 38) : (appearance.compact() ? 24 : 28);
		for (Module module : visible) {
			ModuleRow row = rows.computeIfAbsent(module, ModuleRow::new);
			row.bounds(x, cy, listW, rowH);
			if (cy + rowH >= y && cy <= y + h) row.renderWithChildren(g, mx, my);
			cy += rowH + 2;
		}
		screen.popClip(g);
		listScroll.setContentHeight(cy + offset - y);
		listScroll.end(g, mx, my);

		// Detail
		if (selected != null) {
			ModuleDetail detail = details.computeIfAbsent(selected, m -> new ModuleDetail(screen, m));
			detail.render(g, detailX, y, detailW, h, mx, my);
		}
	}

	@Override
	public boolean scroll(double mx, double my, double amount) {
		if (listScroll.scroll(mx, my, amount)) return true;
		ModuleDetail detail = selected == null ? null : details.get(selected);
		return detail != null && detail.scroll(mx, my, amount);
	}

	@Override
	public boolean key(KeyEvent event) {
		if (screen.focused() != null || visible.isEmpty()) return false;
		int index = Math.max(0, visible.indexOf(selected));
		switch (event.key()) {
			case GLFW.GLFW_KEY_DOWN -> {
				select(visible.get(Math.min(visible.size() - 1, index + 1)));
				return true;
			}
			case GLFW.GLFW_KEY_UP -> {
				select(visible.get(Math.max(0, index - 1)));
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

	// ================================================================== row

	private final class ModuleRow extends Widget {
		private final Module module;
		private final Toggle toggle;
		private final IconButton star;

		ModuleRow(Module module) {
			this.module = module;
			this.toggle = new Toggle(module::isEnabled, module::setEnabled);
			this.star = new IconButton(Icons.STAR, () -> Lang.t(module.isFavorite() ? "nocturne.action.unfavorite" : "nocturne.action.favorite"),
					() -> module.setFavorite(!module.isFavorite())).activeWhen(module::isFavorite, Theme.WARNING);
		}

		void renderWithChildren(GuiGraphics g, double mx, double my) {
			screen.draw(g, this);
			float right = x + w - 10;
			if (module.isToggleable()) {
				toggle.bounds(right - Toggle.WIDTH, y + (h - 16) / 2f, Toggle.WIDTH, 16);
				screen.draw(g, toggle);
				right -= Toggle.WIDTH + 8;
			}
			if (hover.get() > 0.05f || module.isFavorite()) {
				star.bounds(right - 16, y + (h - 16) / 2f, 16, 16);
				screen.draw(g, star);
			}
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			boolean isSelected = module == selected;
			if (isSelected) {
				int accent = Theme.accent();
				Render2D.roundRect(g, x, y, w, h, 8, Colors.withAlpha(Theme.SURFACE, 0.8f));
				Render2D.gradientH(g, x + 2, y + 1, w * 0.5f, h - 2, Colors.withAlpha(accent, 0.10f), 0);
				Render2D.roundOutline(g, x, y, w, h, 8, Colors.withAlpha(accent, 0.30f));
			} else if (hv > 0) {
				Render2D.roundRect(g, x, y, w, h, 8, Colors.withAlpha(0xFFFFFFFF, 0.045f * hv));
			}
			boolean on = module.isEnabled() || !module.isToggleable();
			boolean mono = screen.nocturne().appearance().iconStyle.value() == Appearance.IconStyle.MONOCHROME;
			// The icon sits on the row itself; its colour alone tells whether the module is on.
			float iconBox = 20;
			float tx = x + 10;
			int iconColor = on && module.isToggleable() ? (mono ? Theme.TEXT_PRIMARY : Theme.accent()) : Theme.TEXT_MUTED;
			Text.icon(g, module.icon(), FontRole.ICONS, tx + iconBox / 2f, y + h / 2f, iconColor);

			float textX = tx + iconBox + 10;
			float reserved = (module.isToggleable() ? Toggle.WIDTH + 8 : 0) + 34;
			String bindText = module.toggleKey().bind().isBound() ? KeybindManager.displayName(module.toggleKey().bind()) : null;
			float chipW = bindText == null ? 0 : Text.width(bindText, FontRole.MONO_SMALL) + 10;
			float textW = w - (textX - x) - reserved - chipW;
			String name = Lang.t(module.nameKey());
			boolean showDesc = screen.nocturne().appearance().showDescriptions.value();
			if (showDesc) {
				float top = y + (h - Text.capHeight(FontRole.MEDIUM) - 5 - Text.capHeight(FontRole.SMALL)) / 2f;
				Text.draw(g, Text.ellipsize(name, FontRole.MEDIUM, textW), FontRole.MEDIUM, textX, top, Theme.TEXT_PRIMARY);
				String desc = Lang.t(module.descriptionKey());
				if (mode == Mode.SEARCH) desc = Lang.t(module.category().translationKey()) + " · " + desc;
				Text.draw(g, Text.ellipsize(desc, FontRole.SMALL, textW), FontRole.SMALL, textX, top + Text.capHeight(FontRole.MEDIUM) + 5, Theme.TEXT_SECONDARY);
			} else {
				Text.drawMiddle(g, Text.ellipsize(name, FontRole.MEDIUM, textW), FontRole.MEDIUM, textX, y, h, Theme.TEXT_PRIMARY);
			}
			if (bindText != null) {
				float chipX = x + w - reserved - chipW + 6;
				Render2D.roundRect(g, chipX, y + (h - 12) / 2f, chipW, 12, 4, Theme.OBSIDIAN);
				Text.drawMiddle(g, bindText, FontRole.MONO_SMALL, chipX + 5, y + (h - 12) / 2f, 12, Theme.TEXT_SECONDARY);
			}
			if (focused) Render2D.focusRing(g, x, y, w, h, 8, Theme.accent());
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
			if (button == 0) selected = module;
			else if (button == 1 && module.isToggleable()) module.toggle();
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
