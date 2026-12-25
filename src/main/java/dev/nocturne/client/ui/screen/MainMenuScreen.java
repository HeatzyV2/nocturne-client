package dev.nocturne.client.ui.screen;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.LastSession;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.skin.Skins;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
import dev.nocturne.client.ui.navigation.Nav;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import dev.nocturne.client.ui.theme.Theme;
import dev.nocturne.client.ui.typography.FontRole;
import dev.nocturne.client.ui.typography.Text;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.ControlsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.storage.LevelSummary;
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Nocturne's main menu, shown instead of the vanilla title screen: the night sky itself is the menu.
 *
 * <p>Every destination is a moon on an arc across the sky. Choosing one turns the camera around the landscape
 * ({@link NightScene}); its moon rises to the centre and fills up, with its name and up to four shortcuts below. The
 * position of everything follows one animated value, {@link #turn}, so any change of mind stays fluid. Opening a
 * destination dives into the landscape, and the next screen picks the same camera up.</p>
 */
public final class MainMenuScreen extends NocturneScreen {
	private static final float PAD = 28;
	private static final int MAX_CARDS = 4;
	private static final float DIVE_SECONDS = 0.42f;
	private static final float INTRO_SECONDS = 2.5f;
	/** Without any input for this long, the interface leaves the landscape alone. */
	private static final float IDLE_SECONDS = 45;
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	/** Rising notes of a pentatonic scale, one per destination. */
	private static final float[] NOTES = {0.75f, 0.84f, 0.94f, 1.12f, 1.26f, 1.5f, 1.68f};

	/** Whether the opening sequence already played this session. */
	private static boolean introPlayed;
	/** The destination shown last: the menu opens on it again after a game or another screen. */
	private static String lastKey;
	/** Development self-test only: a pointer position (fractions of the screen) the character looks at. */
	public static float[] testPointer;

	private final Nocturne nocturne = Nocturne.get();
	private final List<Destination> destinations = new ArrayList<>();
	/** Destination in front, counted without wrapping, and the camera following it. */
	private int target;
	private final Anim turn = new Anim(0, 4.2f);
	/** Shortcut under the keyboard cursor, or -1 while the moons have it. */
	private int row = -1;

	private final boolean playIntro;
	private long introStart;
	private boolean introDone;
	private final Anim uiIn = new Anim(0, 4.5f);
	private final Anim awake = new Anim(1, 3);
	private long lastInput = System.nanoTime();
	private long diveStart;
	private Runnable afterDive;

	private final Anim parallaxX = new Anim(0, 3), parallaxY = new Anim(0, 3);
	private final Anim headYaw = new Anim(0, 7), headPitch = new Anim(0, 7), bodyYaw = new Anim(14, 4);
	private PlayerModel wideModel, slimModel;
	private Supplier<PlayerSkin> skin;
	private String playerName = "";

	private final List<FaviconTexture> icons = new ArrayList<>();
	private final GlowPill open = new GlowPill(Icons.ARROW_RIGHT, () -> row < 0, () -> dive(current().action));
	private final Corner quit = new Corner(Icons.X, "nocturne.menu.quit", () -> dive(() -> minecraft.stop()));
	private final Corner vanilla = new Corner((char) 0, "nocturne.menu.vanilla", this::switchToVanilla);
	private double lastMx = Double.NaN, lastMy = Double.NaN;
	private boolean pointerMoved;

	public MainMenuScreen() {
		super(Component.translatable("narrator.screen.title"), null);
		this.playIntro = !introPlayed;
		this.introDone = introPlayed;
		introPlayed = true;
		openAnim.snap(1);
	}

	// ------------------------------------------------------------------ content

	@Override
	protected void init() {
		super.init();
		afterDive = null;
		lastInput = System.nanoTime();
		if (introDone) uiIn.snap(0);
		loadCharacter();
		build();
	}

	private void build() {
		releaseIcons();
		destinations.clear();
		LastSession.Entry last = resumable();
		if (last != null) {
			boolean world = last.kind() == LastSession.Kind.WORLD;
			add("resume", Icons.PLAY, 0f, "nocturne.menu.go.resume", new Voyage.Trip(last.name(), last.id(), !world, () -> resume(last)))
					.named(last.name(), world ? "nocturne.menu.resume.world" : "nocturne.menu.resume.server", ago(last.time()));
		}
		Destination solo = add("singleplayer", Icons.COMPASS, -0.035f, "nocturne.menu.go.singleplayer", () -> minecraft.setScreen(new WorldsScreen(this)));
		solo.cards.add(new Card(Icons.PLUS, Lang.t("nocturne.menu.card.new_world"), Lang.t("nocturne.menu.card.new_world.desc"),
				() -> CreateWorldScreen.openFresh(minecraft, () -> minecraft.setScreen(this))));
		loadWorlds(solo);
		Destination multi = add("multiplayer", Icons.NAVIGATION, 0.05f, "nocturne.menu.go.multiplayer", () -> minecraft.setScreen(new MultiplayerScreen(this)));
		loadServers(multi);
		multi.cards.add(new Card(Icons.SPARKLES, Lang.t("nocturne.menu.realms"), Lang.t("nocturne.menu.card.realms.desc"),
				() -> minecraft.setScreen(new com.mojang.realmsclient.RealmsMainScreen(this))));
		Destination client = add("nocturne", Icons.MOON, 0.09f, "nocturne.menu.go.nocturne", () -> minecraft.setScreen(new ClickGuiScreen(this)));
		for (Nav nav : new Nav[]{Nav.COSMOS, Nav.COMBAT, Nav.HUD, Nav.CHAT}) client.cards.add(page(nav));
		Destination character = add("character", Icons.USERS, 0.16f, "nocturne.menu.go.character", () -> openPage(Nav.SKINS));
		character.cards.add(new Card(Icons.PENCIL, Lang.t("nocturne.menu.skin_editor"), Lang.t("nocturne.menu.skin_editor.desc"),
				() -> minecraft.setScreen(new SkinEditorScreen(this, Skins.defaultSkin(minecraft.getUser().getProfileId()), ""))));
		character.cards.add(new Card(Icons.USERS, Lang.t("nocturne.menu.accounts"), Lang.t("nocturne.menu.card.accounts.desc"),
				() -> minecraft.setScreen(new AccountsScreen(this))));
		Destination content;
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			content = add("mods", Icons.LAYERS, -0.10f, "nocturne.menu.go.mods", this::openModMenu);
		} else {
			content = add("packs", Icons.LAYERS, -0.10f, "nocturne.menu.go.packs", () -> openPage(Nav.RESOURCE_PACKS));
		}
		content.cards.add(page(Nav.RESOURCE_PACKS));
		content.cards.add(page(Nav.PROFILES));
		Destination options = add("options", Icons.SETTINGS, -0.06f, "nocturne.menu.go.options", () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
		options.cards.add(new Card(Icons.MONITOR, Lang.t("nocturne.menu.card.video"), Lang.t("nocturne.menu.card.video.desc"),
				() -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options))));
		options.cards.add(new Card(Icons.BELL, Lang.t("nocturne.menu.card.sound"), Lang.t("nocturne.menu.card.sound.desc"),
				() -> minecraft.setScreen(new SoundOptionsScreen(this, minecraft.options))));
		options.cards.add(new Card(Icons.KEYBOARD, Lang.t("nocturne.menu.card.controls"), Lang.t("nocturne.menu.card.controls.desc"),
				() -> minecraft.setScreen(new ControlsScreen(this, minecraft.options))));
		options.cards.add(new Card(Icons.MESSAGE_CIRCLE, Lang.t("nocturne.menu.card.language"), Lang.t("nocturne.menu.card.language.desc"),
				() -> minecraft.setScreen(new LanguageSelectScreen(this, minecraft.options, minecraft.getLanguageManager()))));

		target = 0;
		for (Destination d : destinations) if (d.key.equals(lastKey)) target = d.index;
		turn.snap(target);
		// Pick the camera up where the previous screen left it.
		panBase = NightScene.pan() - target / (float) destinations.size();
		row = -1;
	}

	private Destination add(String key, char icon, float hue, String go, Runnable action) {
		Destination d = new Destination(destinations.size(), key, icon, hue, go, action);
		destinations.add(d);
		return d;
	}

	private Card page(Nav nav) {
		return new Card(nav.icon, Lang.t(nav.translationKey()), Lang.t("nocturne.menu.card." + nav.name().toLowerCase(Locale.ROOT) + ".desc"), () -> openPage(nav));
	}

	private void openPage(Nav nav) {
		ClickGuiScreen gui = new ClickGuiScreen(this);
		gui.navigate(nav);
		minecraft.setScreen(gui);
	}

	private void loadWorlds(Destination solo) {
		try {
			minecraft.getLevelSource().loadLevelSummaries(minecraft.getLevelSource().findLevelCandidates()).thenAcceptAsync(worlds -> {
				if (minecraft.screen != this || !destinations.contains(solo)) return;
				int at = 0;
				for (LevelSummary world : worlds) {
					if (at == MAX_CARDS - 1) break;
					if (world.isDisabled() || !world.primaryActionActive()) continue;
					Card card = new Card(Icons.COMPASS, world.getLevelName(), ago(world.getLastPlayed()),
							new Voyage.Trip(world.getLevelName(), world.getLevelId(), false,
									() -> minecraft.createWorldOpenFlows().openWorld(world.getLevelId(), () -> minecraft.setScreen(this))));
					card.picture = icon(FaviconTexture.forWorld(minecraft.getTextureManager(), world.getLevelId()), read(world.getIcon()));
					solo.cards.add(at++, card);
				}
			}, minecraft).exceptionally(e -> {
				Nocturne.LOG.warn("Main menu: could not list the worlds", e);
				return null;
			});
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Main menu: could not list the worlds", e);
		}
	}

	private void loadServers(Destination multi) {
		ServerList list = new ServerList(minecraft);
		list.load();
		for (int i = 0; i < Math.min(list.size(), MAX_CARDS - 1); i++) {
			ServerData server = list.get(i);
			Card card = new Card(Icons.NAVIGATION, server.name, server.ip, new Voyage.Trip(server.name, server.ip, true, () -> join(server)));
			card.picture = icon(FaviconTexture.forServer(minecraft.getTextureManager(), server.ip), server.getIconBytes());
			multi.cards.add(card);
		}
	}

	static byte[] read(Path file) {
		try {
			// Never follows links: a world folder may come from somebody else.
			if (file == null || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 1 << 20) return null;
			return Files.readAllBytes(file);
		} catch (java.io.IOException e) {
			return null;
		}
	}

	private FaviconTexture icon(FaviconTexture texture, byte[] png) {
		if (png == null) return null;
		try (InputStream in = new java.io.ByteArrayInputStream(png)) {
			texture.upload(NativeImage.read(in));
			icons.add(texture);
			return texture;
		} catch (java.io.IOException | RuntimeException e) {
			return null; // damaged or oversized picture: the icon stands in
		}
	}

	private void releaseIcons() {
		for (FaviconTexture icon : icons) icon.close();
		icons.clear();
	}

	@Override
	public void removed() {
		super.removed();
		releaseIcons();
		for (Destination d : destinations) for (Card c : d.cards) c.picture = null;
	}

	static String ago(long time) {
		long minutes = (System.currentTimeMillis() - time) / 60_000L;
		if (time <= 0 || minutes < 0) return "";
		if (minutes < 2) return Lang.t("nocturne.menu.ago.now");
		if (minutes < 60) return Lang.t("nocturne.menu.ago.minutes", minutes);
		if (minutes < 60 * 24) return Lang.t("nocturne.menu.ago.hours", minutes / 60);
		long days = minutes / (60 * 24);
		return days == 1 ? Lang.t("nocturne.menu.ago.yesterday") : Lang.t("nocturne.menu.ago.days", days);
	}

	private void loadCharacter() {
		try {
			if (wideModel == null) {
				EntityModelSet models = minecraft.getEntityModels();
				wideModel = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER), false);
				slimModel = new PlayerModel(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
			}
			// Read again on every init: the account switcher may have changed the player.
			GameProfile profile = minecraft.getGameProfile();
			playerName = profile.name() == null || profile.name().isEmpty() ? minecraft.getUser().getName() : profile.name();
			skin = minecraft.getSkinManager().createLookup(profile, false);
		} catch (RuntimeException e) {
			Nocturne.LOG.warn("Main menu: player model unavailable", e);
			wideModel = null;
			playerName = minecraft.getUser().getName();
		}
	}

	// ------------------------------------------------------------------ actions

	private void openModMenu() {
		try {
			Class<?> type = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			minecraft.setScreen((Screen) type.getConstructor(Screen.class).newInstance(this));
		} catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
			Nocturne.LOG.warn("Could not open Mod Menu", e);
		}
	}

	private void switchToVanilla() {
		nocturne.preferences().customMainMenu.set(false);
		minecraft.setScreen(new TitleScreen());
	}

	private LastSession.Entry resumable() {
		LastSession.Entry entry = nocturne.lastSession().get();
		if (entry == null) return null;
		if (entry.kind() == LastSession.Kind.WORLD && !minecraft.getLevelSource().levelExists(entry.id())) return null;
		return entry;
	}

	private void resume(LastSession.Entry entry) {
		if (entry.kind() == LastSession.Kind.WORLD) {
			minecraft.createWorldOpenFlows().openWorld(entry.id(), () -> minecraft.setScreen(this));
			return;
		}
		ServerList list = new ServerList(minecraft);
		list.load();
		ServerData data = list.get(entry.id());
		join(data == null ? new ServerData(entry.name(), entry.id(), ServerData.Type.OTHER) : data);
	}

	private void join(ServerData server) {
		ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(server.ip), server, false, null);
	}

	/** Dives into the landscape, then runs {@code action}, which normally opens another screen. */
	private void dive(Runnable action) {
		if (afterDive != null) return;
		UiSounds.click();
		if (action instanceof Voyage.Trip trip && Voyage.enabled()) {
			Voyage.begin(trip.name(), trip.id(), trip.server(), drift, moonY(), 44 * scale() / viewH, 0);
			uiIn.snap(0);
			trip.run();
			return;
		}
		if (Anim.speed() <= 0f) {
			action.run();
			return;
		}
		afterDive = action;
		diveStart = System.nanoTime();
	}

	private Destination current() {
		return destinations.get(Math.floorMod(target, destinations.size()));
	}

	private void turnBy(int steps) {
		if (steps == 0) return;
		target += steps;
		row = -1;
		lastKey = current().key;
		UiSounds.note(NOTES[current().index % NOTES.length]);
	}

	private void moveRow(int to) {
		if (to == row) return;
		row = to;
		UiSounds.note(1.9f);
	}

	// ------------------------------------------------------------------ frame

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}

	private static float smooth(float t) {
		t = clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Seconds since the opening sequence became visible (the loading screen covers the first ones). */
	private float introTime() {
		if (introDone) return INTRO_SECONDS;
		if (minecraft.getOverlay() != null || Anim.speed() <= 0f) {
			if (Anim.speed() <= 0f) introDone = true;
			return 0;
		}
		if (introStart == 0) introStart = System.nanoTime();
		float t = (System.nanoTime() - introStart) / 1_000_000_000f;
		if (t >= INTRO_SECONDS) introDone = true;
		return t;
	}

	private float dive;
	private float intro;
	private float panBase;
	/** Where the moon still is on its way back from another screen, in screen heights from the centre. */
	private float drift;

	/** Height of the moon in front, in screen heights. */
	private float moonY() {
		return 0.265f + 0.20f * (1 - smooth(intro / 1.7f)) - 0.02f * dive;
	}

	private float scale() {
		return clamp(viewH / 540f, 0.70f, 1.15f);
	}

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		pointerMoved = !Double.isNaN(lastMx) && Math.abs(mouseX - lastMx) + Math.abs(mouseY - lastMy) > 0.5;
		lastMx = mouseX;
		lastMy = mouseY;
		if (pointerMoved) lastInput = System.nanoTime();

		if (afterDive != null) {
			float t = (System.nanoTime() - diveStart) / 1_000_000_000f / DIVE_SECONDS;
			dive = clamp(t, 0, 1);
			dive *= dive;
		} else {
			dive = 0;
		}
		intro = introTime();
		int n = destinations.size();
		float at = turn.update(target);
		float hue = 0;
		for (Destination d : destinations) hue += d.hue * Math.max(0, 1 - Math.abs(offset(d, at, n)));
		NightScene.look(panBase + at / n, hue);
		drift = NightScene.drift();
		float px = parallaxX.update((float) (mouseX / Math.max(1, viewW) - 0.5));
		float py = parallaxY.update((float) (mouseY / Math.max(1, viewH) - 0.5));
		float zoom = 0.5f * dive + 0.35f * (1 - smooth(intro / 2.2f));
		NightScene.draw(g, width, height, px, py, zoom, drift, moonY());
	}

	private static float offset(Destination d, float at, int n) {
		float o = d.index - at;
		return o - n * (float) Math.floor(o / n + 0.5f);
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		super.render(g, mx, my, partialTick);
		if (afterDive != null && System.nanoTime() - diveStart >= (long) (DIVE_SECONDS * 1e9)) {
			Runnable action = afterDive;
			afterDive = null;
			NightScene.moonAt(moonY(), 44 * scale() / viewH);
			NightScene.land(0.5f);
			uiIn.snap(0);
			action.run();
		}
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		boolean ready = introDone || intro > 1.95f;
		boolean idle = System.nanoTime() - lastInput > (long) (IDLE_SECONDS * 1e9) && Anim.speed() > 0f;
		float ui = uiIn.update(ready) * (1 - smooth(dive * 1.8f));
		float shown = awake.update(!idle);
		float k = scale();

		// Shade behind the text and the shortcuts only.
		Render2D.gradientV(g, 0, 0, viewW, viewH * 0.16f, Colors.withAlpha(0xFF000000, 0.14f * ui), 0);
		Render2D.gradientV(g, 0, viewH * 0.62f, viewW, viewH * 0.38f + 1, 0, Colors.withAlpha(0xFF000000, 0.32f * ui * shown));

		renderCharacter(g, mx, my, ui);
		renderSky(g, k, ui, shown);
		float prev = Render2D.pushAlpha(ui * shown);
		if (ui * shown > 0.01f) {
			renderDestination(g, k);
			renderCorners(g);
		}
		Render2D.setAlpha(prev);

		if (playIntro && intro < INTRO_SECONDS) {
			float a = smooth((intro - 0.45f) / 0.6f) * (1 - smooth((intro - 1.5f) / 0.4f));
			float tracking = 9 + 4 * smooth(intro / 2.4f);
			float w = Text.trackedWidth("NOCTURNE", FontRole.DISPLAY, tracking);
			float y = moonY() * viewH + 44 * k + 34;
			Render2D.glow(g, viewW / 2, y + 8, w * 0.7f, 50, Colors.withAlpha(0xFF000000, 0.35f * a));
			Text.drawTracked(g, "NOCTURNE", FontRole.DISPLAY, viewW / 2 - w / 2, y, Colors.withAlpha(0xFFFFFFFF, a), tracking);
			Render2D.rect(g, 0, 0, viewW, viewH, Colors.withAlpha(0xFF000000, 1 - smooth(intro / 0.9f)));
		}
		if (shown < 0.99f) {
			float a = 1 - shown;
			String clock = LocalTime.now().format(CLOCK);
			Text.drawCentered(g, clock, FontRole.HERO, viewW / 2, moonY() * viewH + 44 * k + 30, Colors.withAlpha(0xFFFFFFFF, 0.92f * a));
		}
		// The dive ends in the light of the moon.
		if (dive > 0) Render2D.glow(g, viewW / 2, moonY() * viewH, viewW * 0.8f * dive, Colors.withAlpha(NightScene.light(true), 0.35f * dive));
	}

	// ------------------------------------------------------------------ the sky

	private float arcX(float o) {
		float a = Math.abs(o);
		float x = a <= 1 ? a * 0.165f : 0.165f + (a - 1) * 0.128f;
		return viewW / 2 + Math.signum(o) * x * Math.max(viewW, 0);
	}

	private float arcY(float o) {
		float a = Math.abs(o);
		return viewH * (moonY() + 0.012f * a + 0.017f * a * a);
	}

	private void renderSky(GuiGraphics g, float k, float ui, float shown) {
		int n = destinations.size();
		float at = turn.get();
		float px = parallaxX.get() * -8, py = parallaxY.get() * -6;
		float reach = Math.min(n / 2f, 3.4f);
		float visible = ui * shown;

		// The path of the moons: small stars that travel with the camera.
		if (visible > 0.01f) {
			for (int i = (int) Math.ceil((at - reach) * 8); i <= (at + reach) * 8; i++) {
				if (Math.floorMod(i, 8) == 0) continue;
				float o = i / 8f - at;
				if (Math.abs(o) < 0.42f) continue;
				float a = visible * clamp((reach - Math.abs(o)) * 1.2f, 0, 1) * smooth((Math.abs(o) - 0.42f) * 6) * 0.42f;
				float r = Math.floorMod(i, 4) == 0 ? 1.1f : 0.65f;
				Render2D.circle(g, arcX(o * spread(ui)) + px, arcY(o) + py, r, Colors.withAlpha(0xFFFFFFFF, a));
			}
		}
		// Far moons first, the one in front last.
		List<Destination> order = new ArrayList<>(destinations);
		order.sort((a, b) -> Float.compare(Math.abs(offset(b, at, n)), Math.abs(offset(a, at, n))));
		for (Destination d : order) {
			float o = offset(d, at, n), dist = Math.abs(o);
			float near = smooth(1 - dist);
			float side = clamp((reach - dist) * 1.6f, 0, 1) * visible;
			// The moon in front stays when the interface goes: it belongs to the landscape.
			float alpha = Math.max(side, near);
			float hot = d.hover.update(alpha > 0.5f && dist > 0.5f && UiHost.isHoverable(d, mouseX, mouseY));
			float r = (17 + 27 * near + 2.5f * hot) * k * (1 + 0.5f * dive * near);
			float cx = arcX(o * spread(ui)) + px * (1 - 0.4f * near) + drift * viewH * near, cy = arcY(o) + py * (1 - 0.4f * near);
			d.bounds(cx - r, cy - r, r * 2, r * 2);
			if (alpha < 0.01f) continue;
			// Lit on the side of the moon in front, like a crescent facing the sun.
			NightScene.moon(g, cx, cy, r, 0.30f + 0.70f * near + 0.12f * hot, d.index * 2 + (o > 0 ? 1 : 0), alpha);
			float small = (1 - smooth(near * 2.2f)) * side, large = smooth(near * 2.2f - 1.2f) * visible;
			if (small > 0.01f) {
				Text.icon(g, d.icon, FontRole.ICONS_LARGE, cx, cy, Colors.withAlpha(0xFFFFFFFF, small * (0.86f + 0.14f * hot)));
				Render2D.glow(g, cx, cy + r + 12 * k, 34, 12, Colors.withAlpha(0xFF050510, 0.45f * small));
				Text.drawCentered(g, d.shortLabel(), FontRole.SMALL, cx, cy + r + 9 * k, Colors.withAlpha(Colors.mix(0xFFE4E5F0, 0xFFFFFFFF, hot), small));
			}
			if (large > 0.01f) Text.icon(g, d.icon, FontRole.ICONS_HERO, cx, cy, Colors.withAlpha(0xFF14122B, large * 0.88f));
			if (side > 0.3f && ui > 0.5f && dive == 0) draw(g, d);
		}
	}

	/** On arrival the moons leave the one in the middle and spread along the arc. */
	private static float spread(float ui) {
		return 0.35f + 0.65f * ui;
	}

	// ------------------------------------------------------------------ the destination in front

	private float cardsWidth() {
		return characterVisible() ? 2 * (characterX() - characterHeight() * 0.30f - viewW / 2) : viewW - 2 * PAD;
	}

	private void renderDestination(GuiGraphics g, float k) {
		int n = destinations.size();
		float at = turn.get();
		boolean compact = viewH < 440;
		FontRole hero = compact ? FontRole.DISPLAY : FontRole.HERO;
		float top = moonY() * viewH + (44 + 21) * k;
		float titleY = top + 17;
		float descY = titleY + Text.capHeight(hero) + (compact ? 9 : 14);
		float openY = descY + (compact ? 15 : 22);
		float cardH = compact ? 44 : 54;
		float cardY = Math.min(viewH - PAD - cardH - 26, Math.max(viewH * 0.765f, openY + 40));

		for (Destination d : destinations) {
			float o = offset(d, at, n);
			// Tied to the camera: the texts leave and enter with the moon they belong to.
			float a = smooth(1 - Math.abs(o) * 1.9f);
			if (a < 0.01f) continue;
			float prev = Render2D.pushAlpha(a);
			float x = viewW / 2 + o * viewW * 0.20f;
			String kicker = d.kicker().toUpperCase(Locale.ROOT);
			Render2D.glow(g, x, top + 3, Text.trackedWidth(kicker, FontRole.SMALL, 2.4f) * 0.7f + 14, 14, Colors.withAlpha(0xFF050510, 0.45f));
			Text.drawTracked(g, kicker, FontRole.SMALL, x - Text.trackedWidth(kicker, FontRole.SMALL, 2.4f) / 2, top, Colors.mix(NightScene.light(true), 0xFFFFFFFF, 0.6f), 2.4f);
			String title = Text.ellipsize(d.title(), hero, viewW - 2 * PAD);
			Render2D.glow(g, x, titleY + 14, Text.width(title, hero) * 0.75f + 40, 46, Colors.withAlpha(0xFF000000, 0.30f));
			Text.drawCentered(g, title, hero, x, titleY, 0xFFFFFFFF);
			Text.drawCentered(g, d.description(), FontRole.MEDIUM, x, descY, 0xFFE0E1EC);

			int count = d.cards.size();
			float gap = 10;
			float cw = Math.min(150, (cardsWidth() - gap * (count - 1)) / Math.max(1, count));
			float cx = viewW / 2 + o * viewW * 0.32f - (count * cw + (count - 1) * gap) / 2;
			boolean front = d == current() && Math.abs(o) < 0.3f && afterDive == null;
			for (int i = 0; i < count; i++) {
				Card card = d.cards.get(i);
				if (front && pointerMoved && row != i && card.contains(mouseX, mouseY)) row = i;
				if (front && pointerMoved && row == i && !card.contains(mouseX, mouseY)) row = -1;
				card.selected = front && row == i;
				float rise = smooth(uiIn.get() * 1.6f - 0.12f * i);
				card.bounds(cx + i * (cw + gap), cardY + (1 - rise) * 18, cw, cardH);
				if (front) draw(g, card);
				else card.render(g, mouseX, mouseY);
			}
			Render2D.setAlpha(prev);
		}

		Destination d = current();
		float o = offset(d, at, n);
		float a = smooth(1 - Math.abs(o) * 2.4f);
		float prev = Render2D.pushAlpha(a);
		open.label = Lang.t(d.go);
		float w = open.width();
		open.bounds(viewW / 2 - w / 2, openY, w, 26);
		if (a > 0.05f) {
			if (a > 0.5f && afterDive == null) draw(g, open);
			else open.render(g, mouseX, mouseY);
		}
		Render2D.setAlpha(prev);
	}

	// ------------------------------------------------------------------ corners

	private void renderCorners(GuiGraphics g) {
		float y = PAD - 4;
		Render2D.logo(g, PAD, y, 22, 0xFFFFFFFF);
		Text.drawTracked(g, "NOCTURNE", FontRole.SEMIBOLD, PAD + 32, y + 3, 0xFFFFFFFF, 2.2f);
		Text.draw(g, nocturne.version(), FontRole.SMALL, PAD + 32, y + 15, 0xFFC3C4D4);

		quit.bounds(viewW - PAD - 24, y - 1, 24, 24);
		draw(g, quit);
		int hour = LocalTime.now().getHour();
		String key = hour < 5 ? "nocturne.menu.greeting.night" : hour < 12 ? "nocturne.menu.greeting.morning"
				: hour < 18 ? "nocturne.menu.greeting.afternoon" : "nocturne.menu.greeting.evening";
		float right = quit.x - 14;
		Text.drawRight(g, LocalTime.now().format(CLOCK), FontRole.TITLE, right, y, 0xFFFFFFFF);
		Text.drawRight(g, Lang.t(key, playerName), FontRole.SMALL, right, y + 16, 0xFFB4B5C8);

		float foot = viewH - PAD + 8;
		Text.draw(g, "Minecraft " + SharedConstants.getCurrentVersion().name() + "  ·  Copyright Mojang AB", FontRole.SMALL, PAD, foot, 0xFFB0B1C4);
		Text.drawCentered(g, Lang.t(current().cards.isEmpty() ? "nocturne.menu.hint.simple" : resumeIndex() >= 0 ? "nocturne.menu.hint.resume" : "nocturne.menu.hint"), FontRole.SMALL, viewW / 2, foot, 0xFFC3C4D4);
		float w = Text.width(Lang.t("nocturne.menu.vanilla"), FontRole.SMALL) + 16;
		vanilla.bounds(viewW - PAD - w + 8, foot - 6, w, 17);
		draw(g, vanilla);
	}

	// ------------------------------------------------------------------ the player

	private boolean characterVisible() {
		return viewW >= 780 && viewW / viewH > 1.5f;
	}

	private float characterHeight() {
		return Math.min(viewH * 0.37f, 230);
	}

	private float characterX() {
		return viewW - characterHeight() * 0.44f - PAD * 0.5f;
	}

	private void renderCharacter(GuiGraphics g, double mx, double my, float ui) {
		if (wideModel == null || skin == null || !characterVisible() || ui < 0.01f) return;
		if (testPointer != null) {
			mx = testPointer[0] * viewW;
			my = testPointer[1] * viewH;
		}
		PlayerSkin current = skin.get();
		if (current == null) current = DefaultPlayerSkin.get(minecraft.getGameProfile());
		PlayerModel model = current.model() == PlayerModelType.SLIM ? slimModel : wideModel;

		float boxH = characterHeight();
		float cx = characterX() + (1 - ui) * 50 - parallaxX.get() * 22;
		float cy = viewH * 0.925f - boxH * 0.5f;
		float headY = cy - boxH * 0.36f;
		float yaw = headYaw.update(clamp((float) -Math.atan((mx - cx) / 220.0), -0.75f, 0.75f));
		float pitch = headPitch.update(clamp((float) Math.atan((my - headY) / 260.0) * 0.8f, -0.45f, 0.45f));
		// Half turned towards the moon.
		float body = bodyYaw.update(24f - clamp((float) ((mx - cx) / viewW) * 20f, -10f, 10f));
		float breath = (float) Math.sin(System.nanoTime() / 1_000_000_000.0 * 2.0);

		model.resetPose();
		model.setAllVisible(true);
		model.head.yRot = yaw;
		model.head.xRot = pitch;
		model.rightArm.zRot = 0.06f + breath * 0.02f;
		model.leftArm.zRot = -0.06f - breath * 0.02f;

		Render2D.glow(g, cx - boxH * 0.12f, cy - boxH * 0.15f, boxH * 0.5f, boxH * 0.55f, Colors.withAlpha(NightScene.light(true), 0.20f * ui));
		Render2D.glow(g, cx, cy + boxH * 0.49f, boxH * 0.26f, 8, Colors.withAlpha(0xFF000000, 0.8f * ui));

		float s = (float) (unit / guiScale());
		int x0 = Math.round((cx - boxH * 0.55f) * s), x1 = Math.round((cx + boxH * 0.55f) * s);
		int y0 = Math.round((cy - boxH * 0.52f) * s), y1 = Math.round((cy + boxH * 0.5f) * s);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(1f / s, 1f / s);
		// A model cannot fade: it comes and goes from the side of the screen instead.
		int slide = Math.round((1 - smooth(ui * 1.3f)) * boxH * 1.2f * s);
		g.submitSkinRenderState(model, current.body().texturePath(), 0.96f * (y1 - y0) / 2.125f, -4f, body, -1.0625f, x0 + slide, y0, x1 + slide, y1);
		pose.popMatrix();
	}

	// ------------------------------------------------------------------ input

	/** Any input ends the opening sequence and the idle view; that input does nothing else. */
	private boolean wake() {
		boolean asleep = awake.get() < 0.5f;
		lastInput = System.nanoTime();
		if (!introDone) {
			introDone = true;
			return true;
		}
		return asleep || afterDive != null;
	}

	private int resumeIndex() {
		return !destinations.isEmpty() && destinations.getFirst().key.equals("resume") ? 0 : -1;
	}

	@Override
	protected boolean onKey(KeyEvent event) {
		if (wake()) return true;
		int key = event.key();
		int cards = current().cards.size();
		switch (key) {
			case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> {
				if (row < 0) turnBy(1);
				else moveRow(Math.min(cards - 1, row + 1));
				return true;
			}
			case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> {
				if (row < 0) turnBy(-1);
				else moveRow(Math.max(0, row - 1));
				return true;
			}
			case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> {
				if (row < 0 && cards > 0) moveRow(0);
				return true;
			}
			case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
				moveRow(-1);
				return true;
			}
			case GLFW.GLFW_KEY_R -> {
				if (resumeIndex() >= 0) dive(destinations.getFirst().action);
				return true;
			}
			default -> {
			}
		}
		if (event.isConfirmation() || key == GLFW.GLFW_KEY_SPACE) {
			dive(row >= 0 && row < cards ? current().cards.get(row).action : current().action);
			return true;
		}
		if (event.isEscape() && row >= 0) {
			moveRow(-1);
			return true;
		}
		if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9 && key - GLFW.GLFW_KEY_1 < destinations.size()) {
			turnTo(destinations.get(key - GLFW.GLFW_KEY_1));
			return true;
		}
		var bind = nocturne.preferences().clickGuiKey.bind();
		if (bind.device() == dev.nocturne.client.keybind.Bind.Device.KEYBOARD && bind.code() == key) {
			minecraft.setScreen(new ClickGuiScreen(this));
			return true;
		}
		return false;
	}

	/** Turns the shorter way round. */
	private void turnTo(Destination d) {
		turnBy(Math.round(offset(d, target, destinations.size())));
	}

	@Override
	protected boolean onScroll(double mx, double my, double amount) {
		if (!wake() && amount != 0) turnBy(amount > 0 ? -1 : 1);
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		return wake() || super.mouseClicked(event, doubleClick);
	}

	@Override
	public void onClose() {
	}

	@Override
	public boolean shouldCloseOnEsc() {
		return false;
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	/** Development self-test only: the next menu plays the opening sequence again. */
	public static void replayIntroForTest() {
		introPlayed = false;
	}

	/** Development self-test only: brings a destination to the front. */
	public void showForTest(int index) {
		introDone = true;
		turnTo(destinations.get(index % destinations.size()));
	}

	// ------------------------------------------------------------------ widgets

	private final class Destination extends Widget {
		final int index;
		final String key;
		final char icon;
		/** How much this place shifts the hue of the lights. */
		final float hue;
		final String go;
		final Runnable action;
		final List<Card> cards = new ArrayList<>();
		final Anim hover = new Anim(0, 12);
		private String title, kickerKey, description;

		Destination(int index, String key, char icon, float hue, String go, Runnable action) {
			this.index = index;
			this.key = key;
			this.icon = icon;
			this.hue = hue;
			this.go = go;
			this.action = action;
		}

		void named(String title, String kickerKey, String description) {
			this.title = title;
			this.kickerKey = kickerKey;
			this.description = description;
		}

		String title() {
			return title != null ? title : Lang.t("nocturne.menu." + key);
		}

		String kicker() {
			return Lang.t(kickerKey != null ? kickerKey : "nocturne.menu.kicker." + key);
		}

		String description() {
			return title != null ? description : Lang.t("nocturne.menu." + key + ".desc");
		}

		String shortLabel() {
			return title != null ? Lang.t("nocturne.menu.resume") : title();
		}

		@Override
		public boolean contains(double mx, double my) {
			double dx = mx - x - w / 2, dy = my - y - h / 2, reach = w / 2 + 6;
			return dx * dx + dy * dy < reach * reach;
		}

		/** Drawn by {@link #renderSky}; only registered here for clicks. */
		@Override
		public void render(GuiGraphics g, double mx, double my) {
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !contains(mx, my)) return false;
			if (current() == this) dive(action);
			else turnTo(this);
			return true;
		}
	}

	/** A shortcut of the destination in front. */
	private final class Card extends Widget {
		final char icon;
		final String title, subtitle;
		final Runnable action;
		final Anim focus = new Anim(0, 11);
		FaviconTexture picture;
		boolean selected;

		Card(char icon, String title, String subtitle, Runnable action) {
			this.icon = icon;
			this.title = title;
			this.subtitle = subtitle;
			this.action = action;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float f = focus.update(selected);
			int light = NightScene.light(true);
			float top = y - 4 * f;
			if (f > 0.01f) Render2D.glow(g, x + w / 2, top + h / 2, w * 0.75f, h * 1.1f, Colors.withAlpha(light, 0.28f * f));
			Render2D.roundRect(g, x, top, w, h, 12, Colors.mix(Colors.withAlpha(0xFF0A0A18, 0.62f), Colors.withAlpha(Colors.mix(0xFF0A0A18, light, 0.26f), 0.86f), f));
			Render2D.roundOutline(g, x, top, w, h, 12, Colors.mix(Colors.withAlpha(0xFFFFFFFF, 0.10f), Colors.withAlpha(light, 0.95f), f));

			float side = h - 18, ix = x + 9, iy = top + 9;
			if (picture != null) {
				Render2D.image(g, picture.textureLocation(), ix, iy, side, side, 0xFFFFFFFF);
				Render2D.outline(g, ix, iy, side, side, 0.5f, Colors.withAlpha(0xFFFFFFFF, 0.22f));
			} else {
				Render2D.roundRect(g, ix, iy, side, side, 8, Colors.withAlpha(light, 0.13f + 0.14f * f));
				Text.icon(g, icon, FontRole.ICONS_LARGE, ix + side / 2, iy + side / 2, Colors.mix(Colors.mix(light, 0xFFFFFFFF, 0.35f), 0xFFFFFFFF, f));
			}
			float tx = ix + side + 10, tw = x + w - tx - 8;
			boolean two = !subtitle.isEmpty();
			Text.draw(g, Text.ellipsize(title, FontRole.SEMIBOLD, tw), FontRole.SEMIBOLD, tx, top + h / 2 - (two ? 9 : 3), 0xFFFFFFFF);
			if (two) Text.draw(g, Text.ellipsize(subtitle, FontRole.SMALL, tw), FontRole.SMALL, tx, top + h / 2 + 4, Colors.mix(0xFF9A9BB0, 0xFFD5D6E4, f));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !contains(mx, my)) return false;
			dive(action);
			return true;
		}
	}

	/** A quiet button in a corner: an icon in a disc, or a line of text. */
	private static final class Corner extends Widget {
		final char icon;
		final String key;
		final Runnable action;

		Corner(char icon, String key, Runnable action) {
			this.icon = icon;
			this.key = key;
			this.action = action;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float f = hoverAmount(mx, my);
			if (icon == 0) {
				Text.drawMiddle(g, Lang.t(key), FontRole.SMALL, x + 8, y, h, Colors.mix(0xFFC3C4D4, 0xFFFFFFFF, f));
				return;
			}
			Render2D.circle(g, x + w / 2, y + h / 2, w / 2, Colors.mix(Colors.withAlpha(0xFF0A0A18, 0.45f), Colors.withAlpha(Theme.DANGER, 0.85f), f));
			Render2D.ring(g, x + w / 2, y + h / 2, w / 2, Render2D.pixel(g), Colors.withAlpha(0xFFFFFFFF, 0.18f));
			Text.icon(g, icon, FontRole.ICONS, x + w / 2, y + h / 2, 0xFFFFFFFF);
			if (f > 0.5f) UiHost.get().tooltip(Lang.t(key));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			action.run();
			return true;
		}
	}
}
