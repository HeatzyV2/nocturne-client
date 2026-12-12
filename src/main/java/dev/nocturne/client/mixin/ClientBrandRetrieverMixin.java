package dev.nocturne.client.mixin;

import net.minecraft.client.ClientBrandRetriever;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Client brand sent to servers ("minecraft:brand"), so server plugins can recognise Nocturne (Paper: Player#getClientBrandName). */
@Mixin(ClientBrandRetriever.class)
public abstract class ClientBrandRetrieverMixin {
	@Inject(method = "getClientModName", at = @At("HEAD"), cancellable = true, remap = false)
	private static void nocturne$brand(CallbackInfoReturnable<String> cir) {
		cir.setReturnValue("nocturne");
	}
}
