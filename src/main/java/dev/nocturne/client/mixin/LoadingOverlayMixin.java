package dev.nocturne.client.mixin;

import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Minecraft keeps its loading screen for two more seconds once everything is loaded: 0.4 is enough to fade out. */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
	@ModifyConstant(method = "render", constant = @Constant(floatValue = 1000), require = 0)
	private float nocturne$fade(float ms) {
		return 200;
	}

	@ModifyConstant(method = "isReadyToFadeOut", constant = @Constant(longValue = 1000), require = 0)
	private long nocturne$stay(long ms) {
		return 500;
	}
}
