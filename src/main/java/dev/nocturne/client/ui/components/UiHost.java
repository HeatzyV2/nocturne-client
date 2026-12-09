package dev.nocturne.client.ui.components;

/**
 * What widgets need from the screen hosting them: overlays (dropdowns, colour pickers), keyboard focus, key
 * capture, tooltips and the current clip region for hover tests. Implemented by Nocturne screens.
 */
public interface UiHost {
	void openOverlay(Overlay overlay);

	void closeOverlay();

	Overlay overlay();

	void focus(Widget widget);

	Widget focused();

	void tooltip(String text);

	/** Rectangle outside of which widgets must not react to the mouse (scroll area clipping). */
	boolean insideClip(double mx, double my);

	// ---------------------------------------------------------------- static access

	final class Holder {
		static UiHost current;

		private Holder() {
		}
	}

	static void set(UiHost host) {
		Holder.current = host;
	}

	static UiHost get() {
		return Holder.current;
	}

	static boolean isHoverable(Widget widget, double mx, double my) {
		UiHost host = Holder.current;
		if (host == null) return widget.contains(mx, my);
		Overlay overlay = host.overlay();
		if (overlay != null && overlay != widget && overlay.blocks(mx, my)) return false;
		return widget.contains(mx, my) && host.insideClip(mx, my);
	}
}
