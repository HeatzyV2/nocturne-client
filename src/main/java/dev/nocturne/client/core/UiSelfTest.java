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
	private static final int STEP_TICKS = 25;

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
			var method = net.minecraft.client.KeyboardHandler.class.getDeclaredMethod("keyPress", long.class, int.class, net.minecraft.client.input.KeyEvent.class);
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
