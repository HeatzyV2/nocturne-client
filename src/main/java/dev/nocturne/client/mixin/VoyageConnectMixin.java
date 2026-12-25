package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.nocturne.client.ui.screen.Voyage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Voyage: what the connection is doing goes under the name of the server, and "Cancel" below, off the planet. */
@Mixin(ConnectScreen.class)
public abstract class VoyageConnectMixin extends Screen {
	private VoyageConnectMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void nocturne$cancelBelow(CallbackInfo ci) {
		if (!Voyage.covers(this)) return;
		for (var child : children()) {
			if (!(child instanceof AbstractWidget button)) continue;
			button.setWidth(110);
			button.setPosition(width / 2 - 55, height - 27);
			// Drawn by the trip, in glass; the button itself stays the one that is clicked.
			button.setAlpha(0);
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void nocturne$cancel(GuiGraphics g, int mx, int my, float partialTick, CallbackInfo ci) {
		if (!Voyage.covers(this)) return;
		for (var child : children()) if (child instanceof AbstractWidget button) Voyage.button(g, button);
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
	private void nocturne$status(GuiGraphics g, Font font, Component text, int x, int y, int color, Operation<Void> original) {
		if (Voyage.covers(this)) Voyage.status(text.getString());
		else original.call(g, font, text, x, y, color);
	}
}
