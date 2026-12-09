package dev.nocturne.client.outline;

public enum BlockOutlineStyle {
   CORNERS_PARTICLES("corners_particles", "Corners", true, 0),
   LUMINOUS_SPARK("luminous_spark", "Luminous Spark", true, 0),
   FULL("full", "Full", false, 0),
   CORNER_GLOW("corner_glow", "Corner Glow", false, 0),
   VOID("void", "Void", true, -6599169),
   LOCK_ON("lock_on", "Lock On", false, -54724),
   SATURN("saturn", "Saturn", true, -13755),
   HOLOGRAPHIC_SCAN("holographic_scan", "Holographic Scan", true, -15142250),
   ECHO("echo", "Echo", false, -41048),
   BLOODLINE("bloodline", "Bloodline", true, -2550750),
   CONSTELLATION("constellation", "Constellation", true, -4663041),
   BLACK_HOLE("black_hole", "Black Hole", true, -8704769),
   RUNIC("runic", "Runic", true, -14094110),
   INFERNO("inferno", "Inferno", true, -43752),
   SAKURA("sakura", "Sakura", true, -22324),
   HEARTBEAT("heartbeat", "Heartbeat", false, -1697480),
   DIVINE("divine", "Divine", true, -10138);

   private final String id;
   private final String displayName;
   private final boolean particles;
   private final int defaultArgb;

   BlockOutlineStyle(String id, String displayName, boolean particles, int defaultArgb) {
      this.id = id;
      this.displayName = displayName;
      this.particles = particles;
      this.defaultArgb = defaultArgb;
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public boolean hasParticles() {
      return this.particles;
   }

   public int getDefaultArgb() {
      return this.defaultArgb;
   }

   public boolean isSignatureStyle() {
      return this.defaultArgb != 0;
   }

   public BlockOutlineStyle next() {
      BlockOutlineStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static BlockOutlineStyle fromId(String id) {
      if (id == null) {
         return CORNERS_PARTICLES;
      }

      for (BlockOutlineStyle style : values()) {
         if (style.id.equalsIgnoreCase(id)) {
            return style;
         }
      }

      return CORNERS_PARTICLES;
   }
}
