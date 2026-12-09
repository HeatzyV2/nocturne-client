package dev.nocturne.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.client.glint.ArmorGlintDuck;
import dev.nocturne.client.glint.CustomGlintController;
import java.util.List;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LayerRenderState.class)
public abstract class ArmorGlintLayerRenderStateMixin {
   @Shadow
   @Final
   private List<BakedQuad> quads;
   @Shadow
   @Final
   ItemStackRenderState field_55345;

   @Inject(method = "submit", at = @At("HEAD"))
   private void nocturne$markQuadsForArmorGlint(PoseStack matrices, SubmitNodeCollector queue, int light, int overlay, int outlineColor, CallbackInfo ci) {
      boolean isArmor = this.field_55345 instanceof ArmorGlintDuck duck && duck.nocturne$isArmorItem();
      CustomGlintController.markArmorQuadList(this.quads, isArmor);
   }

   @Inject(method = "clear", at = @At("HEAD"))
   private void nocturne$clearQuadsArmorTag(CallbackInfo ci) {
      CustomGlintController.clearArmorQuadList(this.quads);
   }
}
