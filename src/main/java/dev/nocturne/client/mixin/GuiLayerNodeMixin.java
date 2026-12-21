package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.nocturne.client.ui.rendering.IndexedAreas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;

/** Gives the lists searched by {@link GuiLayerSearchMixin} a spatial index. */
@Mixin(targets = "net.minecraft.client.gui.render.state.GuiRenderState$Node")
public abstract class GuiLayerNodeMixin {
	@ModifyExpressionValue(method = {"submitItem", "submitText", "submitPicturesInPictureState", "submitGuiElement"},
			at = @At(value = "NEW", target = "java/util/ArrayList"), require = 0)
	private ArrayList<?> nocturne$indexed(ArrayList<?> original) {
		return new IndexedAreas<>();
	}
}
