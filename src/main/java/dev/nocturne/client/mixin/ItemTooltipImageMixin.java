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

/** Shulker box content grid in tooltips (ShulkerPreviewModule). */
@Mixin(Item.class)
public abstract class ItemTooltipImageMixin {
	@Inject(method = "getTooltipImage", at = @At("HEAD"), cancellable = true)
	private void nocturne$shulkerPreview(ItemStack stack, CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
		if (Hooks.shulker == null) return;
		Optional<TooltipComponent> preview = Hooks.shulker.preview(stack);
		if (preview.isPresent()) cir.setReturnValue(preview);
	}
}
