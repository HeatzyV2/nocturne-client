package dev.nocturne.client.mixin;

import dev.nocturne.client.ui.screen.Voyage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Voyage: the loading of the world is a line under its planet. */
@Mixin(LevelLoadingScreen.class)
public abstract class VoyageLoadingMixin {
	@Shadow
	@Final
	private static Component DOWNLOADING_TERRAIN_TEXT;
	@Shadow
	private LevelLoadTracker loadTracker;

	@Inject(method = "render", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/LevelLoadTracker;statusView()Lnet/minecraft/server/level/progress/ChunkLoadStatusView;"))
	private void nocturne$loading(GuiGraphics g, int mx, int my, float partialTick, CallbackInfo ci) {
		if (!Voyage.covers(this)) return;
		Voyage.status(DOWNLOADING_TERRAIN_TEXT.getString());
		Voyage.progress(loadTracker.hasProgress() ? loadTracker.serverProgress() : -1);
		ci.cancel();
	}
}
