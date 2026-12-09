package dev.nocturne.client.spotify;

import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;

public enum LyricsFontStyle {
   MONTSERRAT("montserrat", "Montserrat", Identifier.fromNamespaceAndPath("nocturne", "montserrat")),
   EXO2("exo2", "Exo 2", Identifier.fromNamespaceAndPath("nocturne", "exo2")),
   AQUIRE("aquire", "Aquire", Identifier.fromNamespaceAndPath("nocturne", "aquire")),
   MINECRAFT("minecraft", "Minecraft", Identifier.withDefaultNamespace("default")),
   UNIFORM("uniform", "Uniform", Identifier.withDefaultNamespace("uniform"));

   private final String id;
   private final String displayName;
   private final Identifier fontId;
   private final FontDescription fontSource;

   LyricsFontStyle(String id, String displayName, Identifier fontId) {
      this.id = id;
      this.displayName = displayName;
      this.fontId = fontId;
      this.fontSource = new Resource(fontId);
   }

   public String getId() {
      return this.id;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public Identifier getFontId() {
      return this.fontId;
   }

   public Style applyTo(Style style) {
      return style.withFont(this.fontSource);
   }

   public LyricsFontStyle next() {
      LyricsFontStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static LyricsFontStyle fromId(String id) {
      if (id == null) {
         return MONTSERRAT;
      }

      for (LyricsFontStyle font : values()) {
         if (font.id.equalsIgnoreCase(id)) {
            return font;
         }
      }

      return MONTSERRAT;
   }
}
