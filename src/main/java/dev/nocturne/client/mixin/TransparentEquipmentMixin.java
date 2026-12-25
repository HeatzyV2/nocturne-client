package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.nocturne.client.module.combat.TransparentPlayersModule;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Transparent Players: see-through armour. */
@Mixin(EquipmentLayerRenderer.class)
public abstract class TransparentEquipmentMixin {
	@WrapOperation(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType nocturne$translucent(Identifier texture, Operation<RenderType> original) {
		return TransparentPlayersModule.armorAlpha == 0 ? original.call(texture) : RenderTypes.armorTranslucent(texture);
	}

	@Inject(method = "getColorForLayer", at = @At("RETURN"), cancellable = true)
	private static void nocturne$alpha(CallbackInfoReturnable<Integer> cir) {
		int alpha = TransparentPlayersModule.armorAlpha;
		if (alpha != 0 && cir.getReturnValueI() != 0) cir.setReturnValue(cir.getReturnValueI() & 0xFFFFFF | alpha << 24);
	}
}
