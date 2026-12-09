package dev.nocturne.client.mixin;

import dev.nocturne.client.glint.ArmorGlintDuck;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackRenderState.class)
public abstract class ArmorGlintItemRenderStateMixin implements ArmorGlintDuck {
   @Unique
   private boolean nocturne$armorItem = false;

   @Override
   public boolean nocturne$isArmorItem() {
      return this.nocturne$armorItem;
   }

   @Override
   public void nocturne$setArmorItem(boolean armor) {
      this.nocturne$armorItem = armor;
   }

   @Inject(method = "clear", at = @At("HEAD"))
   private void nocturne$clearArmorFlag(CallbackInfo ci) {
      this.nocturne$armorItem = false;
   }
}
