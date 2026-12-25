package dev.nocturne.client.core;

import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.i18n.Lang;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.ui.navigation.Nav;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import dev.nocturne.client.ui.screen.MainMenuScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;

import java.util.ArrayList;
import java.util.List;

/**
 * Development self-test, enabled only with {@code -Dnocturne.uitest=true}: walks through every ClickGUI page and
 * the HUD editor, saves a real screenshot of each into {@code screenshots/nocturne-uitest-*.png}, then quits.
 * Any exception thrown while rendering surfaces in the log exactly as it would for a player.
 */
final class UiSelfTest {
	private static final int STEP_TICKS = 14;

	private final List<Runnable> steps = new ArrayList<>();
	private int tick;
	private int index = -1;
	private ClickGuiScreen gui;
	/** Frames still to capture, one per tick (20 per second), to check transitions frame by frame. */
	private int burstRemaining;
	private int burstFrame;
	private String burstName;

	static boolean enabled() {
		return Boolean.getBoolean("nocturne.uitest");
	}

	UiSelfTest(Nocturne nocturne) {
		Minecraft mc = Minecraft.getInstance();
		if (System.getenv("NOCTURNE_TEST_SERVERS") != null) {
			servers(nocturne, mc);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_WORLDS") != null) {
			worlds(nocturne, mc);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_CREATE") != null) {
			creation(nocturne, mc);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_GUI") != null) {
			gui(nocturne, mc);
			return;
		}
		if (System.getenv("NOCTURNE_TEST_MENU") != null) {
			menu(nocturne, mc);
			return;
		}
		// Real key presses through Minecraft's keyboard handler, exactly like a player pressing the keys.
		int rshift = org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT_SHIFT;
		steps.add(() -> check(mc, "Nocturne main menu replaces the title screen", MainMenuScreen.class));
		steps.add(() -> {
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), mc.getWindow().getWidth() * 0.15, mc.getWindow().getHeight() * 0.3);
			shot("00-main-menu");
		});
		steps.add(() -> {
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), mc.getWindow().getWidth() * 0.95, mc.getWindow().getHeight() * 0.9);
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN);
		});
		steps.add(() -> shot("00-main-menu-keyboard"));
		steps.add(() -> {
			nocturne.lastSession().setForTest(new LastSession.Entry(LastSession.Kind.SERVER, "play.example.net", "Example Network", 0L));
			mc.setScreen(new MainMenuScreen());
		});
		steps.add(() -> {
			shot("00-main-menu-resume");
			nocturne.lastSession().setForTest(null);
		});
		steps.add(() -> MainMenuScreen.testPointer = new float[]{0.98f, 0.95f});
		steps.add(() -> shot("00-main-menu-look-right-down"));
		steps.add(() -> MainMenuScreen.testPointer = new float[]{0.02f, 0.02f});
		steps.add(() -> {
			shot("00-main-menu-look-left-up");
			MainMenuScreen.testPointer = null;
		});
		steps.add(() -> {
			nocturne.preferences().customMainMenu.set(false);
			mc.setScreen(new TitleScreen());
		});
		steps.add(() -> {
			check(mc, "vanilla title screen when the menu is switched off", TitleScreen.class);
			shot("00-vanilla-title");
			nocturne.preferences().customMainMenu.set(true);
			mc.setScreen(new TitleScreen());
		});
		steps.add(() -> check(mc, "menu switched back on", MainMenuScreen.class));
		steps.add(() -> pressKey(mc, rshift));
		steps.add(() -> check(mc, "open key on title screen opens Nocturne", ClickGuiScreen.class));
		steps.add(() -> pressKey(mc, rshift));
		steps.add(() -> check(mc, "open key again closes Nocturne (and does not reopen it)", MainMenuScreen.class));
		steps.add(() -> {
			nocturne.preferences().clickGuiKey.set(dev.nocturne.client.keybind.Bind.key(org.lwjgl.glfw.GLFW.GLFW_KEY_K));
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_K);
		});
		steps.add(() -> check(mc, "changed key (K) opens Nocturne", ClickGuiScreen.class));
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_K);
			nocturne.preferences().clickGuiKey.reset();
		});
		steps.add(() -> check(mc, "changed key closes Nocturne", MainMenuScreen.class));
		steps.add(() -> {
			gui = new ClickGuiScreen(mc.screen);
			mc.setScreen(gui);
			gui.navigate(Nav.OVERVIEW);
		});
		steps.add(() -> shot("01-overview"));
		for (Nav nav : Nav.values()) {
			if (nav == Nav.OVERVIEW) continue;
			steps.add(() -> gui.navigate(nav));
			steps.add(() -> shot(String.format("%02d-%s", nav.ordinal() + 1, nav.name().toLowerCase())));
		}
		steps.add(() -> mc.setScreen(new dev.nocturne.client.ui.screen.SkinEditorScreen(gui,
				dev.nocturne.client.skin.Skins.defaultSkin(mc.getUser().getProfileId()), "test")));
		steps.add(() -> {});
		steps.add(() -> shot("30-skin-editor"));
		steps.add(() -> mc.setScreen(gui));
		// Chat with sample data: the test account is offline, so the real chat only shows its sign-in notice.
		steps.add(() -> {
			ChatDemo.install();
			gui.navigate(Nav.CHAT);
		});
		steps.add(() -> {
			if (gui.currentPage() instanceof dev.nocturne.client.ui.screen.page.ChatPage chat) chat.showConversationWith("f-luna");
		});
		steps.add(() -> {});
		steps.add(() -> {});
		steps.add(() -> shot("07-chat-conversation"));
		steps.add(() -> {
			if (gui.currentPage() instanceof dev.nocturne.client.ui.screen.page.ChatPage chat) chat.showConversationWith("f-kai");
			ChatDemo.popup();
		});
		steps.add(() -> {});
		steps.add(() -> {});
		steps.add(() -> shot("07-chat-other"));
		steps.add(() -> {
			Module crosshair = nocturne.modules().get("crosshair");
			gui.openModule(crosshair);
		});
		steps.add(() -> shot("10-crosshair-detail"));
		steps.add(() -> gui.navigate(Nav.HUD));
		steps.add(() -> shot("11-hud-detail"));
		steps.add(() -> gui.setQuery("zo"));
		steps.add(() -> shot("12-search"));
		steps.add(() -> {
			gui.setQuery("");
			mc.setScreen(new HudEditorScreen(gui));
		});
		steps.add(() -> shot("13-hud-editor"));
		steps.add(() -> {
			if (mc.screen instanceof HudEditorScreen editor) editor.selectForTest(nocturne.modules().get("coordinates"));
		});
		steps.add(() -> shot("13-hud-editor-selected"));
		steps.add(() -> {
			nocturne.preferences().language.set(Lang.Language.FRENCH);
			gui = new ClickGuiScreen(null);
			mc.setScreen(gui);
			gui.navigate(Nav.OVERVIEW);
		});
		steps.add(() -> shot("14-overview-fr"));
		steps.add(() -> gui.navigate(Nav.PROFILES));
		steps.add(() -> shot("15-profiles-fr"));
		// Transitions, captured every tick: closing, opening, then a page change.
		steps.add(() -> {
			gui.onClose();
			burst("anim-close", 6);
		});
		steps.add(() -> {
			gui = new ClickGuiScreen(null);
			mc.setScreen(gui);
			gui.navigate(Nav.OVERVIEW);
			burst("anim-open", 6);
		});
		steps.add(() -> {
			gui.navigate(Nav.VISUAL);
			burst("anim-page", 5);
		});
		// Rendering matrix: window size × Minecraft GUI scale × Nocturne interface scale.
		int[][] matrix = {{1920, 1080, 0, 100}, {1280, 720, 2, 100}, {1600, 900, 3, 125}, {1920, 1080, 4, 150}, {1024, 600, 2, 100}};
		for (int[] config : matrix) {
			String tag = config[0] + "x" + config[1] + "-gs" + config[2] + "-ui" + config[3];
			steps.add(() -> {
				nocturne.preferences().language.set(Lang.Language.ENGLISH);
				org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), config[0], config[1]);
				mc.options.guiScale().set(config[2]);
				nocturne.appearance().uiScale.set(config[3] / 100.0);
				gui = new ClickGuiScreen(null);
				mc.setScreen(gui);
				gui.navigate(Nav.OVERVIEW);
			});
			steps.add(() -> {
				mc.resizeDisplay();
				Nocturne.LOG.info("UI self-test matrix {}: framebuffer {}x{}, gui scale {}", tag, mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.getWindow().getGuiScale());
			});
			steps.add(() -> shot("m-" + tag + "-overview"));
			steps.add(() -> mc.setScreen(new MainMenuScreen()));
			steps.add(() -> {
				shot("m-" + tag + "-menu");
				gui = new ClickGuiScreen(null);
				mc.setScreen(gui);
			});
			steps.add(() -> gui.openModule(nocturne.modules().get("crosshair")));
			steps.add(() -> shot("m-" + tag + "-module"));
			steps.add(() -> gui.navigate(Nav.APPEARANCE));
			steps.add(() -> shot("m-" + tag + "-appearance"));
		}
		steps.add(() -> {
			mc.options.guiScale().set(0);
			nocturne.appearance().uiScale.reset();
			org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), 854, 480);
		});
		steps.add(() -> {
			mc.resizeDisplay();
			nocturne.preferences().language.set(Lang.Language.ENGLISH);
			var controls = new net.minecraft.client.gui.screens.options.controls.KeyBindsScreen(null, mc.options);
			mc.setScreen(controls);
			controls.mouseScrolled(controls.width / 2.0, controls.height / 2.0, 0, -1000);
		});
		steps.add(() -> shot("16-vanilla-controls"));
		steps.add(() -> {
			// Nocturne → Controls
			var setting = nocturne.preferences().clickGuiKey;
			net.minecraft.client.KeyMapping mapping = net.minecraft.client.KeyMapping.get("key.nocturne.open");
			setting.set(dev.nocturne.client.keybind.Bind.key(org.lwjgl.glfw.GLFW.GLFW_KEY_K));
			Nocturne.LOG.info("UI self-test sync to Controls: {}", mapping == null ? "MISSING" : mapping.saveString());
			// Controls → Nocturne (picked up on the next tick)
			if (mapping != null) mapping.setKey(com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM.getOrCreate(org.lwjgl.glfw.GLFW.GLFW_KEY_J));
		});
		steps.add(() -> {
			var setting = nocturne.preferences().clickGuiKey;
			Nocturne.LOG.info("UI self-test sync from Controls: {}", setting.bind().serialize());
			setting.reset();
			Nocturne.LOG.info("UI self-test finished");
			mc.stop();
		});
	}

	/** The main menu alone: every destination, a turn of the sky, a shortcut, a dive, window sizes. */
	private void menu(Nocturne nocturne, Minecraft mc) {
		int[][] sizes = {{1920, 1080}, {1280, 720}, {854, 480}, {2560, 1080}};
		steps.add(() -> {
			nocturne.preferences().language.set(Lang.Language.FRENCH);
			nocturne.lastSession().setForTest(new LastSession.Entry(LastSession.Kind.SERVER, "play.example.net", "Example SMP", System.currentTimeMillis() - 7_300_000L));
			org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), 1920, 1080);
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), 1200, 400);
		});
		steps.add(() -> {
			mc.resizeDisplay();
			MainMenuScreen.replayIntroForTest();
			mc.setScreen(new MainMenuScreen());
			burst("menu-intro", 50);
		});
		steps.add(() -> {
		});
		for (int i = 0; i < 7; i++) {
			int n = i;
			steps.add(() -> ((MainMenuScreen) mc.screen).showForTest(n));
			steps.add(() -> {
			});
			steps.add(() -> shot("menu-" + n));
		}
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT);
			burst("menu-turn", 12);
		});
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_2));
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN));
		steps.add(() -> shot("menu-shortcut"));
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_UP));
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER);
			burst("menu-dive", 16);
		});
		steps.add(() -> check(mc, "enter opens the world list", dev.nocturne.client.ui.screen.WorldsScreen.class));
		steps.add(() -> mc.setScreen(new MainMenuScreen()));
		for (int[] size : sizes) {
			steps.add(() -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), size[0], size[1]));
			steps.add(() -> mc.resizeDisplay());
			steps.add(() -> {
			});
			steps.add(() -> {
				Nocturne.LOG.info("UI self-test menu at {}x{}: {} fps", size[0], size[1], mc.getFps());
				shot("menu-size-" + size[0] + "x" + size[1]);
			});
		}
		steps.add(() -> {
			nocturne.lastSession().setForTest(null);
			mc.stop();
		});
	}

	private static void verify(String what, boolean ok, Object detail) {
		Nocturne.LOG.info("UI self-test {}: {} ({})", ok ? "PASS" : "FAIL", what, detail);
	}

	private static String saved(Minecraft mc) {
		var list = new net.minecraft.client.multiplayer.ServerList(mc);
		list.load();
		StringBuilder names = new StringBuilder();
		for (int i = 0; i < list.size(); i++) names.append(i == 0 ? "" : ",").append(list.get(i).name);
		return names.toString();
	}

	/** The server list, against local status servers on ports 25601.. (tools/fake_servers.py). Needs an empty list. */
	private void servers(Nocturne nocturne, Minecraft mc) {
		var S = net.minecraft.client.multiplayer.ServerData.Type.OTHER;
		String[] names = {"Hypernova", "Verdania SMP", "Crimson PvP", "Skyline Network", "Мир Полуночи", "Vieux serveur", "Le Lagon"};
		steps.add(() -> {
			if (!saved(mc).isEmpty()) throw new IllegalStateException("The server list of the test instance is not empty");
			nocturne.preferences().language.set(Lang.Language.FRENCH);
			org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), 1920, 1080);
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), 1700, 900);
			mc.setScreen(new dev.nocturne.client.ui.screen.MultiplayerScreen(new MainMenuScreen()));
		});
		steps.add(mc::resizeDisplay);
		steps.add(() -> shot("servers-empty"));
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER));
		steps.add(() -> shot("servers-add"));
		steps.add(() -> {
			var screen = (dev.nocturne.client.ui.screen.MultiplayerScreen) mc.screen;
			screen.submitForTest("ADD", "Bad", "bad host:99999999");
			screen.submitForTest("ADD", names[0], "127.0.0.1:25601");
			verify("a server added from the form is saved", saved(mc).equals(names[0]), saved(mc));
			var list = new net.minecraft.client.multiplayer.ServerList(mc);
			list.load();
			for (int i = 1; i < names.length; i++) list.add(new net.minecraft.client.multiplayer.ServerData(names[i], "127.0.0.1:" + (25601 + i), S), false);
			list.save();
			mc.setScreen(new net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen(new TitleScreen()));
			check(mc, "Nocturne's server list replaces the vanilla one", dev.nocturne.client.ui.screen.MultiplayerScreen.class);
			burst("servers-open", 10);
		});
		for (int i = 0; i < names.length; i++) {
			int n = i;
			steps.add(() -> {
			});
			steps.add(() -> {
				shot("servers-" + n);
				pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN);
				if (n == 2) burst("servers-turn", 8);
			});
		}
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_UP);
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE);
		});
		steps.add(() -> shot("servers-delete"));
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER);
			verify("removing a server is saved", !saved(mc).contains("Lagon") && saved(mc).contains("Vieux"), saved(mc));
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_HOME);
			var screen = (dev.nocturne.client.ui.screen.MultiplayerScreen) mc.screen;
			screen.submitForTest("EDIT", "Hypernova 2", "127.0.0.1:25601");
			verify("editing a server is saved", saved(mc).startsWith("Hypernova 2,Verdania SMP,"), saved(mc));
			screen.keyPressed(new net.minecraft.client.input.KeyEvent(org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, 0, org.lwjgl.glfw.GLFW.GLFW_MOD_SHIFT));
			verify("moving a server is saved", saved(mc).startsWith("Verdania SMP,Hypernova 2,"), saved(mc));
		});
		int[][] sizes = {{1280, 720}, {854, 480}, {2560, 1080}};
		for (int[] size : sizes) {
			steps.add(() -> {
				org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().handle());
				org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), size[0], size[1]);
			});
			steps.add(mc::resizeDisplay);
			steps.add(() -> {
			});
			steps.add(() -> shot("servers-size-" + size[0] + "x" + size[1]));
		}
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			burst("servers-back", 14);
		});
		steps.add(() -> {
			check(mc, "escape returns to the main menu", MainMenuScreen.class);
			mc.setScreen(new dev.nocturne.client.ui.screen.MultiplayerScreen(mc.screen));
		});
		steps.add(() -> {
			String before = saved(mc);
			((dev.nocturne.client.ui.screen.MultiplayerScreen) mc.screen).submitForTest("DIRECT", "", "127.0.0.1:25699");
			verify("quick connect leaves the visible list alone", saved(mc).equals(before), saved(mc));
			burst("servers-join", 14);
		});
		steps.add(() -> {
		});
		steps.add(() -> verify("quick connect joins the server", mc.screen instanceof net.minecraft.client.gui.screens.ConnectScreen
				|| mc.screen instanceof net.minecraft.client.gui.screens.DisconnectedScreen, mc.screen));
		steps.add(() -> {
			var list = new net.minecraft.client.multiplayer.ServerList(mc);
			list.load();
			while (list.size() > 0) list.remove(list.get(0));
			if (list.get("127.0.0.1:25699") != null) list.remove(list.get("127.0.0.1:25699"));
			mc.options.lastMpIp = "";
			mc.options.save();
			list.save();
			mc.stop();
		});
	}

	/** The world list, with the worlds of tools/fake_worlds.py next to "Nocturne Test". */
	private static net.minecraft.client.gui.screens.worldselection.WorldCreationUiState creationState(Minecraft mc) {
		return ((dev.nocturne.client.ui.screen.CreationScreen) mc.screen).stateForTest();
	}

	/** World creation: choices reach Minecraft's own settings, its sub-screens come back, and the world opens. */
	private void creation(Nocturne nocturne, Minecraft mc) {
		var modes = net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.class;
		java.nio.file.Path world = mc.gameDirectory.toPath().resolve("saves/nocturne-fake-create");
		int tab = org.lwjgl.glfw.GLFW.GLFW_KEY_TAB, enter = org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
		steps.add(() -> {
			if (java.nio.file.Files.exists(world)) throw new IllegalStateException("Run tools/fake_worlds.py --clean first");
			nocturne.preferences().language.set(Lang.Language.FRENCH);
			org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().handle());
			org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), 1920, 1080);
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), 1850, 90);
		});
		steps.add(() -> {
			mc.resizeDisplay();
			var parent = new dev.nocturne.client.ui.screen.WorldsScreen(new MainMenuScreen());
			mc.setScreen(parent);
			net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> mc.setScreen(parent));
			check(mc, "Nocturne's creation screen replaces the vanilla one", dev.nocturne.client.ui.screen.CreationScreen.class);
		});
		steps.add(() -> {
			shot("create-survival");
			mc.screen.onClose();
			check(mc, "closing goes back to the world list", dev.nocturne.client.ui.screen.WorldsScreen.class);
			var parent = mc.screen;
			net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> mc.setScreen(parent));
		});
		// Loading the world data swallows ticks: leave the new screen time to draw.
		steps.add(() -> {
		});
		steps.add(() -> {
			// The link in the lower right corner; Nocturne's unit is two pixels at this size.
			double px = 2.0 / mc.getWindow().getGuiScale();
			mc.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(mc.screen.width - 58 * px, mc.screen.height - 17 * px, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
			check(mc, "Minecraft's own creation screen stays within reach", net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.class);
			mc.screen.onClose();
			var parent = mc.screen;
			net.minecraft.client.gui.screens.worldselection.CreateWorldScreen.openFresh(mc, () -> mc.setScreen(parent));
			check(mc, "and Nocturne's one is back the next time", dev.nocturne.client.ui.screen.CreationScreen.class);
		});
		String[] types = {"flat", "large_biomes", "amplified", "single_biome_surface"};
		for (int i = 0; i < types.length; i++) {
			int n = i;
			steps.add(() -> {
				var state = creationState(mc);
				state.setGameMode(modes.getEnumConstants()[n % 3]);
				for (var t : state.getNormalPresetList()) {
					if (t.preset().unwrapKey().orElseThrow().identifier().getPath().equals(types[n])) state.setWorldType(t);
				}
			});
			steps.add(() -> shot("create-" + types[n]));
		}
		int[][] sizes = {{1280, 720}, {854, 480}, {2560, 1080}, {1920, 1080}};
		for (int[] size : sizes) {
			steps.add(() -> {
				var state = creationState(mc);
				state.setWorldType(state.getNormalPresetList().getFirst());
				state.setGameMode(modes.getEnumConstants()[0]);
				org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().handle());
				org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), size[0], size[1]);
			});
			steps.add(mc::resizeDisplay);
			steps.add(() -> {
				Nocturne.LOG.info("UI self-test creation at {}x{}: {} fps", size[0], size[1], mc.getFps());
				shot("create-size-" + size[0] + "x" + size[1]);
			});
		}
		steps.add(() -> {
			// The first field is the second thing Tab reaches: the back arrow is not a stop.
			pressKey(mc, tab);
			for (int i = 0; i < 40; i++) pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE);
			for (char c : "nocturne-fake-create".toCharArray()) mc.screen.charTyped(new net.minecraft.client.input.CharacterEvent(c, 0));
			verify("typing sets the world name", creationState(mc).getName().equals("nocturne-fake-create"), creationState(mc).getName());
			pressKey(mc, tab);
			pressKey(mc, tab);
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE);
			verify("the keyboard picks Creative", creationState(mc).getGameMode() == modes.getEnumConstants()[2], creationState(mc).getGameMode());
			creationState(mc).setSeed("2026");
			var state = creationState(mc);
			((dev.nocturne.client.mixin.CreateWorldScreenAccessor) (Object) ((dev.nocturne.client.ui.screen.CreationScreen) mc.screen).engineForTest())
					.nocturne$dataPacks(state.getSettings().dataConfiguration());
			check(mc, "data packs open", net.minecraft.client.gui.screens.packs.PackSelectionScreen.class);
			mc.screen.onClose();
			check(mc, "data packs come back to Nocturne's screen", dev.nocturne.client.ui.screen.CreationScreen.class);
			verify("with every choice kept", creationState(mc) == state && state.getName().equals("nocturne-fake-create"), state.getName());
		});
		steps.add(() -> {
			shot("create-ready");
			pressKey(mc, enter);
			burst("create-dive", 12);
		});
		for (int i = 0; i < 14; i++) steps.add(() -> {
		});
		steps.add(() -> {
			var server = mc.getSingleplayerServer();
			verify("the world opens with its name, mode and seed", mc.level != null && server != null
					&& server.getWorldData().getLevelName().equals("nocturne-fake-create")
					&& server.getWorldData().getGameType() == net.minecraft.world.level.GameType.CREATIVE
					&& server.getWorldData().worldGenOptions().seed() == 2026, mc.screen);
			mc.stop();
		});
	}

	/** The Nocturne menu: every moon answers to a click where it is drawn, at several window sizes. */
	private void gui(Nocturne nocturne, Minecraft mc) {
		steps.add(() -> nocturne.preferences().language.set(Lang.Language.FRENCH));
		for (int[] size : new int[][]{{1920, 1080}, {1280, 720}, {854, 480}, {2560, 1080}}) {
			String tag = size[0] + "x" + size[1];
			steps.add(() -> {
				org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().handle());
				org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), size[0], size[1]);
			});
			steps.add(() -> {
				mc.resizeDisplay();
				gui = new ClickGuiScreen(new MainMenuScreen());
				mc.setScreen(gui);
				gui.navigate(Nav.OVERVIEW);
				if (size[0] == 1920) burst("gui-open", 10);
			});
			steps.add(() -> {
				StringBuilder wrong = new StringBuilder();
				for (Nav nav : Nav.values()) {
					float[] at = gui.dialForTest(nav);
					gui.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(at[0], at[1], new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
					if (gui.navForTest() != nav) wrong.append(nav).append("->").append(gui.navForTest()).append(' ');
				}
				verify("every moon opens its page at " + tag, wrong.isEmpty(), wrong);
				gui.navigate(Nav.OVERVIEW);
			});
			// Each step captures one page and opens the next, which then has the whole step to settle.
			List<Nav> pages = size[0] == 1920 ? List.of(Nav.values()) : List.of(Nav.OVERVIEW, Nav.COMBAT, Nav.CHAT, Nav.APPEARANCE);
			for (int i = 0; i < pages.size(); i++) {
				Nav shown = pages.get(i), next = i + 1 < pages.size() ? pages.get(i + 1) : null;
				steps.add(() -> {
					shot("gui-" + tag + "-" + shown.name().toLowerCase());
					if (next != null) {
						gui.navigate(next);
						return;
					}
					gui.openModule(nocturne.modules().get("crosshair"));
					float[] at = gui.dialForTest(Nav.HUD);
					double s = mc.getWindow().getGuiScale();
					org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), at[0] * s, at[1] * s);
				});
			}
			steps.add(() -> {
				shot("gui-" + tag + "-module");
				var module = nocturne.modules().get("crosshair");
				boolean before = module.isEnabled();
				boolean[] seen = new boolean[3];
				for (int i = 0; i < 3; i++) {
					gui.mouseClicked(gui.orbForTest(module, i == 1 ? 1 : 0), false);
					seen[i] = module.isEnabled();
				}
				verify("a click switches a module, a right click does not, at " + tag, seen[0] != before && seen[1] == seen[0] && seen[2] == before, "");
				gui.setQuery("zo");
			});
			steps.add(() -> shot("gui-" + tag + "-search"));
		}
		steps.add(() -> {
			Nocturne.LOG.info("UI self-test finished at {} fps", mc.getFps());
			mc.stop();
		});
	}

	private void worlds(Nocturne nocturne, Minecraft mc) {
		java.nio.file.Path saves = mc.gameDirectory.toPath().resolve("saves");
		int right = org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, left = org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, enter = org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER;
		steps.add(() -> {
			if (!mc.getLevelSource().levelExists("nocturne-fake-6")) throw new IllegalStateException("Run tools/fake_worlds.py first");
			nocturne.preferences().language.set(Lang.Language.FRENCH);
			org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), 1920, 1080);
			org.lwjgl.glfw.GLFW.glfwSetCursorPos(mc.getWindow().handle(), 1850, 700);
		});
		steps.add(() -> {
			mc.resizeDisplay();
			mc.setScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(new TitleScreen()));
			check(mc, "Nocturne's world list replaces the vanilla one", dev.nocturne.client.ui.screen.WorldsScreen.class);
			burst("worlds-open", 12);
		});
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_HOME));
		for (int i = 0; i < 7; i++) {
			int n = i;
			steps.add(() -> {
			});
			steps.add(() -> {
				shot("worlds-" + n);
				pressKey(mc, right);
				if (n == 1) burst("worlds-turn", 8);
			});
		}
		steps.add(() -> {
			for (char c : "royaume".toCharArray()) mc.screen.charTyped(new net.minecraft.client.input.CharacterEvent(c, 0));
		});
		steps.add(() -> {
		});
		steps.add(() -> {
			shot("worlds-search");
			pressKey(mc, enter);
			((dev.nocturne.client.ui.screen.WorldsScreen) mc.screen).renameForTest("Royaume Ecarlate II");
		});
		steps.add(() -> {
			String now;
			try (var access = mc.getLevelSource().createAccess("nocturne-fake-2")) {
				now = access.getSummary(access.getDataTag()).getLevelName();
			} catch (java.io.IOException e) {
				now = e.toString();
			}
			verify("renaming a world is saved", now.equals("Royaume Ecarlate II"), now);
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE);
		});
		steps.add(() -> {
			shot("worlds-delete");
			pressKey(mc, enter);
			verify("enter alone does not delete a world", java.nio.file.Files.exists(saves.resolve("nocturne-fake-2")), saves);
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_DELETE);
			pressKey(mc, right);
			pressKey(mc, enter);
			verify("deleting removes that world only", !java.nio.file.Files.exists(saves.resolve("nocturne-fake-2"))
					&& java.nio.file.Files.exists(saves.resolve("nocturne-fake-1")) && java.nio.file.Files.exists(saves.resolve("Nocturne Test")), saves);
		});
		steps.add(() -> shot("worlds-none"));
		steps.add(() -> {
			mc.setScreen(new dev.nocturne.client.ui.screen.WorldsScreen(new MainMenuScreen()));
		});
		steps.add(() -> pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_HOME));
		steps.add(() -> pressKey(mc, right));
		steps.add(() -> ((dev.nocturne.client.ui.screen.WorldsScreen) mc.screen).editForTest());
		int[][] sizes = {{1920, 1080}, {1280, 720}, {854, 480}, {2560, 1080}};
		for (int[] size : sizes) {
			steps.add(() -> {
				org.lwjgl.glfw.GLFW.glfwRestoreWindow(mc.getWindow().handle());
				org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), size[0], size[1]);
			});
			steps.add(mc::resizeDisplay);
			steps.add(() -> {
				shot("worlds-edit-" + size[0] + "x" + size[1]);
				pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			});
			steps.add(() -> {
			});
			steps.add(() -> {
				Nocturne.LOG.info("UI self-test worlds at {}x{}: {} fps", size[0], size[1], mc.getFps());
				shot("worlds-size-" + size[0] + "x" + size[1]);
				((dev.nocturne.client.ui.screen.WorldsScreen) mc.screen).editForTest();
			});
		}
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE);
			((dev.nocturne.client.ui.screen.WorldsScreen) mc.screen).recreateForTest();
			check(mc, "re-create opens the creation screen", dev.nocturne.client.ui.screen.CreationScreen.class);
		});
		steps.add(() -> {
			shot("worlds-recreate");
			mc.screen.onClose();
			check(mc, "and comes back to the list", dev.nocturne.client.ui.screen.WorldsScreen.class);
		});
		steps.add(() -> {
			pressKey(mc, org.lwjgl.glfw.GLFW.GLFW_KEY_HOME);
			pressKey(mc, enter);
			burst("worlds-dive", 14);
		});
		for (int i = 0; i < 12; i++) steps.add(() -> {
		});
		steps.add(() -> {
			verify("enter opens the last played world", mc.level != null, mc.screen);
			mc.stop();
		});
	}

	void tick(Minecraft mc) {
		if (index < 0) {
			if (!(mc.screen instanceof TitleScreen || mc.screen instanceof MainMenuScreen) || mc.getOverlay() != null) return;
			index = 0;
			tick = 0;
		}
		if (burstRemaining > 0) {
			shot(burstName + "-" + burstFrame++);
			burstRemaining--;
			return;
		}
		if (++tick < STEP_TICKS || index >= steps.size()) return;
		tick = 0;
		Runnable step = steps.get(index++);
		Nocturne.LOG.info("UI self-test step {}/{}", index, steps.size());
		step.run();
	}

	private void burst(String name, int frames) {
		burstName = name;
		burstFrame = 0;
		burstRemaining = frames;
	}

	private static void check(Minecraft mc, String what, Class<?> expected) {
		boolean ok = expected.isInstance(mc.screen);
		Nocturne.LOG.info("UI self-test {}: {} ({})", ok ? "PASS" : "FAIL", what, mc.screen == null ? "no screen" : mc.screen.getClass().getSimpleName());
	}

	private static void pressKey(Minecraft mc, int key) {
		try {
			// Found by its parameters: its name is another one in the released jar.
			var method = java.util.Arrays.stream(net.minecraft.client.KeyboardHandler.class.getDeclaredMethods())
					.filter(m -> java.util.Arrays.equals(m.getParameterTypes(), new Class<?>[]{long.class, int.class, net.minecraft.client.input.KeyEvent.class}))
					.findFirst().orElseThrow(NoSuchMethodException::new);
			method.setAccessible(true);
			long window = mc.getWindow().handle();
			int scancode = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key);
			method.invoke(mc.keyboardHandler, window, org.lwjgl.glfw.GLFW.GLFW_PRESS, new net.minecraft.client.input.KeyEvent(key, scancode, 0));
			method.invoke(mc.keyboardHandler, window, org.lwjgl.glfw.GLFW.GLFW_RELEASE, new net.minecraft.client.input.KeyEvent(key, scancode, 0));
		} catch (ReflectiveOperationException e) {
			Nocturne.LOG.error("UI self-test could not press a key", e);
		}
	}

	private static void shot(String name) {
		Minecraft mc = Minecraft.getInstance();
		Screenshot.grab(mc.gameDirectory, "nocturne-uitest-" + name + ".png", mc.getMainRenderTarget(), 1,
				message -> Nocturne.LOG.info("UI self-test: {}", message.getString()));
	}
}
