package dev.nocturne.client.core;

import dev.nocturne.client.core.event.AttackEvent;
import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.core.event.WorldChangeEvent;
import dev.nocturne.client.hud.HudEditorScreen;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.combat.TrainingDummyModule;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

/** Connects Nocturne to Minecraft and Fabric events. The only place that knows about Fabric event classes. */
final class ClientLifecycle {
	private ClientLifecycle() {
	}

	static void register(Nocturne nocturne) {
		ClientLifecycleEvents.CLIENT_STARTED.register(client -> nocturne.start());
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> nocturne.shutdown());

		UiSelfTest selfTest = UiSelfTest.enabled() ? new UiSelfTest(nocturne) : null;
		WorldSelfTest worldTest = WorldSelfTest.enabled() ? new WorldSelfTest(nocturne) : null;
		PerfSelfTest perfTest = PerfSelfTest.enabled() ? new PerfSelfTest(nocturne) : null;
		PerformanceMode performance = new PerformanceMode(nocturne);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			performance.tick(client);
			if (selfTest != null) selfTest.tick(client);
			if (worldTest != null) worldTest.tick(client);
			if (perfTest != null) perfTest.tick(client);
			TickEvent.INSTANCE.client = client;
			nocturne.bus().post(TickEvent.INSTANCE);
			nocturne.hud().tick(client);
			nocturne.keybinds().tick();
			nocturne.config().tick(System.currentTimeMillis());
			nocturne.notifications().tick();
		});

		ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
			nocturne.lastSession().record(client);
			nocturne.bus().post(new WorldChangeEvent(true));
		});
		// The vanilla title screen (shown when the Nocturne menu is switched off) gets a way back.
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen.getClass() != net.minecraft.client.gui.screens.TitleScreen.class) return;
			net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(net.minecraft.client.gui.components.Button.builder(
					net.minecraft.network.chat.Component.translatable("nocturne.menu.back_to_nocturne"), b -> {
						nocturne.preferences().customMainMenu.set(true);
						client.setScreen(new dev.nocturne.client.ui.screen.MainMenuScreen());
					}).bounds(w - 106, 6, 100, 20).build());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> nocturne.bus().post(new WorldChangeEvent(false)));

		// Fires on the client when the local player attacks: observation only, except hits on the client-side training dummy.
		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() && player == Minecraft.getInstance().player) {
				nocturne.bus().post(new AttackEvent(entity, System.currentTimeMillis()));
				if (TrainingDummyModule.is(entity)) {
					Hooks.dummy.hit(Minecraft.getInstance().player);
					return InteractionResult.FAIL; // the server does not know the dummy: send nothing
				}
			}
			return InteractionResult.PASS;
		});
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) ->
				level.isClientSide() && TrainingDummyModule.is(entity) ? InteractionResult.FAIL : InteractionResult.PASS);

		// The ClickGUI key also works on the title screen, so the client can be configured before joining a world.
		nocturne.bus().subscribe(dev.nocturne.client.core.event.KeyInputEvent.class, event -> {
			Minecraft mc = Minecraft.getInstance();
			if (event.action() != org.lwjgl.glfw.GLFW.GLFW_PRESS) return;
			// Only when the title screen received the key and is still shown (not when the key just closed Nocturne).
			if (!(event.screenAtPress() instanceof net.minecraft.client.gui.screens.TitleScreen title) || mc.screen != title) return;
			var bind = nocturne.preferences().clickGuiKey.bind();
			if (bind.device() == dev.nocturne.client.keybind.Bind.Device.KEYBOARD && bind.code() == event.key()) {
				mc.setScreen(new ClickGuiScreen(title));
			}
		});
		nocturne.keybinds().registerGlobal("clickgui", "nocturne.keybind.clickgui", nocturne.preferences().clickGuiKey,
				() -> Minecraft.getInstance().setScreen(new ClickGuiScreen(null)));
		nocturne.keybinds().registerGlobal("hud_editor", "nocturne.keybind.hud_editor", nocturne.preferences().hudEditorKey,
				() -> Minecraft.getInstance().setScreen(new HudEditorScreen(null)));

		HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, "notifications"),
				(graphics, delta) -> {
					if (perfTest != null) perfTest.frame();
					dev.nocturne.client.ui.screen.Voyage.hud(graphics);
					if (!(Minecraft.getInstance().screen instanceof dev.nocturne.client.ui.screen.NocturneScreen)) {
						nocturne.notifications().render(graphics);
						dev.nocturne.client.ui.ChatToasts.render(graphics);
					}
				});
		dev.nocturne.client.online.ChatService.get().onIncoming(dev.nocturne.client.ui.ChatToasts::push);
	}
}
