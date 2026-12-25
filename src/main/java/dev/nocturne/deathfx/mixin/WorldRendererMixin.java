package dev.nocturne.deathfx.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.nocturne.deathfx.render.corpse.DeadPlayerRenderer;
import dev.nocturne.client.emote.EmotePropRenderer;
import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.spotify.WorldLyricsRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class WorldRendererMixin {
   @Inject(method = "submitEntities", at = @At("TAIL"))
   private void moonDeath$renderDeadPlayers(PoseStack matrices, LevelRenderState worldRenderState, SubmitNodeCollector queue, CallbackInfo ci) {
      if (worldRenderState != null && worldRenderState.cameraRenderState != null && worldRenderState.cameraRenderState.pos != null) {
         DeadPlayerRenderer.getInstance().renderAll(matrices, worldRenderState.cameraRenderState.pos, queue);
         WorldLyricsRenderer.getInstance().renderAll(matrices, worldRenderState.cameraRenderState.pos, queue);
         if (Hooks.cosmos != null) Hooks.cosmos.submit(worldRenderState.cameraRenderState, queue);
         EmotePropRenderer.getInstance().renderAll(matrices, worldRenderState.cameraRenderState.pos, queue);
      }
   }
}
