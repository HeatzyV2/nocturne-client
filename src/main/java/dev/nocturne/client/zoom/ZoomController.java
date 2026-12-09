package dev.nocturne.client.zoom;

import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public final class ZoomController {
   private static final ZoomController INSTANCE = new ZoomController();
   private float targetZoomMultiplier = 0.28F;
   private float currentZoomMultiplier = 1.0F;
   private boolean holdingZoom = false;
   private long lastFrameNs = 0L;

   private ZoomController() {
   }

   public static ZoomController getInstance() {
      return INSTANCE;
   }

   public boolean isZooming() {
      return this.holdingZoom;
   }

   public boolean isActivelyZoomed() {
      return this.holdingZoom || this.currentZoomMultiplier < 0.96F;
   }

   public void tick(Minecraft mc) {
      NocturneClientConfig cfg = NocturneClientConfig.getInstance();
      if (cfg.isZoomEnabled() && mc != null && mc.level != null && mc.screen == null && mc.getWindow() != null) {
         long handle = mc.getWindow().handle();
         boolean pressed = GLFW.glfwGetKey(handle, cfg.getZoomKeyCode()) == 1;
         if (pressed && !this.holdingZoom) {
            this.targetZoomMultiplier = Mth.clamp(cfg.getZoomDefaultFactor(), 0.06F, 0.7F);
         }

         this.holdingZoom = pressed;
      } else {
         if (this.holdingZoom) {
            this.holdingZoom = false;
         }
      }
   }

   public boolean onMouseScroll(double vertical) {
      if (this.holdingZoom && NocturneClientConfig.getInstance().isZoomEnabled()) {
         if (vertical > 0.0) {
            this.targetZoomMultiplier = Mth.clamp(this.targetZoomMultiplier * 0.84F, 0.04F, 0.78F);
         } else if (vertical < 0.0) {
            this.targetZoomMultiplier = Mth.clamp(this.targetZoomMultiplier / 0.84F, 0.04F, 0.78F);
         }

         return true;
      } else {
         return false;
      }
   }

   public float applyFov(float baseFov) {
      long nowNs = System.nanoTime();
      float dt = this.lastFrameNs == 0L ? 0.016F : Math.min(0.1F, (float)(nowNs - this.lastFrameNs) / 1.0E9F);
      this.lastFrameNs = nowNs;
      float desired = this.holdingZoom && NocturneClientConfig.getInstance().isZoomEnabled() ? this.targetZoomMultiplier : 1.0F;
      float k = 1.0F - (float)Math.exp(-dt * 14.0);
      this.currentZoomMultiplier = this.currentZoomMultiplier + (desired - this.currentZoomMultiplier) * k;
      if (!this.holdingZoom && Math.abs(1.0F - this.currentZoomMultiplier) < 0.001F) {
         this.currentZoomMultiplier = 1.0F;
         return baseFov;
      } else {
         return Mth.clamp(baseFov * this.currentZoomMultiplier, 3.0F, 175.0F);
      }
   }

   public float getSensitivityScale() {
      return Mth.clamp(this.currentZoomMultiplier, 0.14F, 1.0F);
   }

   public void reset() {
      this.holdingZoom = false;
      this.currentZoomMultiplier = 1.0F;
   }
}
