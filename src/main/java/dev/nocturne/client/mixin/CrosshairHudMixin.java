package dev.nocturne.client.mixin;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.crosshair.CrosshairStyle;
import dev.nocturne.client.sky.CustomWeatherParticleManager;
import dev.nocturne.client.spotify.LyricsFlowScreenRenderer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class CrosshairHudMixin {
   @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
   private void nocturne$renderCustomCrosshair(GuiGraphics context, DeltaTracker tickCounter, CallbackInfo ci) {
      CustomWeatherParticleManager.renderHudOverlay(context);
      LyricsFlowScreenRenderer.render(context);
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isCrosshairEnabled()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc != null && mc.options != null && mc.options.getCameraType().isFirstPerson()) {
            if (mc.screen != null) {
               ci.cancel();
            } else {
               CrosshairStyle style = cfg.getCrosshairStyle();
               Identifier tex = style.getTextureId();
               int size = Math.max(9, Math.round(15.0F * cfg.getCrosshairScale()));
               int cx = (context.guiWidth() - size) / 2;
               int cy = (context.guiHeight() - size) / 2;
               float opacity = cfg.getCrosshairOpacity();
               int shadowAlpha = Math.max(8, Math.min(255, Math.round(opacity * 150.0F)));
               int shadowCol = shadowAlpha << 24;
               int mainCol = cfg.getCrosshairColor().getArgbWithOpacity(opacity);
               context.blit(RenderPipelines.GUI_TEXTURED, tex, cx + 1, cy + 1, 0.0F, 0.0F, size, size, size, size, shadowCol);
               context.blit(RenderPipelines.GUI_TEXTURED, tex, cx, cy, 0.0F, 0.0F, size, size, size, size, mainCol);
               ci.cancel();
            }
         }
      }
   }
}
