package dev.nocturne.tags.mixin;

import dev.nocturne.tags.sync.HierarchySyncManager;
import net.minecraft.client.renderer.entity.DisplayRenderer.TextDisplayRenderer;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display.TextDisplay;
import net.minecraft.world.entity.Display.TextDisplay.CachedInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextDisplayRenderer.class)
public abstract class TextDisplayEntityRendererMixin {
   @Shadow
   private CachedInfo splitLines(Component text, int width) {
      throw new AssertionError();
   }

   @Inject(
      method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V",
      at = @At("TAIL")
   )
   private void applyNocturneTagToTextDisplay(TextDisplay entity, TextDisplayEntityRenderState state, float tickDelta, CallbackInfo ci) {
      if (state != null && state.textRenderState != null && state.textRenderState.text() != null) {
         Component original = state.textRenderState.text();
         Component modified = HierarchySyncManager.getInstance().applyFactionTagToText(original);
         if (modified != null && modified != original) {
            int expandedWidth = Math.max(state.textRenderState.lineWidth(), 400);
            state.cachedInfo = this.splitLines(modified, expandedWidth);
         }
      }
   }
}
