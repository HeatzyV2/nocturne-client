package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Food Info overlays on the vanilla hunger bar and hearts. */
@Mixin(Gui.class)
public abstract class GuiFoodMixin {
	@Inject(method = "renderFood", at = @At("HEAD"))
	private void nocturne$foodBackground(GuiGraphics g, Player player, int y, int right, CallbackInfo ci) {
		if (Hooks.food != null) Hooks.food.renderFoodBackground(g, player, y, right);
	}

	@Inject(method = "renderFood", at = @At("TAIL"))
	private void nocturne$foodPreview(GuiGraphics g, Player player, int y, int right, CallbackInfo ci) {
		if (Hooks.food != null) Hooks.food.renderFoodPreview(g, player, y, right);
	}

	@Inject(method = "renderHearts", at = @At("TAIL"))
	private void nocturne$healthPreview(GuiGraphics g, Player player, int left, int bottom, int rowStep, int regenSlot, float maxHealth,
			int health, int displayHealth, int absorption, boolean blink, CallbackInfo ci) {
		if (Hooks.food != null) Hooks.food.renderHealthPreview(g, player, left, bottom, rowStep, maxHealth);
	}
}
