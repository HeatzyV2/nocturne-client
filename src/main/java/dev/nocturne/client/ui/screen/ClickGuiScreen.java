package dev.nocturne.client.ui.screen;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.navigation.Nav;
import dev.nocturne.client.ui.navigation.NavItem;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.page.AppearancePage;
import dev.nocturne.client.ui.screen.page.KeybindsPage;
import dev.nocturne.client.ui.screen.page.ModulesPage;
import dev.nocturne.client.ui.screen.page.OverviewPage;
import dev.nocturne.client.ui.screen.page.Page;
import dev.nocturne.client.ui.screen.page.ProfilesPage;
import dev.nocturne.client.ui.screen.page.SettingsPage;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Nocturne ClickGUI: a sidebar with the official mark and navigation, an editorial header, and the page.
 * Global search is always available (Ctrl+F, or just start typing).
 */
public final class ClickGuiScreen extends NocturneScreen {
	public static final float SIDEBAR = 172;
	private static final float RADIUS = 12;
	private static Nav lastNav = Nav.OVERVIEW;

	private final Nocturne nocturne = Nocturne.get();
	private final Map<Nav, Page> pages = new EnumMap<>(Nav.class);
	private final Map<Nav, NavItem> navItems = new EnumMap<>(Nav.class);
	private final TextField search;
	private final IconButton close;
	private final ModulesPage searchPage;
	private Nav nav;
	private Page page;
	/** Page transition: content fades in and settles 6 units upwards whenever the page changes. */
	private final dev.nocturne.client.ui.animation.Anim pageAnim = new dev.nocturne.client.ui.animation.Anim(1, 15);
	private Page shownPage;

	public ClickGuiScreen(Screen parent) {
		super(Component.literal("Nocturne"), parent);
		for (Nav n : Nav.values()) navItems.put(n, new NavItem(n, () -> nav == n && !searching(), this::navigate));
		search = new TextField(40, c -> true).placeholder(Lang.t("nocturne.search.placeholder")).icon(Icons.SEARCH)
				.onChange(this::onSearchChanged)
				.onCancel(this::clearSearch);
		close = new IconButton(Icons.X, () -> Lang.t("nocturne.action.close"), this::onClose);
		searchPage = new ModulesPage(this, ModulesPage.Mode.SEARCH, null);
		navigate(lastNav);
	}

	private void onSearchChanged(String text) {
		if (!text.isBlank()) searchPage.onOpen();
	}

	private void clearSearch() {
		search.setText("");
	}

	// ------------------------------------------------------------------ navigation

	public void navigate(Nav target) {
		if (page != null) page.onClose();
		nav = target;
		lastNav = target;
		page = pages.computeIfAbsent(target, this::createPage);
		page.onOpen();
		if (search != null) search.setText("");
	}

	/** Navigate to a module's page and select it. */
	public void openModule(Module module) {
		Nav target = switch (module.category()) {
			case COMBAT -> Nav.COMBAT;
			case VISUAL -> Nav.VISUAL;
			case UTILITY -> Nav.UTILITY;
			case CRYSTAL_PVP -> Nav.CRYSTAL_PVP;
			case ANCHOR_PVP -> Nav.ANCHOR_PVP;
		};
		navigate(target);
		if (page instanceof ModulesPage modulesPage) modulesPage.select(module);
	}

	private Page createPage(Nav n) {
		return switch (n) {
			case OVERVIEW -> new OverviewPage(this);
			case COMBAT -> new ModulesPage(this, ModulesPage.Mode.CATEGORY, ModuleCategory.COMBAT);
			case VISUAL -> new ModulesPage(this, ModulesPage.Mode.CATEGORY, ModuleCategory.VISUAL);
			case UTILITY -> new ModulesPage(this, ModulesPage.Mode.CATEGORY, ModuleCategory.UTILITY);
			case CRYSTAL_PVP -> new ModulesPage(this, ModulesPage.Mode.CATEGORY, ModuleCategory.CRYSTAL_PVP);
			case ANCHOR_PVP -> new ModulesPage(this, ModulesPage.Mode.CATEGORY, ModuleCategory.ANCHOR_PVP);
			case HUD -> new ModulesPage(this, ModulesPage.Mode.HUD, null);
			case APPEARANCE -> new AppearancePage(this);
			case KEYBINDS -> new KeybindsPage(this);
			case PROFILES -> new ProfilesPage(this);
			case SETTINGS -> new SettingsPage(this);
			case RESOURCE_PACKS -> new dev.nocturne.client.ui.screen.page.ResourcePacksPage(this);
			case SKINS -> new dev.nocturne.client.ui.screen.page.SkinsPage(this);
			case CHAT -> new dev.nocturne.client.ui.screen.page.ChatPage(this);
		};
	}

	public boolean searching() {
		return search != null && !search.text().isBlank();
	}

	/** Sets the global search text (also used by the development self-test). */
	public void setQuery(String text) {
		search.setText(text);
		if (!text.isBlank()) searchPage.onOpen();
	}

	public String query() {
		return search.text();
	}

	private Page activePage() {
		return searching() ? searchPage : page;
	}

	/** Reports the outcome of a profile operation as a toast. */
	public void report(dev.nocturne.client.profile.ProfileManager.Result result) {
		String text = result.argument() == null ? Lang.t(result.messageKey()) : Lang.t(result.messageKey(), result.argument());
		nocturne.notifications().push(Lang.t(result.success() ? "nocturne.profile.title" : "nocturne.profile.error.title"), text,
				result.success() ? Icons.CHECK : Icons.ALERT, result.success() ? Theme.SUCCESS : Theme.DANGER);
	}

	/** The page on screen (self-test). */
	public Page currentPage() {
		return activePage();
	}

	public Nocturne nocturne() {
		return nocturne;
	}

	// ------------------------------------------------------------------ layout

	public float panelW() {
		return Math.max(660, Math.min(880, viewW - 48));
	}

	public float panelH() {
		return Math.max(376, Math.min(520, viewH - 48));
	}

	public float panelX() {
		return (viewW - panelW()) / 2f;
	}

	public float panelY() {
		return (viewH - panelH()) / 2f;
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		float open = openProgress;
		float pw = panelW(), ph = panelH();
		float px = panelX(), py = panelY();
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		// Opening: fade in while rising 8 units. A translation (no scaling) keeps text on the pixel grid.
		pose.translate(0, (1 - open) * 8);

		// Glass panel: accent light seeping from behind, a lit top edge and a faint white rim.
		float alpha = nocturne.appearance().panelAlpha();
		int accent = Theme.accent(), accent2 = Theme.accent2();
		Render2D.glow(g, px + pw * 0.22f, py + ph * 0.18f, pw * 0.55f, ph * 0.55f, Colors.withAlpha(accent, 0.22f * open));
		Render2D.glow(g, px + pw * 0.85f, py + ph * 0.9f, pw * 0.45f, ph * 0.45f, Colors.withAlpha(accent2, 0.14f * open));
		Render2D.roundRect(g, px, py, pw, ph, RADIUS, Colors.withAlpha(Theme.MIDNIGHT, alpha));
		Render2D.roundRectLeft(g, px, py, SIDEBAR, ph, RADIUS, Colors.withAlpha(0xFF0B0C15, alpha * 0.85f));
		// Aurora light pooling in the sidebar and the content header.
		pushClip(g, px, py, pw, ph);
		Render2D.glow(g, px + SIDEBAR * 0.3f, py + 20, SIDEBAR * 1.1f, 120, Colors.withAlpha(accent, 0.30f));
		Render2D.glow(g, px + SIDEBAR * 0.5f, py + ph, SIDEBAR * 1.2f, 90, Colors.withAlpha(accent2, 0.14f));
		Render2D.glow(g, px + SIDEBAR + (pw - SIDEBAR) * 0.72f, py, (pw - SIDEBAR) * 0.55f, 90, Colors.withAlpha(accent2, 0.12f));
		popClip(g);
		Render2D.hline(g, px + RADIUS, py, pw - RADIUS * 2, Colors.withAlpha(0xFFFFFFFF, 0.10f));
		Render2D.gradientV(g, px + SIDEBAR, py + 18, 1, ph - 36, Colors.withAlpha(accent, 0.35f), Colors.withAlpha(0xFFFFFFFF, 0.05f));
		Render2D.roundOutline(g, px, py, pw, ph, RADIUS, Colors.withAlpha(0xFFFFFFFF, 0.09f));

		renderSidebar(g, px, py, ph);
		renderContent(g, px + SIDEBAR, py, pw - SIDEBAR, ph, mx, my);
		pose.popMatrix();
	}

	private void renderSidebar(GuiGraphics g, float px, float py, float ph) {
		// Official mark, never altered: drawn from the original file at its own aspect ratio.
		Render2D.glow(g, px + 33, py + 35, 30, Colors.withAlpha(Theme.accent(), 0.35f));
		Render2D.image(g, Render2D.LOGO, px + 18, py + 20, 30, 30, 0xFFFFFFFF);
		Text.drawTracked(g, "NOCTURNE", FontRole.SEMIBOLD, px + 56, py + 25, Theme.TEXT_PRIMARY, 1.7f);
		Text.drawTracked(g, "CLIENT", FontRole.SMALL, px + 56, py + 38, Theme.TEXT_SECONDARY, 2.2f);

		boolean compact = nocturne.appearance().compact();
		float itemH = compact ? 21 : 24;
		float gap = compact ? 2 : 3;
		float y = py + 72;
		// Shrink the entries on short windows so the last one never runs into the footer.
		float room = ph - 72 - 18 - 34;
		int count = Nav.values().length;
		if (count * (itemH + gap) > room) {
			itemH = Math.max(17, room / count - gap);
		}
		int conflicts = nocturne.keybinds().registry().conflictCount();
		navItems.get(Nav.KEYBINDS).setBadge(conflicts > 0 ? Integer.toString(conflicts) : null);
		int unread = dev.nocturne.client.online.ChatService.get().totalUnread();
		navItems.get(Nav.CHAT).setBadge(unread > 0 ? (unread > 99 ? "99+" : Integer.toString(unread)) : null, Theme.accent());
		for (Nav n : Nav.values()) {
			if (n == Nav.APPEARANCE) {
				y += 8;
				Render2D.hline(g, px + 22, y, SIDEBAR - 44, Colors.withAlpha(0xFFFFFFFF, 0.07f));
				y += 10;
			}
			NavItem item = navItems.get(n);
			item.bounds(px + 12, y, SIDEBAR - 24, itemH);
			draw(g, item);
			y += itemH + gap;
		}

		// Footer: version and save state
		float fy = py + ph - 26;
		boolean dirty = nocturne.config().isDirty();
		Render2D.circle(g, px + 24, fy + 3, 2, dirty ? Theme.WARNING : Theme.accent());
		Text.draw(g, "v" + nocturne.version(), FontRole.SMALL, px + 31, fy, Theme.TEXT_SECONDARY);
		String profile = Text.ellipsize(nocturne.profiles().active(), FontRole.SMALL, 80);
		Text.drawRight(g, profile, FontRole.SMALL, px + SIDEBAR - 18, fy, Theme.TEXT_MUTED);
	}

	private void renderContent(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		Page current = activePage();
		if (current != shownPage) {
			if (shownPage != null) pageAnim.snap(0);
			shownPage = current;
		}
		float pageT = pageAnim.update(1f);
		float padX = 26;
		float cx = x + padX;
		float cw = w - padX - 22;
		float top = y + 22;

		// Header-right: search and close (always available)
		float searchW = 170;
		close.bounds(x + w - 22 - 20, top, 20, 20);
		draw(g, close);
		search.bounds(close.x - 8 - searchW, top, searchW, 20);
		draw(g, search);
		float actionsW = current.headerActionsWidth();
		if (actionsW > 0) current.renderHeaderActions(g, search.x - 10, top, 20);

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(0, (1 - pageT) * 6);
		float previousAlpha = Render2D.pushAlpha(pageT);
		float contentTop;
		if (current.customHeader()) {
			contentTop = top;
		} else {
			String eyebrow = current.eyebrow().toUpperCase(Locale.ROOT);
			Text.drawTracked(g, eyebrow, FontRole.SMALL, cx, top + 2, Colors.mix(Theme.TEXT_SECONDARY, Theme.accent(), 0.7f), 1.3f);
			Text.draw(g, current.title(), FontRole.TITLE, cx, top + 14, Theme.TEXT_PRIMARY);
			contentTop = top + 44;
		}
		current.render(g, cx, contentTop, cw, y + h - 20 - contentTop, mx, my);
		Render2D.setAlpha(previousAlpha);
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ input

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		return activePage().scroll(mx, my, amount);
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (event.hasControlDown() && event.key() == GLFW.GLFW_KEY_F) {
			focus(search);
			search.selectAll();
			return true;
		}
		if (event.hasControlDown() && event.key() >= GLFW.GLFW_KEY_1 && event.key() <= GLFW.GLFW_KEY_9) {
			navigate(Nav.values()[event.key() - GLFW.GLFW_KEY_1]);
			return true;
		}
		if (event.isEscape() && searching()) {
			search.setText("");
			return true;
		}
		if (activePage().key(event)) return true;
		// The ClickGUI key closes the interface again.
		var bind = nocturne.preferences().clickGuiKey.bind();
		if (bind.device() == dev.nocturne.client.keybind.Bind.Device.KEYBOARD && bind.code() == event.key() && focused() == null) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	protected boolean onChar(CharacterEvent event) {
		if (focused() == null && !searching() && page.typed(event)) return true;
		// Typing anywhere starts a search.
		if (focused() == null && Character.isLetterOrDigit(event.codepoint())) {
			focus(search);
			return search.charTyped(event);
		}
		return false;
	}

	@Override
	public void onFilesDrop(List<Path> files) {
		if (page instanceof ProfilesPage profilesPage) profilesPage.importFiles(files);
		else {
			navigate(Nav.PROFILES);
			if (page instanceof ProfilesPage profilesPage) profilesPage.importFiles(files);
		}
	}

	@Override
	public void onClose() {
		if (page != null) page.onClose();
		super.onClose();
	}
}
