package dev.nocturne.client.mixin;

import dev.nocturne.client.module.visual.GuiTint;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsTintMixin {
	@ModifyVariable(method = "innerBlit(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 4)
	private int nocturne$tint(int color) {
		return GuiTint.apply(color);
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
			at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int nocturne$label(int color) {
		return GuiTint.label(color);
	}
}
