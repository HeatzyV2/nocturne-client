package dev.nocturne.client.hud.compat;

public final class ModuleSetting {
   private final String raw;

   ModuleSetting(String raw) {
      this.raw = raw == null ? "" : raw.trim();
   }

   public boolean boolValue() {
      return Boolean.parseBoolean(this.raw);
   }

   public double value() {
      try {
         return Double.parseDouble(this.raw);
      } catch (NumberFormatException e) {
         return 0.0;
      }
   }

   public int cycleIndex() {
      return (int)Math.round(this.value());
   }

   public int colorValue() {
      try {
         return (int)Long.parseLong(this.raw.startsWith("#") ? this.raw.substring(1) : this.raw, this.raw.startsWith("#") ? 16 : 10);
      } catch (NumberFormatException e) {
         return -1;
      }
   }
}
