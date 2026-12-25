package dev.nocturne.client.ui.screen;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.TextField;
import dev.nocturne.client.ui.navigation.Nav;
import dev.nocturne.client.ui.navigation.MoonDial;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.rendering.Stars;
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
 * The Nocturne menu. No window: the page floats over the world in the sky and the
 * {@link MoonDial} along the bottom leads everywhere. Global search is always available (Ctrl+F, or just start typing).
 */
public final class ClickGuiScreen extends NocturneScreen {
	private static final float RADIUS = 14;
	private static Nav lastNav = Nav.OVERVIEW;

	private final Nocturne nocturne = Nocturne.get();
	private final Map<Nav, Page> pages = new EnumMap<>(Nav.class);
	private final MoonDial dial;
	private final dev.nocturne.client.ui.animation.Anim lookX = new dev.nocturne.client.ui.animation.Anim(0, 3), lookY = new dev.nocturne.client.ui.animation.Anim(0, 3);
	private final TextField search;
	private final IconButton close;
	private final ModulesPage searchPage;
	private Nav nav;
	private Page page;
	/** Page transition: content fades in and comes closer whenever the page changes. */
	private final dev.nocturne.client.ui.animation.Anim pageAnim = new dev.nocturne.client.ui.animation.Anim(1, 15);
	private Page shownPage;

	public ClickGuiScreen(Screen parent) {
		super(Component.literal("Nocturne"), parent);
		dial = new MoonDial(this, () -> searching() ? null : nav, this::navigate);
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
			case COSMOS -> new dev.nocturne.client.ui.screen.page.CosmosPage(this);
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

	/** The page selected in the dial (self-test). */
	public Nav navForTest() {
		return nav;
	}

	/** Where a moon is, in Minecraft's own coordinates (self-test). */
	public float[] dialForTest(Nav target) {
		float[] at = dial.centre(target);
		return new float[]{(float) (at[0] * unit / guiScale()), (float) (at[1] * unit / guiScale())};
	}

	/** A press on a module of the open page (self-test). */
	public net.minecraft.client.input.MouseButtonEvent orbForTest(Module module, int button) {
		float[] at = ((ModulesPage) page).orbForTest(module);
		return new net.minecraft.client.input.MouseButtonEvent(at[0] * unit / guiScale(), at[1] * unit / guiScale(),
				new net.minecraft.client.input.MouseButtonInfo(button, 0));
	}

	public Nocturne nocturne() {
		return nocturne;
	}

	// ------------------------------------------------------------------ layout

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		// Out of a world the night landscape already has its own stars.
		if (minecraft.level != null) {
			Stars.dust(g, viewW, viewH, lookX.update((float) (mx / viewW - 0.5)), lookY.update((float) (my / viewH - 0.5)));
		}
		float margin = Math.max(16, viewW * 0.035f);
		// Modules spread over the whole sky; the other pages are easier to read in a narrower column.
		float w = Math.min(activePage() instanceof ModulesPage ? 1040 : 780, viewW - margin * 2);
		float y = 16;
		renderContent(g, (viewW - w) / 2, y, w, Math.min(600, viewH - y - MoonDial.HEIGHT - 6), mx, my);
		dial.render(g, viewW, viewH, openProgress);
	}

	private void renderContent(GuiGraphics g, float x, float y, float w, float h, double mx, double my) {
		Page current = activePage();
		if (current != shownPage) {
			if (shownPage != null) pageAnim.snap(0);
			shownPage = current;
		}
		float pageT = pageAnim.update(1f);

		// Header: always in place, so the search field never moves.
		float searchW = Math.min(180, w * 0.3f);
		close.bounds(x + w - 20, y + 1, 20, 20);
		draw(g, close);
		search.bounds(close.x - 8 - searchW, y, searchW, 22);
		draw(g, search);
		float actionsW = current.headerActionsWidth();
		if (actionsW > 0) current.renderHeaderActions(g, search.x - 8, y, 22);

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate(0, (1 - pageT) * 8 + (1 - openProgress) * 12);
		float previousAlpha = Render2D.pushAlpha(pageT);
		float titleW = w - searchW - 72 - (actionsW > 0 ? actionsW + 8 : 0);
		Render2D.image(g, Render2D.LOGO, x, y - 1, 25, 25, 0xFFFFFFFF);
		String line = (current.eyebrow() + "  ·  v" + nocturne.version() + "  ·  " + nocturne.profiles().active()).toUpperCase(Locale.ROOT);
		line = Text.ellipsize(line, FontRole.SMALL, titleW * 0.8f);
		float end = x + 33 + Text.drawTracked(g, line, FontRole.SMALL, x + 33, y - 1, Colors.mix(Theme.TEXT_SECONDARY, Theme.accent(), 0.5f), 1.0f);
		// Unsaved changes, written to disk a moment later.
		if (nocturne.config().isDirty()) Render2D.circle(g, end + 6, y + 1.5f, 2, Theme.WARNING);
		Text.draw(g, Text.ellipsize(current.title(), FontRole.TITLE, titleW), FontRole.TITLE, x + 33, y + 10, Theme.TEXT_PRIMARY);
		float top = y + 34, pageH = h - 34;
		if (current instanceof ModulesPage) {
			current.render(g, x, top, w, pageH, mx, my);
		} else {
			glass(g, x, top, w, pageH);
			current.render(g, x + 16, top + 16, w - 32, pageH - 32, mx, my);
		}
		Render2D.setAlpha(previousAlpha);
		pose.popMatrix();
	}

	private void glass(GuiGraphics g, float x, float y, float w, float h) {
		Render2D.glow(g, x + w / 2, y + h, w * 0.6f, 60, Colors.withAlpha(Theme.accent(), 0.22f));
		Render2D.roundRect(g, x, y, w, h, RADIUS, Colors.withAlpha(Theme.MIDNIGHT, nocturne.appearance().panelAlpha() * 0.8f));
		Render2D.roundOutline(g, x, y, w, h, RADIUS, Colors.withAlpha(0xFFFFFFFF, 0.12f));
		// Lit from below, by the moons.
		Render2D.gradientH(g, x + w * 0.2f, y + h - Render2D.pixel(g), w * 0.3f, Render2D.pixel(g), 0, Colors.withAlpha(Theme.accent2(), 0.8f));
		Render2D.gradientH(g, x + w * 0.5f, y + h - Render2D.pixel(g), w * 0.3f, Render2D.pixel(g), Colors.withAlpha(Theme.accent2(), 0.8f), 0);
	}

	/** The moons along the bottom are the only ones in this sky. */
	@Override
	protected void renderScene(GuiGraphics g, float px, float py) {
		NightScene.draw(g, width, height, px, py, 0, 0, 0.17f);
	}

	// ------------------------------------------------------------------ input

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		if (dial.contains(mx, my)) {
			dial.turn(amount > 0 ? -1 : 1);
			return true;
		}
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
