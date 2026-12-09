package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/** Selection among a list of values, opening a floating list. Up/Down change the value directly when focused. */
public class Dropdown<T> extends Widget {
	private final Supplier<List<T>> options;
	private final Supplier<T> current;
	private final Consumer<T> setter;
	private final Function<T, String> label;

	public Dropdown(Supplier<List<T>> options, Supplier<T> current, Consumer<T> setter, Function<T, String> label) {
		this.options = options;
		this.current = current;
		this.setter = setter;
		this.label = label;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		UiHost host = UiHost.get();
		boolean open = host != null && host.overlay() instanceof ListOverlay<?> list && list.owner == this;
		int border = open ? Theme.accent() : Colors.mix(Theme.BORDER, 0xFF3A3C58, hv);
		Render2D.roundRectBordered(g, x, y, w, h, 6, Colors.mix(Theme.OBSIDIAN, Theme.SURFACE, hv), border, 0.5f);
		T value = current.get();
		String text = value == null ? "" : label.apply(value);
		Text.drawMiddle(g, Text.ellipsize(text, FontRole.MEDIUM, w - 28), FontRole.MEDIUM, x + 9, y, h, Theme.TEXT_PRIMARY);
		Text.icon(g, Icons.CHEVRON_DOWN, FontRole.ICONS_SMALL, x + w - 11, y + h / 2f, Theme.TEXT_SECONDARY);
		if (focused) Render2D.focusRing(g, x, y, w, h, 6, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		UiSounds.click();
		UiHost host = UiHost.get();
		if (host != null) {
			if (host.overlay() instanceof ListOverlay<?> list && list.owner == this) host.closeOverlay();
			else host.openOverlay(new ListOverlay<>(this));
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!focused) return false;
		List<T> list = options.get();
		int index = list.indexOf(current.get());
		if (event.key() == GLFW.GLFW_KEY_DOWN || event.key() == GLFW.GLFW_KEY_RIGHT) {
			setter.accept(list.get(Math.floorMod(index + 1, list.size())));
			return true;
		}
		if (event.key() == GLFW.GLFW_KEY_UP || event.key() == GLFW.GLFW_KEY_LEFT) {
			setter.accept(list.get(Math.floorMod(index - 1, list.size())));
			return true;
		}
		return false;
	}

	static final class ListOverlay<T> extends Overlay {
		private static final float ROW = 18;
		private static final int VISIBLE_ROWS = 10;
		private static final float PAD = 3;
		final Dropdown<T> owner;
		private final List<T> items;
		/** Scroll target and the smoothed value actually drawn, in units from the top of the list. */
		private float scroll;
		private float shown;

		ListOverlay(Dropdown<T> owner) {
			this.owner = owner;
			this.items = owner.options.get();
			float height = Math.min(items.size(), VISIBLE_ROWS) * ROW + PAD * 2;
			bounds(owner.x, owner.y + owner.h + 3, Math.max(owner.w, 90), height);
			// Open with the selected value in view (centred when the list is long).
			int index = items.indexOf(owner.current.get());
			if (index >= 0) scroll = clampScroll((index - (VISIBLE_ROWS - 1) / 2f) * ROW);
			shown = scroll;
		}

		private float maxScroll() {
			return Math.max(0, items.size() * ROW - (h - PAD * 2));
		}

		private float clampScroll(float value) {
			return Math.max(0, Math.min(maxScroll(), value));
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			shown += (scroll - shown) * 0.35f;
			if (Math.abs(scroll - shown) < 0.05f) shown = scroll;
			Render2D.roundRect(g, x - 1, y + 1, w + 2, h + 2, 8, 0x55000000);
			Render2D.roundRectBordered(g, x, y, w, h, 6, Theme.SURFACE, Theme.BORDER, 0.5f);
			T value = owner.current.get();
			boolean scrollable = maxScroll() > 0;
			float rowW = w - 6 - (scrollable ? 5 : 0);
			float top = y + PAD;
			float bottom = y + h - PAD;
			Render2D.clip(g, x, top, w, bottom - top);
			int first = Math.max(0, (int) (shown / ROW));
			for (int i = first; i < items.size(); i++) {
				float cy = top + i * ROW - shown;
				if (cy >= bottom) break;
				T item = items.get(i);
				boolean hovered = mx >= x && mx < x + w && my >= Math.max(cy, top) && my < Math.min(cy + ROW, bottom);
				boolean selected = item.equals(value);
				if (hovered) Render2D.roundRect(g, x + 3, cy, rowW, ROW, 5, Theme.SURFACE_ELEVATED);
				Text.drawMiddle(g, Text.ellipsize(owner.label.apply(item), FontRole.MEDIUM, rowW - 24), FontRole.MEDIUM, x + 10, cy, ROW,
						selected ? Theme.accent() : Theme.TEXT_PRIMARY);
				if (selected) Text.icon(g, Icons.CHECK, FontRole.ICONS_SMALL, x + 3 + rowW - 9, cy + ROW / 2f, Theme.accent());
			}
			Render2D.unclip(g);
			if (scrollable) {
				float track = bottom - top;
				float thumb = Math.max(14, track * track / (items.size() * ROW));
				float ty = top + (track - thumb) * (shown / maxScroll());
				Render2D.roundRect(g, x + w - 6, top, 3, track, 1.5f, Colors.withAlpha(Theme.BORDER, 0.6f));
				Render2D.roundRect(g, x + w - 6, ty, 3, thumb, 1.5f, Colors.mix(Theme.TEXT_MUTED, Theme.accent(), 0.35f));
			}
		}

		@Override
		public boolean mouseScrolled(double mx, double my, double amount) {
			if (maxScroll() <= 0) return true;
			scroll = clampScroll(scroll - (float) amount * ROW * 2);
			return true;
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (!contains(mx, my)) return false;
			if (my < y + PAD || my >= y + h - PAD) return true;
			int index = (int) ((my - y - PAD + shown) / ROW);
			if (index >= 0 && index < items.size()) {
				UiSounds.click();
				owner.setter.accept(items.get(index));
				UiHost host = UiHost.get();
				if (host != null) host.closeOverlay();
			}
			return true;
		}

		@Override
		public boolean keyPressed(KeyEvent event) {
			if (event.isEscape()) {
				UiHost host = UiHost.get();
				if (host != null) host.closeOverlay();
				return true;
			}
			return false;
		}
	}
}
