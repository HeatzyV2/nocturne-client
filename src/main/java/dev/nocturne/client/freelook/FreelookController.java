package dev.nocturne.client.freelook;

import com.mojang.blaze3d.platform.InputConstants;
import dev.nocturne.client.config.NocturneClientConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public final class FreelookController {
   private static final FreelookController INSTANCE = new FreelookController();
   private boolean active = false;
   private boolean wasKeyDown = false;
   private float cameraYaw = 0.0F;
   private float cameraPitch = 0.0F;
   private CameraType previousPerspective = CameraType.FIRST_PERSON;

   private FreelookController() {
   }

   public static FreelookController getInstance() {
      return INSTANCE;
   }

   public boolean isActive() {
      return this.active;
   }

   public float getCameraYaw() {
      return this.cameraYaw;
   }

   public float getCameraPitch() {
      return this.cameraPitch;
   }

   public void addLookDelta(double cursorDeltaX, double cursorDeltaY) {
      this.cameraYaw += (float)(cursorDeltaX * 0.15);
      this.cameraPitch = Mth.clamp(this.cameraPitch + (float)(cursorDeltaY * 0.15), -90.0F, 90.0F);
   }

   public void tick(Minecraft client) {
      if (client != null && client.player != null && client.getWindow() != null) {
         NocturneClientConfig cfg = NocturneClientConfig.getInstance();
         if (!cfg.isFreelookEnabled()) {
            this.deactivate(client);
            this.wasKeyDown = false;
         } else if (client.screen != null) {
            if (!cfg.isFreelookToggleMode()) {
               this.deactivate(client);
            }

            this.wasKeyDown = false;
         } else {
            boolean keyDown = InputConstants.isKeyDown(client.getWindow(), cfg.getFreelookKeyCode());
            if (cfg.isFreelookToggleMode()) {
               if (keyDown && !this.wasKeyDown) {
                  if (this.active) {
                     this.deactivate(client);
                  } else {
                     this.activate(client);
                  }
               }
            } else if (keyDown && !this.active) {
               this.activate(client);
            } else if (!keyDown && this.active) {
               this.deactivate(client);
            }

            this.wasKeyDown = keyDown;
         }
      } else {
         this.deactivate(client);
         this.wasKeyDown = false;
      }
   }

   private void activate(Minecraft client) {
      if (!this.active && client != null && client.player != null) {
         this.active = true;
         this.previousPerspective = client.options.getCameraType();
         this.cameraYaw = client.player.getYRot();
         this.cameraPitch = client.player.getXRot();
         client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
      }
   }

   public void deactivate(Minecraft client) {
      if (this.active) {
         this.active = false;
         if (client != null && client.options != null && this.previousPerspective != null) {
            client.options.setCameraType(this.previousPerspective);
         }
      }
   }
}
