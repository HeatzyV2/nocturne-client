package dev.nocturne.client.ui.components;

import dev.nocturne.client.online.SkinHeads;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/**
 * A player's face (their skin, hat layer included) in a soft frame, with an optional presence dot. Until the skin
 * is downloaded, or for players without one, a monogram on a colour derived from the name stands in.
 */
public final class Avatar {
	private Avatar() {
	}

	/** Presence: null draws no dot. */
	public static void draw(GuiGraphics g, String uuid, String name, float x, float y, float size, Boolean online) {
		Identifier face = SkinHeads.face(uuid);
		float r = Math.max(3, size * 0.22f);
		if (face != null) {
			Render2D.roundRect(g, x - 0.5f, y - 0.5f, size + 1, size + 1, r, Colors.withAlpha(0xFF000000, 0.35f));
			float inset = size * 0.06f;
			Render2D.image(g, face, x + inset, y + inset, size - inset * 2, size - inset * 2, 0xFFFFFFFF);
			Render2D.roundOutline(g, x, y, size, size, r, Colors.withAlpha(0xFFFFFFFF, 0.14f));
		} else {
			int hue = monogramColor(name);
			Render2D.roundRect(g, x, y, size, size, r, Colors.withAlpha(hue, 0.24f));
			Render2D.gradientV(g, x + 1, y + 1, size - 2, size * 0.5f, Colors.withAlpha(0xFFFFFFFF, 0.08f), 0);
			Render2D.roundOutline(g, x, y, size, size, r, Colors.withAlpha(hue, 0.45f));
			String letter = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(Locale.ROOT);
			FontRole role = size >= 24 ? FontRole.TITLE : FontRole.SEMIBOLD;
			Text.drawCentered(g, letter, role, x + size / 2f, y + (size - Text.capHeight(role)) / 2f, Colors.mix(hue, 0xFFFFFFFF, 0.55f));
		}
		if (online != null) {
			float d = Math.max(5, size * 0.3f);
			float cx = x + size - d * 0.35f, cy = y + size - d * 0.35f;
			Render2D.circle(g, cx, cy, d / 2f + 1.2f, Theme.MIDNIGHT);
			if (online) Render2D.glow(g, cx, cy, d * 1.6f, Colors.withAlpha(Theme.SUCCESS, 0.35f));
			Render2D.circle(g, cx, cy, d / 2f, online ? Theme.SUCCESS : Theme.TEXT_MUTED);
		}
	}

	private static final int[] PALETTE = {0xFF8587FF, 0xFF65C8F8, 0xFFA99AFF, 0xFF6FD8B0, 0xFFF2C46D, 0xFFF28AB8, 0xFF7FB2FF};

	private static int monogramColor(String name) {
		int h = name == null ? 0 : name.toLowerCase(Locale.ROOT).hashCode();
		return PALETTE[Math.floorMod(h, PALETTE.length)];
	}
}
