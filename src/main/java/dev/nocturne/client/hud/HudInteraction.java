package dev.nocturne.client.hud;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Mouse editing of HUD elements, shared by the HUD editor screen and the chat: drag to move (with snapping to the
 * screen and to other elements), drag the bottom-right handle to resize, scroll to resize around the centre.
 * Everything here is in GUI coordinates.
 */
public final class HudInteraction {
	private static final float SNAP = 4f;
	/** Size of the resize handle's hit area, in GUI pixels. */
	private static final float HANDLE = 7f;

	private final HudManager hud;
	private final List<float[]> guides = new ArrayList<>();
	private HudModule dragged;
	private boolean resizing;
	private float offsetX, offsetY;
	private float startMouseX, startMouseY, startW, startH;
	private double startScale;

	public HudInteraction(HudManager hud) {
		this.hud = hud;
	}

	public HudModule dragged() {
		return dragged;
	}

	public boolean resizing() {
		return dragged != null && resizing;
	}

	/** Topmost enabled element under the point (the last drawn wins). */
	public HudModule elementAt(float gx, float gy) {
		List<HudModule> modules = hud.hudModules();
		for (int i = modules.size() - 1; i >= 0; i--) {
			HudModule module = modules.get(i);
			if (!module.isEnabled()) continue;
			HudElement el = module.hud();
			if (el.contains(gx, gy) || onHandle(el, gx, gy)) return module;
		}
		return null;
	}

	public boolean onHandle(HudElement el, float gx, float gy) {
		float x1 = el.boundsX() + el.boundsW(), y1 = el.boundsY() + el.boundsH();
		return gx >= x1 - HANDLE && gx <= x1 + 2 && gy >= y1 - HANDLE && gy <= y1 + 2;
	}

	/** Starts a move or a resize on the element under the point; returns it, or null when there is none. */
	public HudModule press(float gx, float gy) {
		HudModule hit = elementAt(gx, gy);
		if (hit == null) return null;
		HudElement el = hit.hud();
		dragged = hit;
		resizing = onHandle(el, gx, gy);
		offsetX = gx - el.boundsX();
		offsetY = gy - el.boundsY();
		startMouseX = gx;
		startMouseY = gy;
		startW = el.boundsW();
		startH = el.boundsH();
		startScale = el.scale.value();
		return hit;
	}

	public boolean drag(float gx, float gy, boolean snapping, int screenW, int screenH) {
		if (dragged == null) return false;
		HudElement el = dragged.hud();
		guides.clear();
		if (resizing) {
			// The top-left corner stays put and the handle follows the pointer.
			float ratio = Math.max((startW + gx - startMouseX) / startW, (startH + gy - startMouseY) / startH);
			el.scaleAround(startScale * ratio, 0f, 0f, screenW, screenH);
			return true;
		}
		float x = gx - offsetX, y = gy - offsetY;
		if (snapping) {
			x = snapAxis(x, el.boundsW(), screenW, true);
			y = snapAxis(y, el.boundsH(), screenH, false);
		}
		el.moveTo(x, y, screenW, screenH);
		return true;
	}

	public boolean release() {
		guides.clear();
		if (dragged == null) return false;
		dragged = null;
		return true;
	}

	public HudModule scroll(float gx, float gy, double amount, int screenW, int screenH) {
		if (amount == 0) return null;
		HudModule hit = elementAt(gx, gy);
		if (hit == null) return null;
		HudElement el = hit.hud();
		el.scaleAround(el.scale.value() + Math.signum(amount) * 0.05, 0.5f, 0.5f, screenW, screenH);
		return hit;
	}

	/** Snaps the start, centre or end of an element to the screen and to the other elements on one axis. */
	private float snapAxis(float pos, float size, float screenSize, boolean horizontal) {
		List<Float> targets = new ArrayList<>();
		targets.add(0f);
		targets.add(screenSize / 2f);
		targets.add(screenSize);
		for (HudModule other : hud.hudModules()) {
			if (other == dragged || !other.isEnabled()) continue;
			HudElement o = other.hud();
			float start = horizontal ? o.boundsX() : o.boundsY();
			float len = horizontal ? o.boundsW() : o.boundsH();
			targets.add(start);
			targets.add(start + len / 2f);
			targets.add(start + len);
		}
		float[] anchors = {0, size / 2f, size};
		float best = SNAP + 1;
		float result = pos;
		float line = -1;
		for (float target : targets) {
			for (float a : anchors) {
				float d = Math.abs(pos + a - target);
				if (d < best) {
					best = d;
					result = target - a;
					line = target;
				}
			}
		}
		if (line >= 0) guides.add(new float[]{horizontal ? 0 : 1, line});
		return result;
	}

	/**
	 * Frames, resize handles, the name/scale label of the active element and the snapping guides.
	 *
	 * @param selected element shown as selected (may be null)
	 */
	public void drawOverlay(GuiGraphics g, float gmx, float gmy, HudModule selected, boolean pointerFree,
							int screenW, int screenH, double guiScale) {
		float t = 1f / (float) guiScale;
		HudModule hovered = dragged != null ? dragged : pointerFree ? elementAt(gmx, gmy) : null;
		HudModule active = dragged != null ? dragged : hovered != null ? hovered : selected;
		for (HudModule module : hud.hudModules()) {
			if (!module.isEnabled()) continue;
			HudElement el = module.hud();
			if (el.boundsW() <= 0) continue;
			boolean on = module == active || module == selected;
			float x = el.boundsX(), y = el.boundsY(), w = el.boundsW(), h = el.boundsH();
			if (on) {
				Render2D.roundRect(g, x - 2, y - 2, w + 4, h + 4, 4, Colors.withAlpha(Theme.accent(), 0.10f));
				Render2D.roundOutline(g, x - 1.5f, y - 1.5f, w + 3, h + 3, 3.5f, Theme.accent());
				drawCorners(g, x - 1.5f, y - 1.5f, w + 3, h + 3, t);
			} else {
				Render2D.outline(g, x - t, y - t, w + 2 * t, h + 2 * t, t, Colors.withAlpha(Theme.TEXT_PRIMARY, 0.22f));
			}
			// Resize handle.
			float hs = on ? 5f : 3.5f;
			boolean handleHot = module == dragged ? resizing : pointerFree && dragged == null && onHandle(el, gmx, gmy);
			int hc = handleHot ? 0xFFFFFFFF : on ? Theme.accent() : Colors.withAlpha(Theme.TEXT_PRIMARY, 0.45f);
			Render2D.roundRect(g, x + w + 1.5f - hs, y + h + 1.5f - hs, hs, hs, 1.2f, hc);
		}
		int guideColor = Colors.withAlpha(Theme.accent2(), 0.9f);
		for (float[] guide : guides) {
			if (guide[0] == 0) Render2D.rect(g, guide[1] - t / 2f, 0, t, screenH, guideColor);
			else Render2D.rect(g, 0, guide[1] - t / 2f, screenW, t, guideColor);
		}
		if (active != null) drawLabel(g, active, screenH, guiScale);
	}

	private static void drawCorners(GuiGraphics g, float x, float y, float w, float h, float t) {
		float l = Math.min(6, Math.min(w, h) / 3f);
		float th = Math.max(t, 1f);
		int c = 0xFFFFFFFF;
		Render2D.rect(g, x - th / 2, y - th / 2, l, th, c);
		Render2D.rect(g, x - th / 2, y - th / 2, th, l, c);
		Render2D.rect(g, x + w - l + th / 2, y - th / 2, l, th, c);
		Render2D.rect(g, x + w - th / 2, y - th / 2, th, l, c);
		Render2D.rect(g, x - th / 2, y + h - th / 2, l, th, c);
		Render2D.rect(g, x - th / 2, y + h - l + th / 2, th, l, c);
	}

	/** "FPS  ·  100 %" chip above the element (below it when there is no room). */
	private void drawLabel(GuiGraphics g, HudModule module, int screenH, double guiScale) {
		HudElement el = module.hud();
		Text.setPixelRatio(guiScale);
		String name = Lang.t(module.nameKey());
		String pct = String.format(Locale.ROOT, "%d%%", Math.round(el.scale.value() * 100));
		float nw = Text.width(name, FontRole.MEDIUM), pw = Text.width(pct, FontRole.MONO_SMALL);
		float h = 13, w = 6 + 5 + 4 + nw + 8 + pw + 6;
		float x = el.boundsX() - 1.5f;
		float y = el.boundsY() - h - 5;
		if (y < 2) y = el.boundsY() + el.boundsH() + 5;
		if (y + h > screenH - 2) y = el.boundsY() + 2;
		Render2D.roundRect(g, x, y, w, h, 4, Colors.withAlpha(Theme.MIDNIGHT, 0.94f));
		Render2D.roundOutline(g, x, y, w, h, 4, Colors.withAlpha(Theme.accent(), 0.5f));
		Render2D.circle(g, x + 8, y + h / 2f, 2f, Theme.accent());
		Text.drawMiddle(g, name, FontRole.MEDIUM, x + 14, y, h, Theme.TEXT_PRIMARY);
		Text.drawMiddle(g, pct, FontRole.MONO_SMALL, x + w - 6 - pw, y, h, resizing() && module == dragged ? Theme.accent() : Theme.TEXT_SECONDARY);
	}
}
