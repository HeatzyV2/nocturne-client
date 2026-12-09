package dev.nocturne.deathfx.animation.engine;

public record PropPose(boolean visible, boolean attachedToRightHand, float x, float y, float z, float pitch, float yaw, float roll, float scale, float alpha) {
   public static final PropPose HIDDEN = new PropPose(false, false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F);

   public static PropPose attached(float offsetX, float offsetY, float offsetZ, float pitch, float yaw, float roll, float scale, float alpha) {
      return new PropPose(alpha > 0.001F, true, offsetX, offsetY, offsetZ, pitch, yaw, roll, scale, clampAlpha(alpha));
   }

   public static PropPose world(float x, float y, float z, float pitch, float yaw, float roll, float scale, float alpha) {
      return new PropPose(alpha > 0.001F, false, x, y, z, pitch, yaw, roll, scale, clampAlpha(alpha));
   }

   public static PropPose lerp(PropPose a, PropPose b, float t) {
      if (!a.visible && !b.visible) {
         return HIDDEN;
      }

      if (!a.visible) {
         float alpha = clampAlpha(b.alpha * t);
         return new PropPose(alpha > 0.002F, b.attachedToRightHand, b.x, b.y, b.z, b.pitch, b.yaw, b.roll, b.scale, alpha);
      }

      if (!b.visible) {
         float alpha = clampAlpha(a.alpha * (1.0F - t));
         return new PropPose(alpha > 0.002F, a.attachedToRightHand, a.x, a.y, a.z, a.pitch, a.yaw, a.roll, a.scale, alpha);
      }

      boolean attached = t < 0.999F ? a.attachedToRightHand : b.attachedToRightHand;
      if (a.attachedToRightHand != b.attachedToRightHand) {
         return t <= 0.001F ? a : b;
      }

      float alpha = clampAlpha(a.alpha + (b.alpha - a.alpha) * t);
      return new PropPose(
         alpha > 0.002F,
         attached,
         a.x + (b.x - a.x) * t,
         a.y + (b.y - a.y) * t,
         a.z + (b.z - a.z) * t,
         a.pitch + (b.pitch - a.pitch) * t,
         a.yaw + (b.yaw - a.yaw) * t,
         a.roll + (b.roll - a.roll) * t,
         a.scale + (b.scale - a.scale) * t,
         alpha
      );
   }

   private static float clampAlpha(float alpha) {
      return Math.max(0.0F, Math.min(1.0F, Float.isFinite(alpha) ? alpha : 0.0F));
   }
}
