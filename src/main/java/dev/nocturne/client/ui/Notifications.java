package dev.nocturne.client.ui;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Small, unobtrusive toasts (top-right) confirming actions triggered by keybinds or profile operations.
 * Can be turned off in the preferences.
 */
public final class Notifications {
	private static final long DURATION_MS = 2200;
	private static final int MAX = 4;

	private static final class Toast {
		final String title;
		final String detail;
		final char icon;
		final int tone;
		final long created = System.currentTimeMillis();
		final Anim anim = new Anim(0, 16);

		Toast(String title, String detail, char icon, int tone) {
			this.title = title;
			this.detail = detail;
			this.icon = icon;
			this.tone = tone;
		}
	}

	private final List<Toast> toasts = new ArrayList<>();

	public void push(String title, String detail, char icon, int tone) {
		Nocturne nocturne = Nocturne.get();
		if (nocturne != null && !nocturne.preferences().notifications.value()) return;
		toasts.removeIf(t -> t.title.equals(title));
		toasts.add(new Toast(title, detail, icon, tone));
		while (toasts.size() > MAX) toasts.removeFirst();
	}

	public void tick() {
		long now = System.currentTimeMillis();
		toasts.removeIf(t -> now - t.created > DURATION_MS + 400);
	}

	public void render(GuiGraphics g) {
		if (toasts.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		double guiScale = mc.getWindow().getGuiScale();
		// Draw in interface units (2 physical pixels per unit) independent of the GUI scale.
		float unit = (float) (2.0 / guiScale);
		Text.setPixelRatio(2.0);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(unit, unit);
		float screenW = g.guiWidth() / unit;
		float y = 10;
		long now = System.currentTimeMillis();
		for (Toast toast : toasts) {
			boolean alive = now - toast.created < DURATION_MS;
			float p = toast.anim.update(alive);
			if (p <= 0.01f && !alive) continue;
			float w = Math.max(Text.width(toast.title, FontRole.MEDIUM), Text.width(toast.detail, FontRole.SMALL)) + 40;
			float h = 28;
			float x = screenW - 10 - w + (1 - p) * 24;
			int alpha = Math.round(p * 255);
			Render2D.roundRectBordered(g, x, y, w, h, 6, Colors.fade(Theme.MIDNIGHT, p), Colors.fade(Theme.BORDER, p), 0.5f);
			Render2D.roundRect(g, x + 7, y + 7, 14, 14, 4, Colors.fade(Colors.withAlpha(toast.tone, 0.16f), p));
			Text.icon(g, toast.icon, FontRole.ICONS_SMALL, x + 14, y + 14, Colors.fade(toast.tone, p));
			Text.draw(g, toast.title, FontRole.MEDIUM, x + 28, y + 7, (alpha << 24) | (Theme.TEXT_PRIMARY & 0xFFFFFF));
			Text.draw(g, toast.detail, FontRole.SMALL, x + 28, y + 17, (alpha << 24) | (Theme.TEXT_SECONDARY & 0xFFFFFF));
			y += (h + 6) * p;
		}
		pose.popMatrix();
	}
}
