package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.visual.GuiTint;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenMixin {
	private static final String RENDER_BG = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderBg(Lnet/minecraft/client/gui/GuiGraphics;FII)V";

	@Inject(method = "renderBackground", at = @At(value = "INVOKE", target = RENDER_BG))
	private void nocturne$tintStart(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		var dark = Hooks.darkInventory;
		var clear = Hooks.transparentGui;
		double brightness = dark != null && dark.isEnabled() ? dark.brightness.value() : 1.0;
		double alpha = clear != null && clear.isEnabled() ? clear.opacity.value() : 1.0;
		GuiTint.set(GuiTint.argb(alpha, brightness));
	}

	@Inject(method = "renderBackground", at = @At(value = "INVOKE", target = RENDER_BG, shift = At.Shift.AFTER))
	private void nocturne$tintEnd(GuiGraphics g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
		GuiTint.set(GuiTint.NONE);
	}

	@WrapOperation(method = "renderContents", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
	private void nocturne$titles(AbstractContainerScreen<?> screen, GuiGraphics g, int mouseX, int mouseY, Operation<Void> original) {
		var clean = Hooks.cleanContainers;
		if (clean != null && clean.isEnabled() && clean.hideTitles.value()) return;
		GuiTint.labels(Hooks.darkInventory != null && Hooks.darkInventory.isEnabled());
		try {
			original.call(screen, g, mouseX, mouseY);
		} finally {
			GuiTint.labels(false);
		}
	}
}
