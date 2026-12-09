package dev.nocturne.client.ui.components;

/** A floating widget (dropdown list, colour picker) rendered above the page and receiving input first. */
public abstract class Overlay extends Widget {
	/** Whether this overlay hides the point from widgets underneath. */
	public boolean blocks(double mx, double my) {
		return contains(mx, my);
	}

	/** Called when the user clicks outside: default closes. */
	public void onOutsideClick() {
		UiHost host = UiHost.get();
		if (host != null) host.closeOverlay();
	}
}
