package dev.nocturne.client.gui;

import net.minecraft.resources.Identifier;

public enum TitleScreenBackground {
   OBSIDIAN_CRIMSON(
      "obsidian_crimson", "Obsidian Night", Identifier.fromNamespaceAndPath("nocturne", "textures/gui/title_sky_obsidian_crimson.png"), 2048, 1024
   ),
   CRIMSON_AURORA(
      "crimson_aurora", "Lunar Aurora", Identifier.fromNamespaceAndPath("nocturne", "textures/gui/title_sky_crimson_aurora.png"), 2048, 1024
   ),
   BLOOD_STORM("blood_storm", "Midnight Storm", Identifier.fromNamespaceAndPath("nocturne", "textures/gui/title_sky_blood_storm.png"), 2048, 1024),
   SCARLET_GALAXY(
      "scarlet_galaxy", "Sapphire Galaxy", Identifier.fromNamespaceAndPath("nocturne", "textures/gui/title_sky_scarlet_galaxy.png"), 2048, 1024
   );

   private final String id;
   private final String displayName;
   private final Identifier textureId;
   private final int texW;
   private final int texH;

   TitleScreenBackground(String id, String displayName, Identifier textureId, int texW, int texH) {
      this.id = id;
      this.displayName = displayName;
      this.textureId = textureId;
      this.texW = texW;
      this.texH = texH;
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

   public Identifier getThumbId() {
      return this.textureId;
   }

   public int getTexW() {
      return this.texW;
   }

   public int getTexH() {
      return this.texH;
   }

   public static TitleScreenBackground fromId(String id) {
      if (id == null) {
         return OBSIDIAN_CRIMSON;
      }

      for (TitleScreenBackground bg : values()) {
         if (bg.id.equalsIgnoreCase(id)) {
            return bg;
         }
      }

      return OBSIDIAN_CRIMSON;
   }
}
