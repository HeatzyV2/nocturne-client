package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.visual.GuiTint;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiVisualsMixin {
	@Inject(method = "renderTextureOverlay", at = @At("HEAD"), cancellable = true)
	private void nocturne$noPumpkin(GuiGraphics g, Identifier texture, float alpha, CallbackInfo ci) {
		if (Hooks.noPumpkin != null && Hooks.noPumpkin.isEnabled() && texture.getPath().contains("pumpkinblur")) ci.cancel();
	}

	@Inject(method = "renderArmor", at = @At("HEAD"), cancellable = true)
	private static void nocturne$armorBar(GuiGraphics g, Player player, int y, int rows, int rowHeight, int x, CallbackInfo ci) {
		var bar = Hooks.armorBar;
		if (bar == null || !bar.isEnabled()) return;
		if (bar.hide.value()) ci.cancel();
		else GuiTint.set(GuiTint.multiply(bar.color.argb(), GuiTint.argb(bar.opacity.value(), 1.0)));
	}

	@Inject(method = "renderArmor", at = @At("RETURN"))
	private static void nocturne$armorBarDone(GuiGraphics g, Player player, int y, int rows, int rowHeight, int x, CallbackInfo ci) {
		GuiTint.set(GuiTint.NONE);
	}
}
