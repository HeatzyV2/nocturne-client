package dev.nocturne.client.ui.screen.page;

import dev.nocturne.client.ui.screen.ClickGuiScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/** One section of the ClickGUI. Draws into the content area given by the screen. */
public abstract class Page {
	protected final ClickGuiScreen screen;

	protected Page(ClickGuiScreen screen) {
		this.screen = screen;
	}

	public abstract String eyebrow();

	public abstract String title();

	/** Pages with their own hero header (Overview) return true. */
	public boolean customHeader() {
		return false;
	}

	public void onOpen() {
	}

	public void onClose() {
	}

	/** Width of the header actions area drawn by {@link #renderHeaderActions}. */
	public float headerActionsWidth() {
		return 0;
	}

	public void renderHeaderActions(GuiGraphics g, float right, float y, float h) {
	}

	public abstract void render(GuiGraphics g, float x, float y, float w, float h, double mx, double my);

	public boolean scroll(double mx, double my, double amount) {
		return false;
	}

	public boolean key(KeyEvent event) {
		return false;
	}

	/** Typing with nothing focused: a page can take the keys (chat), otherwise they start a search. */
	public boolean typed(CharacterEvent event) {
		return false;
	}
}
