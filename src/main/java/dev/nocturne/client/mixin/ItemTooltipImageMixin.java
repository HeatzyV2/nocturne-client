package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shulker box content grid and map picture in tooltips (ShulkerPreviewModule, MapPreviewModule). */
@Mixin(Item.class)
public abstract class ItemTooltipImageMixin {
	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void nocturne$shulkerPreview(ItemStack stack, CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
		Optional<TooltipComponent> preview = Hooks.shulker == null ? Optional.empty() : Hooks.shulker.preview(stack);
		if (preview.isEmpty() && Hooks.mapPreview != null) preview = Hooks.mapPreview.preview(stack);
		if (preview.isPresent()) cir.setReturnValue(preview);
	}
}
