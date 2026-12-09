package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.animation.Anim;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * Base of every Nocturne control. Bounds are assigned by the owning page's layout each frame (cheap arithmetic),
 * while the widget object itself and its animation state persist. Coordinates are interface units.
 *
 * <p>States: default, hover ({@link #hover}), active (pressed / dragging), disabled ({@link #enabled}) and focused
 * (keyboard focus, drawn as an accent ring).</p>
 */
public abstract class Widget {
	public float x, y, w, h;
	protected final Anim hover = new Anim(0, 18);
	protected boolean enabled = true;
	protected boolean focused;
	protected boolean pressed;

	public Widget bounds(float x, float y, float w, float h) {
		this.x = x;
		this.y = y;
		this.w = w;
		this.h = h;
		return this;
	}

	public boolean contains(double mx, double my) {
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public boolean isFocused() {
		return focused;
	}

	public void setFocused(boolean focused) {
		this.focused = focused;
	}

	/** Whether Tab navigation stops on this widget. */
	public boolean focusable() {
		return false;
	}

	/** Updates the hover animation and returns its eased value. Call at the start of render. */
	protected float hoverAmount(double mx, double my) {
		return hover.update(enabled && UiHost.isHoverable(this, mx, my));
	}

	public abstract void render(GuiGraphics g, double mx, double my);

	public boolean mouseClicked(double mx, double my, int button) {
		return false;
	}

	public boolean mouseReleased(double mx, double my, int button) {
		pressed = false;
		return false;
	}

	public boolean mouseDragged(double mx, double my, int button) {
		return false;
	}

	public boolean mouseScrolled(double mx, double my, double amount) {
		return false;
	}

	public boolean keyPressed(KeyEvent event) {
		return false;
	}

	public boolean charTyped(CharacterEvent event) {
		return false;
	}

	/** Activation from the keyboard (Enter / Space while focused). */
	public void activate() {
	}
}
