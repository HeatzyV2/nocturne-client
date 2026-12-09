package dev.nocturne.client.glint;

import net.minecraft.resources.Identifier;

public enum CustomGlintStyle {
   NONE("none", "None", null, -9801600),
   NOCTURNE_CRIMSON("nocturne_crimson", "Crimson", "nocturne_crimson.png", -2086840),
   COSMIC_VIOLET("cosmic_violet", "Cosmic Violet", "cosmic_violet.png", -5872641),
   NOIR_GOLD("noir_gold", "Noir Gold", "noir_gold.png", -1002438),
   CRIMSON_GRID("crimson_grid", "Crimson Grid", "crimson_grid.png", -2550236),
   SCARLET_BLADES("scarlet_blades", "Scarlet Blades", "scarlet_blades.png", -56264),
   MOLTEN_FLUX("molten_flux", "Molten Flux", "molten_flux.png", -34278),
   ARCANE_WISPS("arcane_wisps", "Arcane Wisps", "arcane_wisps.png", -6542337),
   CYBER_MATRIX("cyber_matrix", "Cyber Matrix", "cyber_matrix.png", -13703573),
   AZURE_SURGE("azure_surge", "Azure Surge", "azure_surge.png", -13393409),
   GLITCH_CORE("glitch_core", "Glitch Core", "glitch_core.png", -48440),
   SEIGAIHA_WAVE("seigaiha_wave", "Seigaiha Wave", "seigaiha_wave.png", -9382145),
   CRIMSON_HAZE("crimson_haze", "Crimson Haze", "crimson_haze.png", -3726278),
   PRISM_SPECTRUM("prism_spectrum", "Prism Spectrum", "prism_spectrum.png", -10690074),
   DISCO_PULSE("disco_pulse", "Disco Pulse", "disco_pulse.png", -1552897),
   HEARTBREAK("heartbreak", "Heartbreak", "heartbreak.png", -45703),
   STATIC_SIGNAL("static_signal", "Static Signal", "static_signal.png", -2828058),
   PASTEL_BLOSSOM("pastel_blossom", "Pastel Blossom", "pastel_blossom.png", -24887),
   VIOLET_DUST("violet_dust", "Violet Dust", "violet_dust.png", -6329345),
   FROST_WEAVE("frost_weave", "Frost Weave", "frost_weave.png", -7609601);

   private final String id;
   private final String displayName;
   private final Identifier textureId;
   private final int swatchArgb;

   CustomGlintStyle(String id, String displayName, String fileName, int swatchArgb) {
      this.id = id;
      this.displayName = displayName;
      this.textureId = fileName != null ? Identifier.fromNamespaceAndPath("nocturne", "textures/glint/" + fileName) : null;
      this.swatchArgb = swatchArgb;
   }

   public boolean isNone() {
      return this == NONE;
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

   public int getSwatchArgb() {
      return this.swatchArgb;
   }

   public CustomGlintStyle next() {
      CustomGlintStyle[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CustomGlintStyle fromId(String id) {
      if (id == null) {
         return NOCTURNE_CRIMSON;
      }

      for (CustomGlintStyle style : values()) {
         if (style.id.equalsIgnoreCase(id)) {
            return style;
         }
      }

      return NOCTURNE_CRIMSON;
   }
}
