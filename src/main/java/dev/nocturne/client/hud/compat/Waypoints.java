package dev.nocturne.client.hud.compat;

import java.util.List;

/** Nocturne has no waypoints yet: the minimap only marks players. */
public final class Waypoints {
   private Waypoints() {
   }

   public static List<Waypoint> visibleHere() {
      return List.of();
   }

   public record Waypoint(int x, int y, int z, int color) {
   }
}
