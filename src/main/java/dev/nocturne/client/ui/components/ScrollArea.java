package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;

/** Smooth vertical scrolling for a clipped viewport, with a slim auto-hiding scrollbar. */
public final class ScrollArea {
	private final Anim offset = new Anim(0, 20);
	private final Anim barVisibility = new Anim(0, 8);
	private float target;
	private float contentHeight;
	public float x, y, w, h;
	private long lastScroll;

	public void viewport(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
	}

	public void setContentHeight(float contentHeight) {
		this.contentHeight = contentHeight;
		target = clamp(target);
	}

	private float clamp(float v) {
		return Math.max(0, Math.min(Math.max(0, contentHeight - h), v));
	}

	/** Current offset (animated). Content should be drawn at {@code y - offset()}. */
	public float offset() {
		return offset.update(target);
	}

	public boolean contains(double mx, double my) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public boolean scroll(double mx, double my, double amount) {
		if (!contains(mx, my) || contentHeight <= h) return false;
		target = clamp(target - (float) amount * 28);
		lastScroll = System.currentTimeMillis();
		return true;
	}

	public void reset() {
		target = 0;
		offset.snap(0);
	}

	/** Whether the view is (about) at the bottom of the content. */
	public boolean atEnd() {
		return target >= Math.max(0, contentHeight - h) - 6;
	}

	/** Jumps to the bottom without animation (a chat opening on its latest messages). */
	public void snapToEnd() {
		target = Math.max(0, contentHeight - h);
		offset.snap(target);
	}

	/** Scrolls smoothly to the bottom. */
	public void revealEnd() {
		target = Math.max(0, contentHeight - h);
	}

	/** Makes [top, bottom] (content coordinates) visible. */
	public void reveal(float top, float bottom) {
		if (top < target) target = clamp(top - 6);
		else if (bottom > target + h) target = clamp(bottom - h + 6);
	}

	/** Draws the scrollbar. Call after the clipped content has been drawn and its clip popped. */
	public void end(GuiGraphics g, double mx, double my) {
		if (contentHeight <= h + 0.5f) return;
		boolean show = contains(mx, my) || System.currentTimeMillis() - lastScroll < 800;
		float vis = barVisibility.update(show);
		if (vis <= 0.01f) return;
		float barH = Math.max(16, h * h / contentHeight);
		float barY = y + (h - barH) * (offset.get() / (contentHeight - h));
		Render2D.roundRect(g, x + w - 3, barY, 2, barH, 1, Colors.withAlpha(Theme.TEXT_MUTED, 0.6f * vis));
	}
}
