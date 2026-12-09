package dev.nocturne.client.hud;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.setting.Setting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.components.Button;
import dev.nocturne.client.ui.components.IconButton;
import dev.nocturne.client.ui.components.ScrollArea;
import dev.nocturne.client.ui.components.SettingRow;
import dev.nocturne.client.ui.components.Toggle;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.screen.NocturneScreen;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Live HUD editor. Elements are drawn exactly as in game (with preview data when there is nothing real to show)
 * and can be dragged with snapping to the screen centre, edges and other elements, scaled with the wheel, and
 * nudged with the arrow keys. The inspector edits the selected element's style. Changes are saved through the
 * regular debounced autosave.
 */
public final class HudEditorScreen extends NocturneScreen {
	private static final float INSPECTOR_W = 220;

	private final HudManager hud;
	private final HudInteraction interaction;
	private final Map<HudModule, List<SettingRow>> styleRows = new HashMap<>();
	private final Map<HudModule, Toggle> enableToggles = new HashMap<>();
	private final ScrollArea inspectorScroll = new ScrollArea();
	private final IconButton gridButton;
	private final IconButton snapButton;
	private final IconButton panelButton;
	private final Button done;
	private final Button resetSelected;

	private HudModule selected;
	private boolean showGrid;
	private boolean snapping = true;
	private boolean inspectorLeft;
	private boolean inspectorVisible = true;
	private int screenW, screenH;

	public HudEditorScreen(Screen parent) {
		super(Component.translatable("nocturne.hud.editor"), parent);
		this.hud = Nocturne.get().hud();
		this.interaction = new HudInteraction(hud);
		this.gridButton = new IconButton(Icons.GRID, () -> Lang.t("nocturne.hud.editor.grid"), () -> showGrid = !showGrid).activeWhen(() -> showGrid, Theme.accent());
		this.snapButton = new IconButton(Icons.TARGET, () -> Lang.t("nocturne.hud.editor.snap"), () -> snapping = !snapping).activeWhen(() -> snapping, Theme.accent());
		this.panelButton = new IconButton(Icons.SLIDERS, () -> Lang.t("nocturne.hud.editor.panel"), () -> inspectorVisible = !inspectorVisible).activeWhen(() -> inspectorVisible, Theme.accent());
		this.done = new Button(() -> Lang.t("nocturne.action.done"), Icons.CHECK, Button.Style.PRIMARY, this::onClose);
		this.resetSelected = new Button(() -> Lang.t("nocturne.hud.editor.reset"), Icons.ROTATE_CCW, Button.Style.GHOST, () -> {
			if (selected != null) selected.hud().resetLayout();
		});
	}

	@Override
	protected void init() {
		super.init();
		hud.setEditorOpen(true);
	}

	@Override
	public void removed() {
		hud.setEditorOpen(false);
		super.removed();
	}

	/** Development self-test only. */
	public void selectForTest(dev.nocturne.client.module.Module module) {
		if (module instanceof HudModule hud) selected = hud;
	}

	@Override
	public boolean isPauseScreen() {
		return true;
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		if (minecraft.level == null) {
			dev.nocturne.client.ui.rendering.NightScene.draw(g, width, height, 0f, 0f);
			g.fill(0, 0, width, height, 0x6006060C);
		} else {
			g.fill(0, 0, width, height, 0x3006060C);
		}
	}

	// ------------------------------------------------------------------ coordinates

	private float toGui(double units) {
		return (float) (units * unit / guiScale());
	}

	private float toUnits(float gui) {
		return (float) (gui * guiScale() / unit);
	}

	private boolean overChrome(double mx, double my) {
		if (my < 44) return true;
		if (!inspectorVisible) return false;
		float ix = inspectorX();
		return mx >= ix && mx < ix + INSPECTOR_W && my >= 52 && my < viewH - 12;
	}

	private float inspectorX() {
		return inspectorLeft ? 12 : viewW - INSPECTOR_W - 12;
	}

	// ------------------------------------------------------------------ render

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		screenW = minecraft.getWindow().getGuiScaledWidth();
		screenH = minecraft.getWindow().getGuiScaledHeight();
		Matrix3x2fStack pose = g.pose();

		// Back to GUI coordinates for the HUD itself.
		pose.pushMatrix();
		float back = (float) (guiScale() / unit);
		pose.scale(back, back);
		if (showGrid) drawGrid(g);
		Render2D.rect(g, screenW / 2f - 0.25f, 0, 0.5f, screenH, Colors.withAlpha(Theme.TEXT_PRIMARY, 0.06f));
		Render2D.rect(g, 0, screenH / 2f - 0.25f, screenW, 0.5f, Colors.withAlpha(Theme.TEXT_PRIMARY, 0.06f));
		float gmx = toGui(mx), gmy = toGui(my);
		HudContext ctx = hud.context();
		for (HudModule module : hud.hudModules()) {
			if (!module.isEnabled()) continue;
			if (minecraft.player != null) module.update(minecraft);
			if (minecraft.player == null || !module.hasContent(minecraft)) module.preview();
			module.hud().render(g, ctx, screenW, screenH, guiScale());
		}
		interaction.drawOverlay(g, gmx, gmy, selected, !overChrome(mx, my), screenW, screenH, guiScale());
		pose.popMatrix();
		Text.setPixelRatio(unit); // the HUD context changed it

		renderToolbar(g);
		if (inspectorVisible) renderInspector(g, mx, my);
		renderHints(g);
	}

	private void drawGrid(GuiGraphics g) {
		int step = 10;
		int color = Colors.withAlpha(Theme.TEXT_PRIMARY, 0.05f);
		float t = 1f / (float) guiScale();
		for (int x = step; x < screenW; x += step) Render2D.rect(g, x, 0, t, screenH, color);
		for (int y = step; y < screenH; y += step) Render2D.rect(g, 0, y, screenW, t, color);
	}

	private void renderToolbar(GuiGraphics g) {
		String title = Lang.t("nocturne.hud.editor");
		float titleW = Text.width(title, FontRole.SEMIBOLD);
		float doneW = done.preferredWidth();
		float w = 14 + 16 + 8 + titleW + 16 + 3 * 22 + 10 + doneW + 8;
		float x = (viewW - w) / 2f;
		float y = 10;
		float h = 28;
		Render2D.roundRectBordered(g, x, y, w, h, 10, Theme.MIDNIGHT, Theme.BORDER, 0.5f);
		Render2D.image(g, Render2D.LOGO, x + 12, y + 6, 16, 16, 0xFFFFFFFF);
		Text.drawMiddle(g, title, FontRole.SEMIBOLD, x + 36, y, h, Theme.TEXT_PRIMARY);
		float bx = x + 36 + titleW + 16;
		Render2D.vline(g, bx - 8, y + 7, h - 14, Theme.BORDER);
		for (IconButton b : new IconButton[]{gridButton, snapButton, panelButton}) {
			b.bounds(bx, y + 4, 20, 20);
			draw(g, b);
			bx += 22;
		}
		done.bounds(x + w - 4 - doneW, y + 4, doneW, 20);
		draw(g, done);
	}

	private void renderHints(GuiGraphics g) {
		String hint = Lang.t("nocturne.hud.editor.hint");
		float w = Text.width(hint, FontRole.SMALL) + 20;
		float x = (viewW - w) / 2f;
		float y = viewH - 26;
		Render2D.roundRect(g, x, y, w, 16, 8, Colors.withAlpha(Theme.MIDNIGHT, 0.85f));
		Text.drawMiddle(g, hint, FontRole.SMALL, x + 10, y, 16, Theme.TEXT_SECONDARY);
	}

	private void renderInspector(GuiGraphics g, double mx, double my) {
		float x = inspectorX();
		float y = 52;
		float w = INSPECTOR_W;
		float h = viewH - y - 40;
		Render2D.roundRectBordered(g, x, y, w, h, 12, Theme.MIDNIGHT, Theme.BORDER, 0.5f);
		inspectorScroll.viewport(x, y + 6, w, h - 12);
		float offset = inspectorScroll.offset();
		pushClip(g, x, y + 6, w, h - 12);
		float ix = x + 12, iw = w - 24;
		float cy = y + 10 - offset;

		Text.drawTracked(g, Lang.t("nocturne.hud.editor.elements").toUpperCase(), FontRole.SMALL, ix, cy + 2, Theme.TEXT_MUTED, 1.2f);
		cy += 14;
		for (HudModule module : hud.hudModules()) {
			boolean isSelected = module == selected;
			if (isSelected) Render2D.roundRect(g, ix - 4, cy, iw + 8, 20, 6, Theme.SURFACE);
			Text.icon(g, module.icon(), FontRole.ICONS_SMALL, ix + 5, cy + 10, module.isEnabled() ? Theme.accent() : Theme.TEXT_MUTED);
			Text.drawMiddle(g, Text.ellipsize(Lang.t(module.nameKey()), FontRole.BODY, iw - 50), FontRole.BODY, ix + 16, cy, 20,
					module.isEnabled() ? Theme.TEXT_PRIMARY : Theme.TEXT_SECONDARY);
			Toggle toggle = enableToggles.computeIfAbsent(module, m -> new Toggle(m::isEnabled, v -> {
				m.setEnabled(v);
				if (v) selected = m;
			}));
			toggle.bounds(ix + iw - Toggle.WIDTH, cy + 2, Toggle.WIDTH, 16);
			draw(g, toggle);
			cy += 21;
		}

		if (selected != null && selected.isEnabled()) {
			cy += 8;
			Render2D.hline(g, ix, cy, iw, Theme.BORDER);
			cy += 10;
			Text.drawTracked(g, Lang.t("nocturne.section.style").toUpperCase(), FontRole.SMALL, ix, cy, Theme.TEXT_MUTED, 1.2f);
			Text.drawRight(g, Text.ellipsize(Lang.t(selected.nameKey()), FontRole.SMALL, iw / 2f), FontRole.SMALL, ix + iw, cy, Theme.accent());
			cy += 12;
			List<SettingRow> rows = styleRows.computeIfAbsent(selected, m -> {
				List<SettingRow> list = new ArrayList<>();
				for (Setting<?> s : m.hud().settings.all()) if (!s.isHidden()) list.add(new SettingRow(s));
				return list;
			});
			// Narrow panel: label on one line, control below it (toggles stay inline).
			for (SettingRow row : rows) {
				if (!row.setting.isVisible()) continue;
				row.renderStacked(g, ix, cy, iw, mx, my);
				draw(g, row.control);
				cy += row.stackedHeight() + 4;
			}
			cy += 4;
			resetSelected.bounds(ix - 6, cy, resetSelected.preferredWidth(), 20);
			draw(g, resetSelected);
			cy += 26;
		}
		popClip(g);
		inspectorScroll.setContentHeight(cy + offset - (y + 6));
		inspectorScroll.end(g, mx, my);
	}

	// ------------------------------------------------------------------ input

	@Override
	protected boolean onBackgroundClick(double mx, double my, int button) {
		if (overChrome(mx, my)) return true;
		HudModule hit = interaction.elementAt(toGui(mx), toGui(my));
		if (hit == null) {
			selected = null;
			return false;
		}
		selected = hit;
		if (button == 0) {
			interaction.press(toGui(mx), toGui(my));
			// Mirror the element on the far side so the inspector never hides what is being edited.
			float cx = toUnits(hit.hud().boundsX() + hit.hud().boundsW() / 2f);
			inspectorLeft = cx > viewW / 2f;
		} else if (button == 1) {
			hit.hud().resetLayout();
		}
		return true;
	}

	@Override
	public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
		if (interaction.dragged() == null) return super.mouseDragged(event, dx, dy);
		return interaction.drag((float) event.x(), (float) event.y(), snapping && !hasShiftDownNow(), screenW, screenH);
	}

	@Override
	public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
		if (interaction.release()) return true;
		return super.mouseReleased(event);
	}

	private boolean hasShiftDownNow() {
		long window = minecraft.getWindow().handle();
		return GLFW.glfwGetKey(window, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
	}

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		if (inspectorVisible && mx >= inspectorX() && mx < inspectorX() + INSPECTOR_W) return inspectorScroll.scroll(mx, my, amount);
		HudModule hit = interaction.scroll(toGui(mx), toGui(my), amount, screenW, screenH);
		if (hit == null) return false;
		selected = hit;
		return true;
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		switch (event.key()) {
			case GLFW.GLFW_KEY_G -> {
				showGrid = !showGrid;
				return true;
			}
			case GLFW.GLFW_KEY_H -> {
				inspectorVisible = !inspectorVisible;
				return true;
			}
			default -> {
			}
		}
		if (selected == null || !selected.isEnabled()) return false;
		HudElement el = selected.hud();
		float step = event.hasShiftDown() ? 10 : 1;
		float dx = 0, dy = 0;
		switch (event.key()) {
			case GLFW.GLFW_KEY_LEFT -> dx = -step;
			case GLFW.GLFW_KEY_RIGHT -> dx = step;
			case GLFW.GLFW_KEY_UP -> dy = -step;
			case GLFW.GLFW_KEY_DOWN -> dy = step;
			case GLFW.GLFW_KEY_DELETE, GLFW.GLFW_KEY_BACKSPACE -> {
				el.resetLayout();
				return true;
			}
			default -> {
				return false;
			}
		}
		el.moveTo(el.boundsX() + dx, el.boundsY() + dy, screenW, screenH);
		return true;
	}
}
