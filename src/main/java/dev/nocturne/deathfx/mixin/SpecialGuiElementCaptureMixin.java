package dev.nocturne.deathfx.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import dev.nocturne.deathfx.gui.PreviewBlitBridge;
import main.walksy.lib.core.render.gpu.WLTexture;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PictureInPictureRenderer.class)
public abstract class SpecialGuiElementCaptureMixin<T extends PictureInPictureRenderState> {
   @Shadow
   private GpuTextureView textureView;

   @Inject(method = "blitTexture", at = @At("HEAD"), cancellable = true)
   private void moonDeath$capturePreviewTexture(T state, GuiRenderState guiRenderState, CallbackInfo ci) {
      if (this.textureView != null && PreviewBlitBridge.isPending(state)) {
         WLTexture texture = WLTexture.wrap(this.textureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST));
         if (PreviewBlitBridge.capture(state, texture)) {
            ci.cancel();
         }
      }
   }
}
