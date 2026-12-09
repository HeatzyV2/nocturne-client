package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.feature.NameTagFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Custom Nametags: scale and background opacity of name labels. */
@Mixin(NameTagFeatureRenderer.Storage.class)
public abstract class NameTagStorageMixin {
	@ModifyConstant(method = "add", constant = @Constant(floatValue = 0.025F))
	private float nocturne$scale(float vanilla) {
		return Hooks.nametags == null ? vanilla : vanilla * Hooks.nametags.scale();
	}

	@ModifyConstant(method = "add", constant = @Constant(floatValue = -0.025F))
	private float nocturne$scaleY(float vanilla) {
		return Hooks.nametags == null ? vanilla : vanilla * Hooks.nametags.scale();
	}

	@ModifyExpressionValue(method = "add", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/Options;getBackgroundOpacity(F)F"))
	private float nocturne$background(float vanilla) {
		return Hooks.nametags == null ? vanilla : Hooks.nametags.backgroundOpacity(vanilla);
	}
}
