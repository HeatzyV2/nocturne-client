package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public abstract class CrystalRenderMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void nocturne$hiddenCrystal(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		if (Hooks.crystalOptimizer != null && Hooks.crystalOptimizer.isHidden(entity)) cir.setReturnValue(false);
	}
}
