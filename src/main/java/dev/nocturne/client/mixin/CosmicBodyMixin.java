package dev.nocturne.client.mixin;

import dev.nocturne.client.cosmos.Executions;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cosmos: a body that leaves in an execution is no longer drawn where it died. */
@Mixin(EntityRenderDispatcher.class)
public abstract class CosmicBodyMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void nocturne$executed(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
		if (entity instanceof LivingEntity living && Executions.hides(living)) cir.setReturnValue(false);
	}
}
