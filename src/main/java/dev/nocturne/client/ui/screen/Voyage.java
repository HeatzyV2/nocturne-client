package dev.nocturne.client.ui.screen;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.PerformanceMode;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.rendering.Stars;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

/**
 * The trip between the menu and a world. The moon of the menu becomes the planet you are going to, comes closer for as
 * long as Minecraft loads, and its air clears over the game. On the way back you leave it behind.
 *
 * <p>It only ever draws behind the screens that Minecraft shows anyway: the connection starts at the click, and the
 * game takes over the moment it is ready.</p>
 */
public final class Voyage {
	private enum State {
		/** On the ground, or in the menu. */
		NONE,
		/** On the way to {@link #name}. */
		OUT,
		/** The world is being left or saved. */
		ORBIT,
		/** Back in the menu, the planet shrinks into the moon. */
		BACK
	}

	private static final float ORBIT_Y = 1.34f, ORBIT_R = 1.02f;
	private static final int[] SERVERS = {7, 0, 8, 2, 10, 3, 9, 6};
	/** Colour of the air of each kind of planet, see planet.fsh. */
	private static final int[] AIR = {0xFF8CC4FF, 0xFF9BE08C, 0xFF8CC4FF, 0xFFB9C7FF, 0xFF8CE0C4, 0xFFC4C8D4, 0xFFFF7A3A, 0xFFFF9CCB, 0xFFC987FF, 0xFFA066FF, 0xFF45D8FF};

	private static State state = State.NONE;
	/** Seconds of the trip that were really shown: Minecraft freezes the picture while it reads a world, the dive must not jump. */
	private static float clock;
	private static long frame;
	private static String name = "", status = "";
	private static float progress = -1, bar;
	private static int look, seed;
	/** Where the moon stood when the trip began, as in {@link NightScene}. */
	private static float fromX, fromY, fromR, fromZoom;
	private static boolean inWorld;
	/** Still in the air of the planet when this part of the trip began. */
	private static boolean hazy;
	/** How much of the landing is left, 1 to 0. */
	private static float landing;
	private static long landingAt, landingFrame;
	/** Where the planet was last drawn, in screen heights from the middle of the top edge. */
	private static float atX, atY, atR;

	private Voyage() {
	}

	/** Something that takes you to a world or a server. */
	record Trip(String name, String id, boolean server, Runnable go) implements Runnable {
		@Override
		public void run() {
			go.run();
		}
	}

	public static boolean enabled() {
		Nocturne nocturne = Nocturne.get();
		return nocturne != null && nocturne.preferences().voyage.value() && nocturne.preferences().customMainMenu.value() && Anim.speed() > 0f;
	}

	/** Every server and every world has its own planet, always the same. The start is where the moon is, in screen heights. */
	static void begin(String name, String id, boolean server, float x, float y, float r, float zoom) {
		int h = (id.hashCode() ^ id.hashCode() >>> 15) * 0x2C1B3C6D;
		h ^= h >>> 12;
		int kind = server ? SERVERS[h >>> 28 & 7] : new int[]{0, 2, 3}[Math.floorMod(h >>> 20, 3)];
		begin(name, kind < 6 ? kind + 64 + 128 * (1 + (h & 1)) : kind, Math.floorMod(h, 4093), x, y, r, zoom);
	}

	static void begin(String to, int planet, int planetSeed, float x, float y, float r, float zoom) {
		if (!enabled()) return;
		state = State.OUT;
		clock = 0;
		name = to == null ? "" : to;
		status = "";
		progress = -1;
		bar = 0;
		look = planet;
		seed = planetSeed;
		fromX = x;
		fromY = y;
		fromR = r;
		fromZoom = zoom;
		landing = 0;
	}

	/** Called for every screen Minecraft opens; {@code null} is the game itself. */
	public static void onScreen(Screen next) {
		Minecraft mc = Minecraft.getInstance();
		boolean passing = next instanceof GenericMessageScreen || next instanceof ProgressScreen;
		boolean menu = next instanceof NocturneScreen || next instanceof TitleScreen || next instanceof JoinMultiplayerScreen || next instanceof SelectWorldScreen;
		if (next == null) {
			if (mc.level == null) return;
			inWorld = true;
			if (state == State.OUT && enabled()) {
				landing = 1;
				landingFrame = 0;
				landingAt = System.nanoTime();
			}
			state = State.NONE;
		} else if (state == State.OUT) {
			// Cancelled, refused or failed.
			if (menu || next instanceof DisconnectedScreen) state = State.NONE;
			else if (mc.level != null && !waiting(next)) {
				// Arrived, straight into a screen opened by the server or another mod.
				inWorld = true;
				state = State.NONE;
			}
		} else if (next instanceof ConnectScreen) {
			// Opened by the launcher, a server or another mod.
			inWorld = false;
			begin("", Hooks.cosmos == null ? 7 : Hooks.cosmos.world.value().kind, 77, 0, 0.2f, 0.06f, 0);
		} else if (inWorld && enabled()) {
			if (passing && state != State.ORBIT) {
				state = State.ORBIT;
				clock = 0;
				hazy = true;
			} else if (next instanceof DisconnectedScreen || menu && mc.level == null) {
				// Not for a server that only moves you to another of its worlds: no menu opens then.
				inWorld = false;
				hazy = state != State.ORBIT;
				state = State.BACK;
				clock = 0;
				NightScene.land(0.8f);
			}
		}
	}

	/** True while one of Minecraft's waiting screens is only a caption on the trip: no blur, no dark layer. */
	public static boolean covers(Object screen) {
		return (state == State.OUT || state == State.ORBIT) && waiting(screen);
	}

	private static boolean waiting(Object screen) {
		return screen instanceof ConnectScreen || screen instanceof LevelLoadingScreen || screen instanceof GenericMessageScreen || screen instanceof ProgressScreen;
	}

	/** Minecraft's "Cancel", in glass. */
	public static void button(GuiGraphics g, AbstractWidget button) {
		float x = button.getX(), y = button.getY(), w = button.getWidth(), h = button.getHeight(), over = button.isHoveredOrFocused() ? 1 : 0;
		Render2D.roundRect(g, x, y, w, h, h / 2, Colors.withAlpha(Colors.mix(0xFF0B0C18, 0xFFFFFFFF, 0.16f * over), 0.55f));
		Render2D.roundOutline(g, x, y, w, h, h / 2, Colors.withAlpha(0xFFFFFFFF, 0.22f + 0.35f * over));
		var font = Minecraft.getInstance().font;
		g.drawCenteredString(font, button.getMessage(), (int) (x + w / 2), (int) (y + (h - 8) / 2), 0xFFFFFFFF);
	}

	/** What Minecraft is doing, shown under the name. */
	public static void status(String text) {
		status = text;
	}

	/** Loaded part of the world, 0 to 1; negative when unknown. */
	public static void progress(float loaded) {
		progress = loaded;
	}

	/** Where a short message of Minecraft goes so that it does not stand on the planet, in screen heights. */
	public static float messageY() {
		return state == State.ORBIT ? 0.16f : 0.86f;
	}

	private static void advance() {
		long now = System.nanoTime();
		clock += Math.min(0.05f, (now - frame) / 1e9f);
		frame = now;
	}

	private static float ease(float t) {
		t = Math.clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}

	private static int air() {
		return AIR[Math.min(look & 15, AIR.length - 1)];
	}

	/** The scene behind Minecraft's waiting screens; false when there is no trip. */
	public static boolean draw(GuiGraphics g) {
		if (state != State.OUT && state != State.ORBIT) return false;
		advance();
		var window = Minecraft.getInstance().getWindow();
		float unit = NocturneScreen.unit(window), scale = unit / window.getGuiScale();
		float w = window.getWidth() / unit, h = window.getHeight() / unit;
		Text.setPixelRatio(unit);
		var pose = g.pose();
		pose.pushMatrix();
		pose.scale(scale, scale);
		if (state == State.OUT) out(g, w, h);
		else {
			space(g, w, h, 1, w / 2, h * ORBIT_Y, 0);
			planet(g, w / 2, h * ORBIT_Y, h * (ORBIT_R + 0.02f * (1 - (float) Math.exp(-clock / 3))), 1);
			haze(g, w, h, hazeLeft());
		}
		pose.popMatrix();
		return true;
	}

	private static void out(GuiGraphics g, float w, float h) {
		float t = clock, d = ease(t / 0.95f);
		if (d < 1) NightScene.draw(g, w, h, 0, 0, fromZoom + 0.9f * d, fromX * (1 - d), fromY);
		float x = w / 2 + lerp(fromX, 0, d) * h, y = lerp(fromY, 0.40f, d) * h;
		// Closer and closer, but it never arrives before the world is there.
		float near = 0.05f * d + 0.09f * (1 - (float) Math.exp(-Math.max(0, t - 0.6f) / 5));
		float r = (lerp(fromR, 0.21f, d) + near) * h * (PerformanceMode.active() ? 0.75f : 1);
		space(g, w, h, d, x, y, ease(t / 0.35f) * (1 - ease((t - 0.5f) / 1.1f)));
		planet(g, x, y, r, ease(t / 0.22f));
		atX = (x - w / 2) / h;
		atY = y / h;
		atR = r / h;

		float shown = ease((t - 0.30f) / 0.45f);
		if (shown <= 0) return;
		float before = Render2D.pushAlpha(shown);
		float line = h * 0.80f + (1 - shown) * 10;
		if (!name.isEmpty()) SkyScreen.drawName(g, name, FontRole.DISPLAY, w / 2, line, w * 0.7f, true);
		Text.draw(g, status, FontRole.MEDIUM, w / 2 - Text.width(status, FontRole.MEDIUM) / 2, line + 24, 0xFFD6D7E4);
		if (progress >= 0) {
			bar += (progress - bar) * 0.12f;
			float wide = Math.min(220, w * 0.3f), left = w / 2 - wide / 2, top = line + 42;
			Render2D.roundRect(g, left, top, wide, 3, 1.5f, Colors.withAlpha(0xFFFFFFFF, 0.18f));
			Render2D.glow(g, left + wide * bar, top + 1.5f, 9, Colors.withAlpha(air(), 0.8f));
			Render2D.roundRect(g, left, top, Math.max(3, wide * bar), 3, 1.5f, air());
		}
		Render2D.setAlpha(before);
	}

	/** Open space over the landscape, and the stars that rush past while you speed up. */
	private static void space(GuiGraphics g, float w, float h, float alpha, float cx, float cy, float rush) {
		if (alpha <= 0) return;
		int air = air();
		Render2D.gradientV(g, 0, 0, w, h, Colors.withAlpha(Colors.mix(0xFF0B0A1E, air, 0.07f), alpha), Colors.withAlpha(Colors.mix(0xFF15102E, air, 0.20f), alpha));
		float before = Render2D.pushAlpha(alpha);
		Render2D.glow(g, w * 0.20f, h * 0.25f, w * 0.42f, h * 0.5f, Colors.withAlpha(air, 0.13f));
		Render2D.glow(g, w * 0.85f, h * 0.60f, w * 0.38f, h * 0.55f, Colors.withAlpha(NightScene.light(true), 0.16f));
		Stars.dust(g, w, h, 0, 0);
		Render2D.setAlpha(before);
		if (rush <= 0.01f) return;
		float t = clock;
		for (int i = 0; i < (PerformanceMode.active() ? 24 : 80); i++) {
			float a = (i * 0.61803f % 1) * 6.2832f, p = (i * 0.7548f + t * (0.9f + 0.7f * (i * 0.5698f % 1))) % 1;
			float from = h * (0.16f + 1.1f * p * p), length = h * (0.03f + 0.26f * p) * rush;
			float c = (float) Math.cos(a), s = (float) Math.sin(a);
			Stars.link(g, cx + c * from, cy + s * from, cx + c * (from + length), cy + s * (from + length), 1.1f + 1.4f * p, Colors.withAlpha(i % 3 == 0 ? air : 0xFFFFFFFF, 0.75f * rush * Math.min(1, p * 4)));
		}
	}

	private static void planet(GuiGraphics g, float x, float y, float r, float alpha) {
		if (r <= 0 || alpha <= 0) return;
		float before = Render2D.pushAlpha(alpha);
		Render2D.glow(g, x, y, r * 2.2f, Colors.withAlpha(air(), 0.30f));
		Render2D.planet(g, x, y, r, seed, look, (int) (System.nanoTime() / 1_000_000 % 90_000 * 65536 / 90_000));
		Render2D.setAlpha(before);
	}

	private static float hazeLeft() {
		return hazy ? 1 - Math.min(1, clock / 0.45f) : 0;
	}

	private static void haze(GuiGraphics g, float w, float h, float left) {
		if (left > 0) Render2D.rect(g, 0, 0, w, h, Colors.withAlpha(Colors.mix(air(), 0xFFFFFFFF, 0.35f), 0.85f * left * left));
	}

	/** The way back, on top of the menu's landscape: the planet you left shrinks into the moon. */
	public static void leaving(GuiGraphics g, float w, float h, float moonX, float moonY) {
		if (state != State.BACK) return;
		advance();
		float t = clock / 1.15f;
		if (t >= 1) {
			state = State.NONE;
			return;
		}
		float e = 1 - (1 - t) * (1 - t) * (1 - t);
		space(g, w, h, 1 - ease(t * 1.5f), w / 2, h * 0.5f, 0);
		planet(g, w / 2 + moonX * h * e, lerp(ORBIT_Y, moonY, e) * h, lerp(ORBIT_R, 0.055f, e) * h, 1 - ease((t - 0.45f) / 0.5f));
		haze(g, w, h, hazeLeft());
	}

	/** Over the first moments of the game: the last of the planet's air. The world is already playable below it. */
	public static void hud(GuiGraphics g) {
		if (landing <= 0) return;
		long now = System.nanoTime();
		// Counted in drawn frames, so that a slow first frame does not swallow it, nor stretch it.
		landing -= landingFrame == 0 ? 0 : Math.min(0.05f, (now - landingFrame) / 1e9f) / 0.55f;
		landingFrame = now;
		// Not drawn for a while, with the HUD hidden: it is over.
		if (landing <= 0 || now - landingAt > 3_000_000_000L) landing = 0;
		if (landing <= 0) return;
		float w = g.guiWidth(), h = g.guiHeight(), gone = 1 - landing;
		float before = Render2D.pushAlpha(1);
		if (gone < 0.45f && !PerformanceMode.active()) planet(g, w / 2 + atX * h * (1 - gone), h * lerp(atY, 0.5f, gone), h * (atR + 7 * gone * gone), 0.9f * (1 - gone / 0.45f));
		haze(g, w, h, landing);
		Render2D.setAlpha(before);
	}
}
