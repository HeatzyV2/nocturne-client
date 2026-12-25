package dev.nocturne.client.ui.screen;

import com.mojang.blaze3d.platform.Window;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.KeybindButton;
import dev.nocturne.client.ui.components.Overlay;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Base of Nocturne's full-screen interfaces.
 *
 * <p>Works in <em>interface units</em> independent of Minecraft's GUI scale: one unit is two physical pixels at
 * 100 % interface scale, reduced automatically when the window is too small. Widgets drawn through
 * {@link #draw(GuiGraphics, Widget)} are registered for the frame, which gives mouse and keyboard routing (and Tab
 * focus order) for free, in visual order, respecting clipping.</p>
 */
public abstract class NocturneScreen extends Screen implements UiHost {
	private static final float MIN_W = 660;
	private static final float MIN_H = 376;

	protected final Screen parent;
	protected float unit = 2f;
	protected float viewW, viewH;
	protected double mouseX, mouseY;
	private double guiScale = 1;

	private final List<Widget> frameWidgets = new ArrayList<>();
	private final List<float[]> frameClips = new ArrayList<>();
	private List<Widget> lastWidgets = new ArrayList<>();
	private List<float[]> lastClips = new ArrayList<>();
	private final List<float[]> clipStack = new ArrayList<>();
	private Overlay overlay;
	private Widget focusedWidget;
	private Widget dragging;
	private String tooltip;
	protected final Anim openAnim = new Anim(0, 13);
	/** Eased open/close progress of this frame: 0 = hidden, 1 = fully open. */
	protected float openProgress;
	private boolean closing;

	protected NocturneScreen(Component title, Screen parent) {
		super(title);
		this.parent = parent;
	}

	// ------------------------------------------------------------------ units

	private void updateUnits() {
		var window = minecraft.getWindow();
		guiScale = window.getGuiScale();
		float physW = window.getWidth();
		float physH = window.getHeight();
		unit = unit(window);
		viewW = physW / unit;
		viewH = physH / unit;
		mouseX = minecraft.mouseHandler.getScaledXPos(window) * guiScale / unit;
		mouseY = minecraft.mouseHandler.getScaledYPos(window) * guiScale / unit;
	}

	/** Physical pixels per interface unit. */
	static float unit(Window window) {
		// A multiple of half a pixel: font variants exist for exactly those ratios (glyphs then map
		// 1:1 to screen pixels), and whole-unit geometry lands on the pixel grid at least every other unit.
		float desired = Math.round(4f * Nocturne.get().appearance().uiScale.floatValue()) / 2f;
		float fit = (float) Math.floor(2f * Math.min(window.getWidth() / (MIN_W + 20), window.getHeight() / (MIN_H + 20))) / 2f;
		return Math.max(0.5f, Math.min(desired, fit));
	}

	/** Minecraft's GUI scale for this frame. */
	protected double guiScale() {
		return guiScale;
	}

	protected double toUnitsX(double guiX) {
		return guiX * guiScale / unit;
	}

	protected double toUnitsY(double guiY) {
		return guiY * guiScale / unit;
	}

	// ------------------------------------------------------------------ frame

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		UiHost.set(this);
		Anim.beginFrame();
		updateUnits();
		Text.setPixelRatio(unit);
		frameWidgets.clear();
		frameClips.clear();
		clipStack.clear();
		tooltip = null;

		openProgress = Math.max(0f, Math.min(1f, openAnim.update(closing ? 0f : 1f)));
		if (closing && openProgress <= 0.06f) {
			finishClose();
			return;
		}

		super.render(g, mx, my, partialTick); // background (and vanilla widgets, none here)

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale((float) (unit / guiScale), (float) (unit / guiScale));
		float previousAlpha = Render2D.pushAlpha(openProgress);
		try {
			renderUnits(g, mouseX, mouseY);
			if (overlay != null) {
				g.nextStratum();
				overlay.render(g, mouseX, mouseY);
			}
			if (tooltip != null) drawTooltip(g, tooltip, mouseX, mouseY);
		} finally {
			Render2D.setAlpha(previousAlpha);
		}
		pose.popMatrix();
		// Toasts sit above every Nocturne screen (the HUD layer skips them while one is open).
		g.nextStratum();
		Nocturne.get().notifications().render(g);
		dev.nocturne.client.ui.ChatToasts.render(g, unit);

		lastWidgets = new ArrayList<>(frameWidgets);
		lastClips = new ArrayList<>(frameClips);
	}

	/** Draw the interface in units. */
	protected abstract void renderUnits(GuiGraphics g, double mx, double my);

	/** Renders a widget and registers it for input this frame. */
	public void draw(GuiGraphics g, Widget widget) {
		widget.render(g, mouseX, mouseY);
		frameWidgets.add(widget);
		frameClips.add(clipStack.isEmpty() ? null : clipStack.getLast());
	}

	public void pushClip(GuiGraphics g, float x, float y, float w, float h) {
		float[] clip = {x, y, x + w, y + h};
		if (!clipStack.isEmpty()) {
			float[] parentClip = clipStack.getLast();
			clip = new float[]{Math.max(clip[0], parentClip[0]), Math.max(clip[1], parentClip[1]),
					Math.min(clip[2], parentClip[2]), Math.min(clip[3], parentClip[3])};
		}
		clipStack.add(clip);
		Render2D.clip(g, x, y, w, h);
	}

	public void popClip(GuiGraphics g) {
		if (!clipStack.isEmpty()) clipStack.removeLast();
		Render2D.unclip(g);
	}

	private void drawTooltip(GuiGraphics g, String text, double mx, double my) {
		g.nextStratum();
		float w = Text.width(text, FontRole.SMALL) + 12;
		float x = (float) Math.min(mx + 8, viewW - w - 4);
		float y = (float) my + 12;
		Render2D.roundRectBordered(g, x, y, w, 15, 5, Theme.SURFACE_ELEVATED, Theme.BORDER, 0.5f);
		Text.drawMiddle(g, text, FontRole.SMALL, x + 6, y, 15, Theme.TEXT_PRIMARY);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		if (minecraft.level == null) {
			renderScene(g, mx / (float) width - 0.5f, my / (float) height - 0.5f);
		}
		// Blur cannot be faded: while closing it is dropped halfway through, hidden by the fading panel.
		var appearance = Nocturne.get().appearance();
		boolean seeThrough = appearance.seeThrough.value();
		// See-through window: no blur and a lighter shade, so the world stays readable behind the panel.
		if (!seeThrough && minecraft.level != null && appearance.blur.value() && !dev.nocturne.client.core.PerformanceMode.active() && (!closing || openProgress > 0.5f)) renderBlurredBackground(g);
		// Out of a world the night scene is the backdrop: keep it visible rather than burying it in shade.
		float shade = seeThrough || minecraft.level == null ? 0.45f : 1f;
		g.fillGradient(0, 0, width, height, Colors.withAlpha(0xFF06060C, 0.60f * shade * openProgress), Colors.withAlpha(0xFF06060C, 0.78f * shade * openProgress));
	}

	/** The landscape behind this screen outside a world. */
	protected void renderScene(GuiGraphics g, float px, float py) {
		dev.nocturne.client.ui.rendering.NightScene.draw(g, width, height, px, py);
	}

	// ------------------------------------------------------------------ UiHost

	@Override
	public void openOverlay(Overlay overlay) {
		this.overlay = overlay;
	}

	@Override
	public void closeOverlay() {
		this.overlay = null;
	}

	@Override
	public Overlay overlay() {
		return overlay;
	}

	@Override
	public void focus(Widget widget) {
		if (focusedWidget == widget) return;
		Widget previous = focusedWidget;
		focusedWidget = widget;
		if (previous != null) previous.setFocused(false);
		if (widget != null) widget.setFocused(true);
	}

	@Override
	public Widget focused() {
		return focusedWidget;
	}

	@Override
	public void tooltip(String text) {
		this.tooltip = text;
	}

	@Override
	public boolean insideClip(double mx, double my) {
		if (clipStack.isEmpty()) return true;
		float[] c = clipStack.getLast();
		return mx >= c[0] && my >= c[1] && mx < c[2] && my < c[3];
	}

	// ------------------------------------------------------------------ input

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (closing) return true;
		double mx = toUnitsX(event.x());
		double my = toUnitsY(event.y());
		int button = event.button();
		if (KeybindButton.isListening()) {
			Widget f = focusedWidget;
			if (f instanceof KeybindButton kb && kb.mouseClicked(mx, my, button)) return true;
			KeybindButton.cancelListening();
		}
		if (overlay != null) {
			if (overlay.mouseClicked(mx, my, button)) {
				dragging = overlay;
				return true;
			}
			overlay.onOutsideClick();
			if (overlay == null) return true;
		}
		for (int i = lastWidgets.size() - 1; i >= 0; i--) {
			Widget widget = lastWidgets.get(i);
			float[] clip = lastClips.get(i);
			if (clip != null && !(mx >= clip[0] && my >= clip[1] && mx < clip[2] && my < clip[3])) continue;
			if (widget.mouseClicked(mx, my, button)) {
				dragging = widget;
				if (widget.focusable() && focusedWidget != widget && !(focusedWidget != null && isChildFocus(widget))) focus(widget);
				return true;
			}
		}
		focus(null);
		return onBackgroundClick(mx, my, button);
	}

	/** A widget may have moved focus to an inner field (slider numeric input) during its click. */
	private boolean isChildFocus(Widget widget) {
		return focusedWidget != widget && focusedWidget != null && focusedWidget.isFocused() && widget instanceof dev.nocturne.client.ui.components.Slider;
	}

	protected boolean onBackgroundClick(double mx, double my, int button) {
		return false;
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		double mx = toUnitsX(event.x());
		double my = toUnitsY(event.y());
		Widget target = dragging;
		dragging = null;
		if (target != null) return target.mouseReleased(mx, my, event.button());
		return false;
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		if (dragging != null) return dragging.mouseDragged(toUnitsX(event.x()), toUnitsY(event.y()), event.button());
		return false;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
		double mx = toUnitsX(x);
		double my = toUnitsY(y);
		if (overlay != null && overlay.contains(mx, my)) return overlay.mouseScrolled(mx, my, vertical);
		if (overlay != null) closeOverlay();
		return onScroll(mx, my, vertical);
	}

	protected boolean onScroll(double mx, double my, double amount) {
		return false;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (closing) {
			if (event.isEscape()) onClose();
			return true;
		}
		if (overlay != null && overlay.keyPressed(event)) return true;
		if (focusedWidget != null && focusedWidget.keyPressed(event)) return true;
		if (event.key() == GLFW.GLFW_KEY_TAB) {
			cycleFocus(event.hasShiftDown() ? -1 : 1);
			return true;
		}
		if (onKey(event)) return true;
		if (event.isEscape()) {
			if (overlay != null) {
				closeOverlay();
				return true;
			}
			if (focusedWidget != null) {
				focus(null);
				return true;
			}
			onClose();
			return true;
		}
		return false;
	}

	protected boolean onKey(KeyEvent event) {
		return false;
	}

	private void cycleFocus(int direction) {
		List<Widget> focusables = new ArrayList<>();
		for (Widget w : lastWidgets) if (w.focusable() && w.isEnabled()) focusables.add(w);
		if (focusables.isEmpty()) return;
		int index = focusables.indexOf(focusedWidget);
		int next = index < 0 ? (direction > 0 ? 0 : focusables.size() - 1) : Math.floorMod(index + direction, focusables.size());
		focus(focusables.get(next));
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (overlay != null && overlay.charTyped(event)) return true;
		if (focusedWidget != null && focusedWidget.charTyped(event)) return true;
		return onChar(event);
	}

	protected boolean onChar(CharacterEvent event) {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return Nocturne.get().preferences().pauseSingleplayer.value();
	}

	/**
	 * Starts the closing transition; the screen is replaced once it has faded out. Closing again while the
	 * transition runs (or with animations disabled) closes at once.
	 */
	@Override
	public void onClose() {
		KeybindButton.cancelListening();
		focus(null);
		overlay = null;
		if (closing || Anim.speed() <= 0f) {
			finishClose();
			return;
		}
		closing = true;
	}

	/** Whether the closing transition is running; input is ignored meanwhile. */
	protected boolean closing() {
		return closing;
	}

	private void finishClose() {
		closing = false;
		if (minecraft.screen == this) minecraft.setScreen(parent);
	}

	@Override
	public void removed() {
		UiHost.set(null);
		super.removed();
	}
}
