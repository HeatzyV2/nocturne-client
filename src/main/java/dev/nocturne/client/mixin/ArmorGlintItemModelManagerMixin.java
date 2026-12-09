package dev.nocturne.client.mixin;

import dev.nocturne.client.glint.ArmorGlintDuck;
import dev.nocturne.client.glint.CustomGlintController;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemModelResolver.class)
public abstract class ArmorGlintItemModelManagerMixin {
   @Inject(method = "appendItemLayers", at = @At("HEAD"))
   private void nocturne$tagArmorItem(
      ItemStackRenderState renderState, ItemStack stack, ItemDisplayContext displayContext, Level world, ItemOwner heldItemContext, int seed, CallbackInfo ci
   ) {
      if (renderState instanceof ArmorGlintDuck duck) {
         duck.nocturne$setArmorItem(CustomGlintController.isArmorItem(stack));
      }
   }
}
