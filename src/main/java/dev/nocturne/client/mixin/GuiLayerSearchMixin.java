package dev.nocturne.client.mixin;

import dev.nocturne.client.ui.rendering.IndexedAreas;
import net.minecraft.client.gui.render.state.ScreenArea;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Minecraft compares every GUI element with all the elements drawn before it to choose its layer, which was 40 % of
 * the CPU time of Nocturne's menus. Same answer, from a spatial index.
 */
@Mixin(GuiRenderState.class)
public abstract class GuiLayerSearchMixin {
	@Inject(method = "hasIntersection", at = @At("HEAD"), cancellable = true, require = 0)
	private void nocturne$indexed(ScreenRectangle bounds, List<? extends ScreenArea> list, CallbackInfoReturnable<Boolean> cir) {
		if (list instanceof IndexedAreas<?> areas) cir.setReturnValue(areas.intersects(bounds));
	}
}
