package dev.nocturne.client.crosshair;

import net.minecraft.resources.Identifier;

public enum CrosshairStyle {
   NOCTURNE("moon", "Nocturne Logo", "crosshair_moon.png"),
   CROWN("crown", "Crown", "crosshair_crown.png"),
   SWORD("sword", "Sword", "crosshair_sword.png"),
   PISTOL("pistol", "Pistol", "crosshair_pistol.png"),
   DOLLAR("dollar", "Dollar ($)", "crosshair_dollar.png"),
   EURO("euro", "Euro (€)", "crosshair_euro.png"),
   DOT_BRACKETS("dot", "Dot & Cross", "crosshair_dot.png");

   private final String id;
   private final String displayName;
   private final Identifier textureId;

   CrosshairStyle(String id, String displayName, String fileName) {
      this.id = id;
      this.displayName = displayName;
      this.textureId = Identifier.fromNamespaceAndPath("nocturne", "textures/gui/crosshair/" + fileName);
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public Identifier getTextureId() {
      return this.textureId;
   }

   public CrosshairStyle next() {
      CrosshairStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CrosshairStyle fromId(String id) {
      if (id == null) {
         return NOCTURNE;
      }

      for (CrosshairStyle s : values()) {
         if (s.id.equalsIgnoreCase(id)) {
            return s;
         }
      }

      return NOCTURNE;
   }
}
