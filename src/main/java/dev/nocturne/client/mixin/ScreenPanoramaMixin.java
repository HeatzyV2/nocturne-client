package dev.nocturne.client.mixin;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.ui.rendering.NightScene;
import dev.nocturne.client.ui.screen.Voyage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The world list, the server list and the options keep the landscape of Nocturne's main menu behind them. */
@Mixin(Screen.class)
public abstract class ScreenPanoramaMixin {
	@Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
	private void nocturne$landscape(GuiGraphics g, float partialTick, CallbackInfo ci) {
		Nocturne nocturne = Nocturne.get();
		if (nocturne == null || !nocturne.preferences().customMainMenu.value() || (Object) this instanceof TitleScreen) return;
		if (!Voyage.draw(g)) NightScene.draw(g, g.guiWidth(), g.guiHeight(), 0, 0);
		ci.cancel();
	}
}
