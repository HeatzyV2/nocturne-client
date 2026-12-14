package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenDimMixin {
	@Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
	private void nocturne$noDim(GuiGraphics g, CallbackInfo ci) {
		var clean = Hooks.cleanContainers;
		if ((Object) this instanceof AbstractContainerScreen<?> && clean != null && clean.isEnabled() && clean.hideDim.value()) ci.cancel();
	}
}
