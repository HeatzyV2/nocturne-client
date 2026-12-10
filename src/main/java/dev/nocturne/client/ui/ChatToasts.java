package dev.nocturne.client.ui;

import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.online.ChatService;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.Avatar;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import org.joml.Matrix3x2fStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Pop-ups for private messages that arrive while the chat is not on screen: the friend's face, their name and the
 * start of the message, sliding in at the bottom right with a soft chime. Several messages from the same friend
 * stack into one card with a counter.
 */
public final class ChatToasts {
	private static final long DURATION_MS = 5500;
	private static final int MAX = 3;
	private static final float W = 196;

	private static final class Toast {
		final ChatService.Friend friend;
		String text;
		int count = 1;
		long created = System.currentTimeMillis();
		final Anim anim = new Anim(0, 14);

		Toast(ChatService.Friend friend, String text) {
			this.friend = friend;
			this.text = text;
		}
	}

	private static final List<Toast> TOASTS = new ArrayList<>();

	private ChatToasts() {
	}

	/** Called on the game thread when a message arrives that the player is not reading. */
	public static void push(ChatService.Incoming incoming) {
		if (Hooks.online == null || !Hooks.online.chatPopups()) return;
		String text = incoming.message().text().isBlank() ? Lang.t("nocturne.chat.image") : incoming.message().text().replaceAll("\\s+", " ");
		for (Toast t : TOASTS) {
			if (t.friend.id().equals(incoming.friend().id()) && System.currentTimeMillis() - t.created < DURATION_MS) {
				t.text = text;
				t.count++;
				t.created = System.currentTimeMillis();
				chime(1.9f);
				return;
			}
		}
		TOASTS.add(new Toast(incoming.friend(), text));
		while (TOASTS.size() > MAX) TOASTS.removeFirst();
		chime(1.6f);
	}

	private static void chime(float pitch) {
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), pitch, 0.32f));
	}

	public static void render(GuiGraphics g) {
		render(g, 2f);
	}

	/** @param pixelsPerUnit physical pixels per interface unit (a Nocturne screen passes its own, shrunk on small windows) */
	public static void render(GuiGraphics g, float pixelsPerUnit) {
		if (TOASTS.isEmpty()) return;
		Minecraft mc = Minecraft.getInstance();
		float unit = (float) (pixelsPerUnit / mc.getWindow().getGuiScale());
		Text.setPixelRatio(pixelsPerUnit);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(unit, unit);
		float screenW = g.guiWidth() / unit, screenH = g.guiHeight() / unit;
		long now = System.currentTimeMillis();
		TOASTS.removeIf(t -> now - t.created > DURATION_MS + 600 && t.anim.get() <= 0.01f);
		// In a world, stay clear of the hotbar area; on menus use the corner.
		float y = screenH - (mc.level != null ? 58 : 14);
		for (int i = TOASTS.size() - 1; i >= 0; i--) {
			Toast t = TOASTS.get(i);
			boolean alive = now - t.created < DURATION_MS;
			float p = t.anim.update(alive);
			if (p <= 0.01f && !alive) continue;
			float h = 42;
			y -= h * p;
			drawCard(g, t, screenW - 12 - W + (1 - p) * 40, y, h, p, now);
			y -= 6 * p;
		}
		pose.popMatrix();
	}

	private static void drawCard(GuiGraphics g, Toast t, float x, float y, float h, float p, long now) {
		float previous = Render2D.pushAlpha(p);
		int accent = Theme.accent();
		Render2D.glow(g, x + 30, y + h / 2f, 70, 40, Colors.withAlpha(accent, 0.22f));
		Render2D.roundRect(g, x, y, W, h, 10, Colors.withAlpha(Theme.MIDNIGHT, 0.94f));
		Render2D.gradientH(g, x + 1, y + 1, W * 0.55f, h - 2, Colors.withAlpha(accent, 0.13f), 0);
		Render2D.hline(g, x + 10, y, W - 20, Colors.withAlpha(0xFFFFFFFF, 0.12f));
		Render2D.roundOutline(g, x, y, W, h, 10, Colors.withAlpha(accent, 0.30f));

		Avatar.draw(g, t.friend.uuid(), t.friend.name(), x + 9, y + 9, 24, null);

		float tx = x + 41;
		String name = Text.ellipsize(t.friend.name(), FontRole.SEMIBOLD, W - 41 - 52);
		Text.draw(g, name, FontRole.SEMIBOLD, tx, y + 9, Theme.TEXT_PRIMARY);
		// Little "message" tag with the moon: these come from Nocturne, not from the server chat.
		float tagX = tx + Text.width(name, FontRole.SEMIBOLD) + 5;
		Text.icon(g, Icons.MOON, FontRole.ICONS_SMALL, tagX + 3, y + 12.5f, Colors.withAlpha(accent, 0.9f));
		if (t.count > 1) {
			String c = "+" + (t.count - 1);
			float cw = Text.width(c, FontRole.SMALL) + 8;
			Render2D.roundRect(g, x + W - 10 - cw, y + 8, cw, 11, 5.5f, Colors.withAlpha(accent, 0.22f));
			Text.drawMiddle(g, c, FontRole.SMALL, x + W - 6 - cw, y + 8, 11, Colors.mix(accent, 0xFFFFFFFF, 0.5f));
		}
		String text = Text.ellipsize(t.text, FontRole.BODY, W - 41 - 12);
		Text.draw(g, text, FontRole.BODY, tx, y + 22, Theme.TEXT_SECONDARY);

		// Time left, as a thin accent line along the bottom edge.
		float left = 1f - Math.min(1f, (now - t.created) / (float) DURATION_MS);
		if (left > 0) Render2D.roundRect(g, x + 10, y + h - 3, (W - 20) * left, 1.2f, 0.6f, Colors.withAlpha(accent, 0.7f));
		Render2D.setAlpha(previous);
	}
}
