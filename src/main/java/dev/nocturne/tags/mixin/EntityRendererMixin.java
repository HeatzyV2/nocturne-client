package dev.nocturne.tags.mixin;

import dev.nocturne.tags.sync.HierarchySyncManager;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin<T extends Entity, S extends EntityRenderState> {
   @Inject(method = "extractRenderState", at = @At("TAIL"))
   private void applyNocturneTagToEntityLabel(T entity, S state, float tickDelta, CallbackInfo ci) {
      if (!(entity instanceof Avatar)) {
         if (state != null && state.nameTag != null) {
            state.nameTag = HierarchySyncManager.getInstance().applyFactionTagToText(state.nameTag);
         }
      }
   }
}
