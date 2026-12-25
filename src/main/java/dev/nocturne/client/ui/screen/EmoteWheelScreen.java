package dev.nocturne.client.ui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.emote.EmoteManager;
import dev.nocturne.client.emote.EmoteType;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.keybind.Bind;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;

/**
 * Radial emote picker. Hold the wheel key, point the mouse at an emote and release to play it (or click when the
 * wheel was opened in click mode). The centre stops the emote that is playing. Previews are the Nocturne 1.1 ones.
 */
public final class EmoteWheelScreen extends Screen {
	/** Pages switched with the mouse wheel: vehicles and props, the dances, then the emotes for two players. */
	private static final EmoteType[][] PAGES = {
			{EmoteType.MOTORCYCLE, EmoteType.ELECTRIC_SCOOTER, EmoteType.WHEELCHAIR, EmoteType.CASH_THRONE, EmoteType.RUSSIAN_ROULETTE},
			{EmoteType.TAKE_THE_L, EmoteType.ORANGE_JUSTICE, EmoteType.TWERKING, EmoteType.LUSH_LIFE, EmoteType.PASSINHO_DO_JAMAL},
			{EmoteType.WIZOX_BAN, EmoteType.FAREX_PULL_MY_PEARL, EmoteType.HOPPIN_DIH, EmoteType.WHOLESOME_SHUFFLE, EmoteType.JERKING_OFF},
			{EmoteType.HIGH_FIVE, EmoteType.FIST_BUMP, EmoteType.DUO_DANCE, EmoteType.DUO_HUG, EmoteType.PIGGYBACK, EmoteType.ROCK_PAPER_SCISSORS}};
	private static int page;
	private EmoteType[] emotes = PAGES[page];
	private static final int CENTER = -2;
	private static final int NONE = -1;

	private final Consumer<EmoteType> play;
	private final Bind holdKey;
	private final long openedAt = System.currentTimeMillis();
	private final float[] hoverAnim = new float[6];
	private float centerAnim;
	private int hovered = NONE;
	private boolean done;

	/** @param holdKey the key to watch for release, or {@link Bind#NONE} to choose with a click. */
	public EmoteWheelScreen(Consumer<EmoteType> play, Bind holdKey) {
		super(Component.literal("Emotes"));
		this.play = play;
		this.holdKey = holdKey;
	}

	public static Identifier preview(EmoteType type) {
		String name = switch (type) {
			case MOTORCYCLE -> "motorcycle";
			case ELECTRIC_SCOOTER -> "scooter";
			case WHEELCHAIR -> "wheelchair";
			case CASH_THRONE -> "throne";
			case RUSSIAN_ROULETTE -> "roulette";
			default -> null;
		};
		return name == null ? null : Identifier.fromNamespaceAndPath("nocturne", "textures/gui/emotes/emote_" + name + ".png");
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	private float radius() {
		return Math.max(80, Math.min(150, Math.min(width, height) * 0.36f));
	}

	private void updateHover(double mx, double my) {
		float cx = width / 2f;
		float cy = height / 2f;
		double dx = mx - cx;
		double dy = my - cy;
		double dist = Math.sqrt(dx * dx + dy * dy);
		if (dist < radius() * 0.3f) {
			hovered = EmoteManager.getInstance().getLocalEmote() != EmoteType.NONE ? CENTER : NONE;
			return;
		}
		// Angle measured clockwise from the top, where the first emote sits.
		double angle = Math.toDegrees(Math.atan2(dy, dx)) + 90;
		double step = 360.0 / emotes.length;
		hovered = Math.floorMod((int) Math.round(angle / step), emotes.length);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
		// Dim the world a little; the wheel draws its own panel.
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
		updateHover(mouseX, mouseY);
		float t = Math.min(1f, (System.currentTimeMillis() - openedAt) / 170f);
		float ease = 1 - (1 - t) * (1 - t) * (1 - t);
		float previous = Render2D.pushAlpha(ease);
		try {
			draw(g, ease);
		} finally {
			Render2D.setAlpha(previous);
		}
	}

	private void draw(GuiGraphics g, float ease) {
		float cx = width / 2f;
		float cy = height / 2f;
		float r = radius() * (0.86f + 0.14f * ease);
		EmoteType playing = EmoteManager.getInstance().getLocalEmote();
		int accent = Theme.accent();

		Render2D.rect(g, 0, 0, width, height, 0x66000000);
		Render2D.glow(g, cx, cy, r * 1.6f, Colors.withAlpha(accent, 0.22f));
		Render2D.circle(g, cx, cy, r, Colors.withAlpha(Theme.MIDNIGHT, 0.86f));
		Render2D.ring(g, cx, cy, r, 1.5f, Colors.withAlpha(Theme.BORDER, 0.9f));
		Render2D.ring(g, cx, cy, r * 0.3f + 4, 1f, Colors.withAlpha(Theme.BORDER, 0.7f));

		double step = Math.PI * 2 / emotes.length;
		// Dividers between slices: dotted spokes.
		for (int i = 0; i < emotes.length; i++) {
			double a = -Math.PI / 2 + step * (i + 0.5);
			for (float d = r * 0.36f; d < r * 0.96f; d += 5) {
				Render2D.circle(g, cx + (float) Math.cos(a) * d, cy + (float) Math.sin(a) * d, 0.8f, Colors.withAlpha(Theme.BORDER, 0.8f));
			}
		}

		// Pointer on the outer ring towards the hovered emote.
		if (hovered >= 0) {
			double a = -Math.PI / 2 + step * hovered;
			Render2D.glow(g, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 26, Colors.withAlpha(accent, 0.8f));
			Render2D.circle(g, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 3.5f, accent);
		}

		for (int i = 0; i < emotes.length; i++) {
			hoverAnim[i] += ((hovered == i ? 1f : 0f) - hoverAnim[i]) * 0.3f;
			double a = -Math.PI / 2 + step * i;
			float px = cx + (float) Math.cos(a) * r * 0.64f;
			float py = cy + (float) Math.sin(a) * r * 0.64f;
			float scale = 1 + 0.12f * hoverAnim[i];
			float cw = r * 0.6f * scale;
			float ch = cw * 9 / 16f;
			float x = px - cw / 2;
			float y = py - ch / 2;
			boolean isPlaying = playing == emotes[i];
			int border = hoverAnim[i] > 0.05f ? Colors.mix(Theme.BORDER, accent, hoverAnim[i]) : isPlaying ? Colors.withAlpha(accent, 0.6f) : Theme.BORDER;
			if (hoverAnim[i] > 0.05f) Render2D.glow(g, px, py, cw * 0.9f, ch * 1.2f, Colors.withAlpha(accent, 0.35f * hoverAnim[i]));
			Render2D.roundRectBordered(g, x - 2, y - 2, cw + 4, ch + 4, 7, Theme.SURFACE, border, 1f);
			Identifier image = preview(emotes[i]);
			if (image != null) {
				int tint = Colors.mix(0xFFB8B8C8, 0xFFFFFFFF, Math.max(hoverAnim[i], isPlaying ? 1 : 0));
				Render2D.image(g, image, x, y, cw, ch, tint);
			} else {
				String name = Text.ellipsize(Lang.t(EnumSetting.labelKey(emotes[i])), FontRole.SMALL, cw - 6);
				int color = Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, Math.max(hoverAnim[i], isPlaying ? 1 : 0));
				Text.drawCentered(g, name, FontRole.SMALL, px, py - Text.capHeight(FontRole.SMALL) / 2, color);
			}
			if (isPlaying) Render2D.circle(g, x + cw - 6, y + 6, 3, Theme.SUCCESS);
		}

		// Centre: name of the hovered emote, or the stop action.
		centerAnim += ((hovered == CENTER ? 1f : 0f) - centerAnim) * 0.3f;
		float inner = r * 0.3f;
		Render2D.circle(g, cx, cy, inner, Colors.mix(Theme.OBSIDIAN, Colors.withAlpha(Theme.DANGER, 0.35f), centerAnim));
		String title;
		String sub;
		if (hovered >= 0) {
			title = Lang.t(EnumSetting.labelKey(emotes[hovered]));
			sub = playing == emotes[hovered] ? Lang.t("nocturne.emote_wheel.playing") : "";
		} else if (hovered == CENTER) {
			title = Lang.t("nocturne.emote_wheel.stop");
			sub = Lang.t(EnumSetting.labelKey(playing));
		} else {
			title = Lang.t("nocturne.emote_wheel.title");
			sub = "";
		}
		float maxW = inner * 2 - 10;
		float titleH = Text.capHeight(FontRole.SEMIBOLD);
		float top = sub.isEmpty() ? cy - titleH / 2 : cy - titleH - 2;
		Text.drawCentered(g, Text.ellipsize(title, FontRole.SEMIBOLD, maxW), FontRole.SEMIBOLD, cx, top, Theme.TEXT_PRIMARY);
		if (!sub.isEmpty()) Text.drawCentered(g, Text.ellipsize(sub, FontRole.SMALL, maxW), FontRole.SMALL, cx, cy + 3, Theme.TEXT_SECONDARY);

		String hint = Lang.t(holdKey.isBound() ? "nocturne.emote_wheel.hint_hold" : "nocturne.emote_wheel.hint_click");
		Text.drawCentered(g, hint, FontRole.SMALL, cx, cy + r + 12, Theme.TEXT_SECONDARY);
		Text.drawCentered(g, Lang.t("nocturne.emote_wheel.page", page + 1, PAGES.length), FontRole.SMALL, cx, cy + r + 24, Theme.TEXT_SECONDARY);
		for (int p = 0; p < PAGES.length; p++) {
			Render2D.circle(g, cx + (p - (PAGES.length - 1) / 2f) * 10, cy + r + 40, 2.5f, p == page ? accent : Colors.withAlpha(Theme.BORDER, 0.9f));
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
		if (vertical == 0) return false;
		page = Math.floorMod(page + (vertical < 0 ? 1 : -1), PAGES.length);
		emotes = PAGES[page];
		return true;
	}

	@Override
	public void tick() {
		if (done || !holdKey.isBound()) return;
		// Hold mode: releasing the wheel key plays what the mouse points at.
		if (!isDown(holdKey)) confirm();
	}

	private static boolean isDown(Bind bind) {
		Minecraft mc = Minecraft.getInstance();
		return switch (bind.device()) {
			case KEYBOARD -> InputConstants.isKeyDown(mc.getWindow(), bind.code());
			case MOUSE -> GLFW.glfwGetMouseButton(mc.getWindow().handle(), bind.code()) == GLFW.GLFW_PRESS;
			case NONE -> false;
		};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			updateHover(event.x(), event.y());
			confirm();
			return true;
		}
		if (event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
			onClose();
			return true;
		}
		return false;
	}

	private void confirm() {
		if (done) return;
		done = true;
		if (hovered >= 0) play.accept(emotes[hovered]);
		else if (hovered == CENTER) play.accept(EmoteType.NONE);
		onClose();
	}
}
