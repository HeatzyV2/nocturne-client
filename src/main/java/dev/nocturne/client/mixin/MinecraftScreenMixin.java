package dev.nocturne.client.mixin;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.screen.CreationScreen;
import dev.nocturne.client.ui.screen.MainMenuScreen;
import dev.nocturne.client.ui.screen.MultiplayerScreen;
import dev.nocturne.client.ui.screen.Voyage;
import dev.nocturne.client.ui.screen.WorldsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows Nocturne's main menu wherever Minecraft would show its title screen (startup, disconnect, quitting a
 * world), and Nocturne's server list, world list and world creation instead of the vanilla ones. Only the exact vanilla
 * class is replaced, never a subclass from another mod, and any failure keeps the vanilla screen so the game always starts.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftScreenMixin {
	/** The trip to and from a world follows the screens Minecraft opens. */
	@Inject(method = "setScreen", at = @At("HEAD"))
	private void nocturne$voyage(Screen screen, CallbackInfo ci) {
		Voyage.onScreen(screen);
	}

	@ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
	private Screen nocturne$mainMenu(Screen screen) {
		if (screen == null || screen.getClass() != TitleScreen.class && screen.getClass() != JoinMultiplayerScreen.class && screen.getClass() != SelectWorldScreen.class && screen.getClass() != CreateWorldScreen.class) return screen;
		try {
			Nocturne nocturne = Nocturne.get();
			if (nocturne == null || !nocturne.preferences().customMainMenu.value()) return screen;
			if (screen.getClass() == TitleScreen.class) return new MainMenuScreen();
			if (screen instanceof CreateWorldScreen creation) return CreationScreen.of(creation);
			return screen.getClass() == SelectWorldScreen.class ? new WorldsScreen(new TitleScreen()) : new MultiplayerScreen(new TitleScreen());
		} catch (RuntimeException | LinkageError e) {
			Nocturne.LOG.error("Nocturne main menu failed; showing the vanilla screen", e);
			return screen;
		}
	}
}
