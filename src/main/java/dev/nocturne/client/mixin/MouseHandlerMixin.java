package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.MouseInputEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mouse integration: observes clicks (CPS, keystrokes, mouse keybinds), scales look sensitivity while zooming and
 * lets the zoom level be adjusted with the wheel while the zoom key is held.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@org.spongepowered.asm.mixin.Unique
	private boolean nocturne$screenOpenAtPress;

	@Inject(method = "onButton", at = @At("HEAD"))
	private void nocturne$beforeButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		nocturne$screenOpenAtPress = minecraft.screen != null;
	}

	/** Posted after Minecraft handled the click, so a screen opened by a bind never receives that same click. */
	@Inject(method = "onButton", at = @At("RETURN"))
	private void nocturne$afterButton(long window, MouseButtonInfo info, int action, CallbackInfo ci) {
		Nocturne nocturne = Nocturne.get();
		if (nocturne == null || window != minecraft.getWindow().handle()) return;
		nocturne.bus().post(new MouseInputEvent(info.button(), action, nocturne$screenOpenAtPress));
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void nocturne$onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
		if (window != minecraft.getWindow().handle() || minecraft.screen != null) return;
		if (Hooks.zoom != null && Hooks.zoom.onScroll(vertical)) ci.cancel();
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 0)
	private double nocturne$zoomSensitivityX(double dx) {
		return Hooks.zoom == null ? dx : dx * Hooks.zoom.sensitivityFactor();
	}

	@ModifyArg(method = "turnPlayer", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"), index = 1)
	private double nocturne$zoomSensitivityY(double dy) {
		return Hooks.zoom == null ? dy : dy * Hooks.zoom.sensitivityFactor();
	}
}
