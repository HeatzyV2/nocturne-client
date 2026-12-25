package dev.nocturne.client.mixin;

import dev.nocturne.client.ui.screen.Voyage;
import net.minecraft.client.gui.components.FocusableTextWidget;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Voyage: "Saving world" and the like stand next to the planet, not on it. */
@Mixin(GenericMessageScreen.class)
public abstract class VoyageMessageMixin extends Screen {
	@Shadow
	private FocusableTextWidget textWidget;

	private VoyageMessageMixin(Component title) {
		super(title);
	}

	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void nocturne$beside(CallbackInfo ci) {
		if (textWidget != null && Voyage.covers(this)) textWidget.setY((int) (height * Voyage.messageY()));
	}
}
