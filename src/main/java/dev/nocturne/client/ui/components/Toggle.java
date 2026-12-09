package dev.nocturne.client.ui.components;

import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.KeyEvent;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** Switch control. Reads its state from the model every frame, so it always reflects the truth. */
public class Toggle extends Widget {
	public static final float WIDTH = 22;
	public static final float HEIGHT = 12;

	private final BooleanSupplier state;
	private final Consumer<Boolean> setter;
	private final Anim knob = new Anim(0, 20);
	private boolean initialised;

	public Toggle(BooleanSupplier state, Consumer<Boolean> setter) {
		this.state = state;
		this.setter = setter;
	}

	@Override
	public boolean focusable() {
		return true;
	}

	@Override
	public void render(GuiGraphics g, double mx, double my) {
		float hv = hoverAmount(mx, my);
		boolean on = state.getAsBoolean();
		if (!initialised) {
			knob.snap(on ? 1 : 0);
			initialised = true;
		}
		float t = knob.update(on);
		float tx = x + w - WIDTH;
		float ty = y + (h - HEIGHT) / 2f;
		int off = Colors.mix(Theme.BORDER, 0xFF34364F, hv);
		int track = Colors.mix(off, Theme.accent(), t);
		if (!enabled) track = Colors.fade(track, 0.4f);
		int knobColor = Colors.mix(0xFF9C9DB4, 0xFFFFFFFF, t);
		if (dev.nocturne.client.core.Nocturne.get().appearance().classicToggles()) {
			// Classic: squared track and a square knob.
			float radius = 3;
			Render2D.roundRect(g, tx, ty, WIDTH, HEIGHT, radius, track);
			float k = HEIGHT - 4;
			float kx = tx + 2 + t * (WIDTH - 4 - k);
			Render2D.roundRect(g, kx, ty + 2, k, k, 2, knobColor);
			if (focused) Render2D.focusRing(g, tx, ty, WIDTH, HEIGHT, radius, Theme.accent());
			return;
		}
		Render2D.roundRect(g, tx, ty, WIDTH, HEIGHT, HEIGHT / 2f, track);
		float r = HEIGHT / 2f - 2f;
		float kx = tx + 2 + r + t * (WIDTH - 4 - r * 2);
		Render2D.circle(g, kx, ty + HEIGHT / 2f, r, knobColor);
		if (focused) Render2D.focusRing(g, tx, ty, WIDTH, HEIGHT, HEIGHT / 2f, Theme.accent());
	}

	@Override
	public boolean mouseClicked(double mx, double my, int button) {
		if (!enabled || button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
		activate();
		return true;
	}

	@Override
	public void activate() {
		if (!enabled) return;
		UiSounds.click();
		setter.accept(!state.getAsBoolean());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (focused && (event.isConfirmation() || event.key() == 32)) {
			activate();
			return true;
		}
		return false;
	}
}
