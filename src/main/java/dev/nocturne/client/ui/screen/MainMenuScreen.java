package dev.nocturne.client.ui.screen;

import com.mojang.authlib.GameProfile;
import dev.nocturne.client.core.LastSession;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.animation.Anim;
import dev.nocturne.client.ui.components.UiHost;
import dev.nocturne.client.ui.components.UiSounds;
import dev.nocturne.client.ui.components.Widget;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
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
import org.joml.Matrix3x2fStack;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Nocturne's main menu: a modern launcher-style layout, shown instead of the vanilla title screen.
 *
 * <p>A dark glassy sidebar carries the brand, a "General" navigation group with icons, a "Quick" section
 * holding the resume card, and footer actions. The character stands in the panorama on the right and
 * follows the pointer, standing in Nocturne's own procedural night landscape ({@link NightScene}).</p>
 */
public final class MainMenuScreen extends NocturneScreen {
	private static final float PAD = 30;
	private static final float PANEL_W = 250;
	private static final float ITEM_H = 30;
	private static final float RESUME_H = 50;
	private static final float RADIUS = 16;

	private enum Group {
		PLAY("nocturne.menu.section.play"), CLIENT("nocturne.menu.section.client"), EXIT(null);

		final String key;

		Group(String key) {
			this.key = key;
		}
	}
	private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm");
	/** Whether the entrance sequence already played this session. */
	private static boolean introPlayed;
	/** Development self-test only: a pointer position (fractions of the screen) the character looks at. */
	public static float[] testPointer;

	private final Nocturne nocturne = Nocturne.get();
	private final List<MenuItem> items = new ArrayList<>();
	private final ResumeCard resume = new ResumeCard();
	private final TextLink vanillaLink = new TextLink(() -> Lang.t("nocturne.menu.vanilla"), this::switchToVanilla);
	private final long openedAt = System.nanoTime();
	private final boolean playIntro;
	private int selected = 0;

	private final Anim parallaxX = new Anim(0, 3);
	private final Anim parallaxY = new Anim(0, 3);

	private PlayerModel wideModel, slimModel;
	private Supplier<PlayerSkin> skin;
	private String playerName = "";
	private final Anim headYaw = new Anim(0, 7);
	private final Anim headPitch = new Anim(0, 7);
	private final Anim bodyYaw = new Anim(-18, 4);
	private final Anim skinIn;
	private final Anim sidebarIn;

	public MainMenuScreen() {
		super(Component.translatable("narrator.screen.title"), null);
		this.playIntro = !introPlayed;
		introPlayed = true;
		this.skinIn = new Anim(playIntro ? 0 : 1, 6);
		this.sidebarIn = new Anim(playIntro ? 0 : 1, 10);
		items.add(new MenuItem(Group.PLAY, Icons.COMPASS, "nocturne.menu.singleplayer", "nocturne.menu.singleplayer.desc",
				() -> minecraft.setScreen(new SelectWorldScreen(this))));
		items.add(new MenuItem(Group.PLAY, Icons.NAVIGATION, "nocturne.menu.multiplayer", "nocturne.menu.multiplayer.desc",
				() -> minecraft.setScreen(new JoinMultiplayerScreen(this))));
		items.add(new MenuItem(Group.PLAY, Icons.SPARKLES, "nocturne.menu.realms", "nocturne.menu.realms.desc",
				() -> minecraft.setScreen(new com.mojang.realmsclient.RealmsMainScreen(this))));
		items.add(new MenuItem(Group.CLIENT, Icons.MOON, "nocturne.menu.nocturne", "nocturne.menu.nocturne.desc",
				() -> minecraft.setScreen(new ClickGuiScreen(this))));
		if (FabricLoader.getInstance().isModLoaded("modmenu")) {
			items.add(new MenuItem(Group.CLIENT, Icons.LAYERS, "nocturne.menu.mods", "nocturne.menu.mods.desc", this::openModMenu));
		}
		items.add(new MenuItem(Group.CLIENT, Icons.USERS, "nocturne.menu.accounts", "nocturne.menu.accounts.desc",
				() -> minecraft.setScreen(new AccountsScreen(this))));
		items.add(new MenuItem(Group.CLIENT, Icons.PALETTE, "nocturne.menu.skin_editor", "nocturne.menu.skin_editor.desc",
				() -> minecraft.setScreen(new SkinEditorScreen(this, dev.nocturne.client.skin.Skins.defaultSkin(minecraft.getUser().getProfileId()), ""))));
		items.add(new MenuItem(Group.CLIENT, Icons.SETTINGS, "nocturne.menu.options", "nocturne.menu.options.desc",
				() -> minecraft.setScreen(new OptionsScreen(this, minecraft.options))));
		items.add(new MenuItem(Group.EXIT, Icons.X, "nocturne.menu.quit", "nocturne.menu.quit.desc", () -> minecraft.stop()));
		if (!playIntro) openAnim.snap(1);
	}

	@Override
	protected void init() {
		super.init();
		resumeChecked = null; // a world may have been deleted since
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

	/** The last session already checked against the disk, and the result. */
	private LastSession.Entry resumeChecked, resumable;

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
		if (data == null) data = new ServerData(entry.name(), entry.id(), ServerData.Type.OTHER);
		ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(entry.id()), data, false, null);
	}

	// ------------------------------------------------------------------ rendering

	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float partialTick) {
		float px = parallaxX.update((float) (mouseX / Math.max(1, viewW) - 0.5));
		float py = parallaxY.update((float) (mouseY / Math.max(1, viewH) - 0.5));
		NightScene.draw(g, width, height, px, py);
	}

	private float introProgress(float delay) {
		if (!playIntro) return 1f;
		float t = (System.nanoTime() - openedAt) / 1_000_000_000f;
		return t >= delay ? 1f : 0f;
	}

	@Override
	protected void renderUnits(GuiGraphics g, double mx, double my) {
		// Soft shade behind the panel only, so the landscape stays vivid elsewhere.
		Render2D.gradientH(g, 0, 0, PAD + PANEL_W + 220, viewH, Colors.withAlpha(0xFF000000, 0.45f), 0);
		renderCharacter(g, mx, my);
		renderHeroHeader(g);
		renderPanel(g);
		renderFooter(g);
	}

	/** Greeting and clock, top right, over the sky. */
	private void renderHeroHeader(GuiGraphics g) {
		float enter = sidebarIn.get();
		int hour = LocalTime.now().getHour();
		String key = hour < 5 ? "nocturne.menu.greeting.night" : hour < 12 ? "nocturne.menu.greeting.morning"
				: hour < 18 ? "nocturne.menu.greeting.afternoon" : "nocturne.menu.greeting.evening";
		float right = viewW - PAD;
		float y = PAD + (1 - enter) * -8;
		float prev = Render2D.pushAlpha(enter);
		Text.drawRight(g, LocalTime.now().format(CLOCK), FontRole.TITLE, right, y, Theme.TEXT_PRIMARY);
		Text.drawRight(g, Lang.t(key, playerName), FontRole.MEDIUM, right, y + Text.capHeight(FontRole.TITLE) + 8, Theme.TEXT_SECONDARY);
		Render2D.setAlpha(prev);
	}

	private float sectionHeight(int count) {
		return 18 + count * (ITEM_H + 2);
	}

	private void renderPanel(GuiGraphics g) {
		float enter = sidebarIn.update(introProgress(0.1f));
		LastSession.Entry entry = nocturne.lastSession().get();
		if (entry != resumeChecked) {
			resumeChecked = entry;
			resumable = resumable();
		}
		entry = resumable;
		int play = 0, client = 0;
		for (MenuItem item : items) {
			if (item.group == Group.PLAY) play++;
			else if (item.group == Group.CLIENT) client++;
		}

		float x = PAD;
		float w = PANEL_W;
		float h = 22 + 30 + 18 + (entry != null ? RESUME_H + 14 : 0) + sectionHeight(play) + 8 + sectionHeight(client) + 14 + ITEM_H + 18;
		float top = Math.max(PAD + 8, (viewH - h) / 2f);

		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.translate((1 - enter) * -24, 0);
		float prev = Render2D.pushAlpha(enter);

		// Glass panel with a lit top edge and an accent glow seeping from behind.
		Render2D.glow(g, x + w * 0.3f, top + h * 0.2f, w * 0.9f, h * 0.5f, Colors.withAlpha(Theme.accent(), 0.10f));
		Render2D.roundRect(g, x, top, w, h, RADIUS, Colors.withAlpha(Theme.MIDNIGHT, 0.72f));
		Render2D.gradientV(g, x + 2, top + 1, w - 4, 60, Colors.withAlpha(0xFFFFFFFF, 0.045f), 0);
		Render2D.roundOutline(g, x, top, w, h, RADIUS, Colors.withAlpha(0xFFFFFFFF, 0.09f));

		float ix = x + 16, iw = w - 32;
		float iy = top + 22;

		Render2D.glow(g, ix + 13, iy + 11, 26, Colors.withAlpha(Theme.accent(), 0.35f));
		Render2D.logo(g, ix, iy - 2, 26, 0xFFFFFFFF);
		Text.drawTracked(g, "NOCTURNE", FontRole.SEMIBOLD, ix + 36, iy + 3, Theme.TEXT_PRIMARY, 1.8f);
		Text.drawTracked(g, "CLIENT  " + nocturne.version(), FontRole.SMALL, ix + 36, iy + 15, Theme.TEXT_MUTED, 1.4f);
		iy += 30;
		Render2D.hline(g, ix, iy + 4, iw, Colors.withAlpha(0xFFFFFFFF, 0.07f));
		iy += 18;

		if (entry != null) {
			resume.entry = entry;
			float e = resume.enter.update(introProgress(0.18f));
			float pa = Render2D.pushAlpha(e);
			resume.bounds(ix, iy + (1 - e) * 6, iw, RESUME_H);
			draw(g, resume);
			Render2D.setAlpha(pa);
			iy += RESUME_H + 14;
		}

		int n = 0;
		for (Group group : Group.values()) {
			if (group == Group.PLAY || group == Group.CLIENT) {
				if (group == Group.CLIENT) iy += 8;
				Text.drawTracked(g, Lang.t(group.key).toUpperCase(Locale.ROOT), FontRole.SMALL, ix + 4, iy + 2, Theme.TEXT_MUTED, 1.6f);
				iy += 18;
			} else {
				iy += 6;
				Render2D.hline(g, ix, iy, iw, Colors.withAlpha(0xFFFFFFFF, 0.07f));
				iy += 8;
			}
			for (MenuItem item : items) {
				if (item.group != group) continue;
				item.index = items.indexOf(item);
				float e = item.enter.update(introProgress(0.16f + n++ * 0.04f));
				pose.pushMatrix();
				pose.translate((1 - e) * -10, 0);
				float pa = Render2D.pushAlpha(e);
				item.bounds(ix, iy, iw, ITEM_H);
				draw(g, item);
				Render2D.setAlpha(pa);
				pose.popMatrix();
				iy += ITEM_H + 2;
			}
		}

		Render2D.setAlpha(prev);
		pose.popMatrix();
	}

	private void renderCharacter(GuiGraphics g, double mx, double my) {
		if (wideModel == null || skin == null) return;
		if (testPointer != null) {
			mx = testPointer[0] * viewW;
			my = testPointer[1] * viewH;
		}
		PlayerSkin current = skin.get();
		if (current == null) current = DefaultPlayerSkin.get(minecraft.getGameProfile());
		PlayerModel model = current.model() == PlayerModelType.SLIM ? slimModel : wideModel;

		float boxH = Math.min(viewH * 0.68f, 340);
		float cx = Math.max(viewW * 0.72f, PAD + PANEL_W + 200);
		float cy = viewH * 0.56f;
		float headY = cy - boxH * 0.36f;
		float appear = skinIn.update(introProgress(0.2f));
		if (appear < 0.01f) return;

		float yaw = headYaw.update(clamp((float) -Math.atan((mx - cx) / 140.0), -0.75f, 0.75f));
		float pitch = headPitch.update(clamp((float) Math.atan((my - headY) / 180.0) * 0.8f, -0.45f, 0.45f));
		float body = bodyYaw.update(-18f - clamp((float) ((mx - cx) / viewW) * 30f, -12f, 12f));
		double t = System.nanoTime() / 1_000_000_000.0;
		float breath = (float) Math.sin(t * 2.0);

		model.resetPose();
		model.setAllVisible(true);
		model.head.yRot = yaw;
		model.head.xRot = pitch;
		model.rightArm.zRot = 0.06f + breath * 0.02f;
		model.leftArm.zRot = -0.06f - breath * 0.02f;

		// Moonlit rim behind the character and a soft contact shadow under it.
		Render2D.glow(g, cx, cy - boxH * 0.1f, boxH * 0.55f, boxH * 0.6f, Colors.withAlpha(Theme.accent(), 0.16f * appear));
		Render2D.glow(g, cx, cy + boxH * 0.49f, boxH * 0.24f, 7, Colors.withAlpha(0xFF000000, 0.75f * appear));

		float s = (float) (unit / guiScale());
		float size = boxH * (0.94f + 0.06f * appear);
		int x0 = Math.round((cx - size * 0.55f) * s), x1 = Math.round((cx + size * 0.55f) * s);
		int y0 = Math.round((cy - size * 0.52f + (1 - appear) * 10) * s);
		int y1 = Math.round((cy + size * 0.5f + (1 - appear) * 10) * s);
		Matrix3x2fStack pose = g.pose();
		pose.pushMatrix();
		pose.scale(1f / s, 1f / s);
		g.submitSkinRenderState(model, current.body().texturePath(), 0.96f * (y1 - y0) / 2.125f, -4f, body, -1.0625f, x0, y0, x1, y1);
		pose.popMatrix();

		float nameY = cy + boxH * 0.5f + 12;
		Text.drawCentered(g, playerName, FontRole.MEDIUM, cx, nameY, Colors.withAlpha(Theme.TEXT_PRIMARY, appear));
	}

	private void renderFooter(GuiGraphics g) {
		float y = viewH - PAD + 10;
		String copyright = "Minecraft " + SharedConstants.getCurrentVersion().name() + "  ·  Copyright Mojang AB";
		Text.draw(g, copyright, FontRole.SMALL, PAD, y, Theme.TEXT_MUTED);
		float lw = Text.width(Lang.t("nocturne.menu.vanilla"), FontRole.SMALL) + 16;
		vanillaLink.bounds(viewW - PAD - lw, y - 6, lw, 18);
		draw(g, vanillaLink);
		String hint = Lang.t("nocturne.menu.hint");
		Text.drawRight(g, hint, FontRole.SMALL, vanillaLink.x - 14, y, Theme.TEXT_MUTED);
	}

	private static float clamp(float v, float min, float max) {
		return Math.max(min, Math.min(max, v));
	}

	// ------------------------------------------------------------------ input

	@Override
	protected boolean onKey(KeyEvent event) {
		int key = event.key();
		if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) {
			select(Math.floorMod(selected + 1, items.size()));
			return true;
		}
		if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) {
			select(Math.floorMod(selected - 1, items.size()));
			return true;
		}
		if (event.isConfirmation() || key == GLFW.GLFW_KEY_SPACE) {
			items.get(selected).activate();
			return true;
		}
		if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9 && key - GLFW.GLFW_KEY_1 < items.size()) {
			select(key - GLFW.GLFW_KEY_1);
			items.get(selected).activate();
			return true;
		}
		if (key == GLFW.GLFW_KEY_R) {
			LastSession.Entry entry = resumable();
			if (entry != null) {
				UiSounds.click();
				resume(entry);
				return true;
			}
		}
		var bind = nocturne.preferences().clickGuiKey.bind();
		if (bind.device() == dev.nocturne.client.keybind.Bind.Device.KEYBOARD && bind.code() == key) {
			minecraft.setScreen(new ClickGuiScreen(this));
			return true;
		}
		return false;
	}

	private void select(int index) {
		if (index != selected) {
			selected = index;
			UiSounds.click();
		}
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

	// ------------------------------------------------------------------ widgets

	private double lastMx = Double.NaN, lastMy = Double.NaN;

	@Override
	public void render(GuiGraphics g, int mx, int my, float partialTick) {
		super.render(g, mx, my, partialTick);
		lastMx = mouseX;
		lastMy = mouseY;
	}

	private final class MenuItem extends Widget {
		final Group group;
		final char icon;
		final String labelKey;
		final String descKey;
		final Runnable action;
		final Anim enter = new Anim(playIntro ? 0 : 1, 11);
		final Anim active = new Anim(0, 16);
		final Anim hover = new Anim(0, 12);
		int index;

		MenuItem(Group group, char icon, String labelKey, String descKey, Runnable action) {
			this.group = group;
			this.icon = icon;
			this.labelKey = labelKey;
			this.descKey = descKey;
			this.action = action;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			boolean hovered = UiHost.isHoverable(this, mx, my);
			if (hovered && selected != index && Math.abs(mx - lastMx) + Math.abs(my - lastMy) > 0) selected = index;
			float a = active.update(selected == index);
			float hv = hover.update(hovered && selected != index);

			boolean exit = group == Group.EXIT;
			int tone = exit ? Theme.DANGER : Theme.accent();
			float on = Math.max(a, hv * 0.6f);
			if (on > 0.01f) {
				Render2D.roundRect(g, x, y, w, h, 9, Colors.withAlpha(tone, 0.16f * on));
				Render2D.roundOutline(g, x, y, w, h, 9, Colors.withAlpha(tone, 0.28f * on));
				if (!exit) Render2D.glow(g, x + 16, y + h / 2f, 22, 14, Colors.withAlpha(tone, 0.22f * a));
			}

			float ix = x + 15;
			float cy = y + h / 2f;
			int base = exit ? Colors.mix(Theme.TEXT_MUTED, Theme.DANGER, 0.35f) : Theme.TEXT_SECONDARY;
			int hi = exit ? Theme.DANGER : Theme.TEXT_PRIMARY;
			Text.icon(g, icon, FontRole.ICONS_SMALL, ix, cy, Colors.mix(base, exit ? hi : tone, on));
			Text.drawMiddle(g, Lang.t(labelKey), FontRole.MEDIUM, ix + 16 + 3 * a, y, h, Colors.mix(base, hi, on));
			if (a > 0.01f) {
				Text.icon(g, Icons.CHEVRON_RIGHT, FontRole.ICONS_SMALL, x + w - 14 - (1 - a) * 6, cy, Colors.withAlpha(hi, 0.8f * a));
			}
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			selected = index;
			activate();
			return true;
		}

		@Override
		public void activate() {
			UiSounds.click();
			action.run();
		}
	}

	private final class ResumeCard extends Widget {
		final Anim enter = new Anim(playIntro ? 0 : 1, 11);
		LastSession.Entry entry;

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			int fill = Colors.mix(
					Colors.withAlpha(Theme.accent(), 0.10f),
					Colors.withAlpha(Theme.accent(), 0.22f), hv);
			Render2D.roundRect(g, x, y, w, h, 10, fill);
			Render2D.roundOutline(g, x, y, w, h, 10,
					Colors.mix(Colors.withAlpha(Theme.accent(), 0.4f), Colors.withAlpha(Theme.accent(), 0.85f), hv));

			float d = 26;
			Render2D.circle(g, x + 12 + d / 2f, y + h / 2f, d / 2f, Theme.accent());
			Text.icon(g, Icons.PLAY, FontRole.ICONS_SMALL, x + 12 + d / 2f + 0.5f, y + h / 2f, 0xFF0B0B14);

			float tx = x + 12 + d + 12;
			String kind = Lang.t(entry.kind() == LastSession.Kind.WORLD ? "nocturne.menu.resume.world" : "nocturne.menu.resume.server");
			Text.drawTracked(g, kind.toUpperCase(Locale.ROOT), FontRole.SMALL, tx, y + 11, Theme.TEXT_SECONDARY, 1.4f);
			Text.draw(g, Text.ellipsize(entry.name(), FontRole.MEDIUM, w - (tx - x) - 28),
					FontRole.MEDIUM, tx, y + 25, Theme.TEXT_PRIMARY);
			Text.icon(g, Icons.ARROW_RIGHT, FontRole.ICONS_SMALL, x + w - 16 + hv * 2, y + h / 2f,
					Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || entry == null || !UiHost.isHoverable(this, mx, my)) return false;
			UiSounds.click();
			resume(entry);
			return true;
		}
	}

	private static final class TextLink extends Widget {
		private final Supplier<String> label;
		private final Runnable action;

		TextLink(Supplier<String> label, Runnable action) {
			this.label = label;
			this.action = action;
		}

		@Override
		public void render(GuiGraphics g, double mx, double my) {
			float hv = hoverAmount(mx, my);
			Render2D.roundRect(g, x, y, w, h, 6, Colors.withAlpha(Theme.SURFACE_ELEVATED, 0.5f + 0.4f * hv));
			Text.drawMiddle(g, label.get(), FontRole.SMALL, x + 8, y, h,
					Colors.mix(Theme.TEXT_SECONDARY, Theme.TEXT_PRIMARY, hv));
		}

		@Override
		public boolean mouseClicked(double mx, double my, int button) {
			if (button != 0 || !UiHost.isHoverable(this, mx, my)) return false;
			UiSounds.click();
			action.run();
			return true;
		}
	}
}
