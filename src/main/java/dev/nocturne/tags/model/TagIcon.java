package dev.nocturne.tags.model;

public enum TagIcon {
   NONE("None", ""),
   CAMERA("Camera", "\ue001"),
   MOON("Nocturne", "\ue002"),
   CROSS("Cross", "\ue003");

   private final String displayName;
   private final String glyph;

   TagIcon(String displayName, String glyph) {
      this.displayName = displayName;
      this.glyph = glyph;
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public String getGlyph() {
      return this.glyph;
   }

   public boolean hasIcon() {
      return !this.glyph.isEmpty();
   }

   public static TagIcon fromName(String name) {
      if (name == null) {
         return NONE;
      }

      for (TagIcon icon : values()) {
         if (icon.name().equalsIgnoreCase(name) || icon.displayName.equalsIgnoreCase(name)) {
            return icon;
         }
      }

      return name.isBlank() || "none".equalsIgnoreCase(name) ? NONE : MOON;
   }

   @Override
   public String toString() {
      return this.displayName;
   }
}
