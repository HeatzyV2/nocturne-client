package dev.nocturne.client.mixin;

import dev.nocturne.client.ui.screen.Voyage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Voyage: Minecraft's waiting screens show the trip as it is, without their blur and their dark layer. */
@Mixin(Screen.class)
public abstract class VoyageScreenMixin {
	@Inject(method = "renderBlurredBackground", at = @At("HEAD"), cancellable = true)
	private void nocturne$noBlur(GuiGraphics g, CallbackInfo ci) {
		if (Voyage.covers(this)) ci.cancel();
	}

	@Inject(method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true)
	private void nocturne$noShade(GuiGraphics g, CallbackInfo ci) {
		if (Voyage.covers(this)) ci.cancel();
	}
}
