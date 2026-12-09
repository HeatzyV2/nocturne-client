package dev.nocturne.deathfx.animation.engine;

public record PartPose(float x, float y, float z, float pitch, float yaw, float roll) {
   public static final PartPose IDENTITY = new PartPose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

   public static PartPose angles(float pitch, float yaw, float roll) {
      return new PartPose(0.0F, 0.0F, 0.0F, pitch, yaw, roll);
   }

   public static PartPose of(float x, float y, float z, float pitch, float yaw, float roll) {
      return new PartPose(x, y, z, pitch, yaw, roll);
   }

   public static PartPose offset(float x, float y, float z) {
      return new PartPose(x, y, z, 0.0F, 0.0F, 0.0F);
   }

   public static PartPose lerp(PartPose a, PartPose b, float t) {
      return new PartPose(
         lerpFloat(a.x, b.x, t),
         lerpFloat(a.y, b.y, t),
         lerpFloat(a.z, b.z, t),
         lerpAngleDegrees(a.pitch, b.pitch, t),
         lerpAngleDegrees(a.yaw, b.yaw, t),
         lerpAngleDegrees(a.roll, b.roll, t)
      );
   }

   public static float lerpFloat(float a, float b, float t) {
      return a + (b - a) * t;
   }

   public static float lerpAngleDegrees(float a, float b, float t) {
      return a + (b - a) * t;
   }
}
