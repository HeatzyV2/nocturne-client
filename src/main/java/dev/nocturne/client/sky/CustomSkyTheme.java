package dev.nocturne.client.sky;

import net.minecraft.resources.Identifier;

public enum CustomSkyTheme {
   GALAXY("galaxy", "Astral Veil", 459802, 1444920, 9395199, 4973567, 6179752, 0.2F, 1.0F, 4, CustomWeatherMode.SERVER),
   CRIMSON("crimson", "Scarlet Horizon", 2360332, 5900827, 16726101, 16756800, 11015216, 0.2F, 0.45F, 27, CustomWeatherMode.SERVER),
   PARADISE("paradise", "Azure Lagoon", 1740771, 7133695, 16773344, 16752506, 11069695, 0.16F, 0.0F, 38, CustomWeatherMode.SERVER),
   DESERT("desert", "Sahara Dusk", 7220250, 15235640, 16766100, 16739115, 15118446, 0.18F, 0.1F, 39, CustomWeatherMode.SERVER),
   AURORA("aurora", "Northern Lights", 266784, 664632, 2553256, 5938431, 3585436, 0.2F, 0.95F, 1, CustomWeatherMode.SERVER),
   SAKURA_DUSK("sakura_dusk", "Blossom Twilight", 3284830, 12085916, 16765158, 16752324, 15119052, 0.18F, 0.35F, 40, CustomWeatherMode.PETALS),
   VOID_ECLIPSE("void_eclipse", "Obsidian Eclipse", 328461, 1444654, 10251263, 15255807, 6175400, 0.2F, 1.0F, 33, CustomWeatherMode.SERVER),
   NOIR_STORM("noir_storm", "Shadow Tempest", 592398, 1974826, 8028820, 12108500, 3817290, 0.18F, 0.15F, 41, CustomWeatherMode.THUNDER),
   ASTRUM_DAY("astrum_day", "Clear Zenith", 2781904, 9422069, 16120319, 12115199, 10538746, 0.14F, 0.0F, 42, CustomWeatherMode.SERVER),
   LF_SYNTHWAVE("lf_synthwave", "Retro Outrun", 721956, 5905006, 16732120, 4973567, 10243583, 0.2F, 0.85F, 0, CustomWeatherMode.SERVER),
   LF_BLACK_HOLE("lf_black_hole", "Event Horizon", 65541, 722456, 16757850, 16734766, 16747586, 0.2F, 1.0F, 3, CustomWeatherMode.SERVER),
   LF_NEON_CITY("lf_neon_city", "Midnight Rain", 329750, 2756170, 16727464, 3073791, 16731576, 0.2F, 0.45F, 5, CustomWeatherMode.RAIN),
   LF_GOLDEN_HOUR("lf_golden_hour", "Amber Sunset", 2761552, 16751196, 16761466, 16743052, 16758896, 0.18F, 0.15F, 6, CustomWeatherMode.FIREFLIES),
   LF_COTTON_CANDY("lf_cotton_candy", "Pastel Dream", 5214453, 16763108, 16777215, 16766700, 16766188, 0.16F, 0.0F, 7, CustomWeatherMode.SERVER),
   LF_FROST("lf_frost", "Winter Frost", 662064, 6264008, 12120319, 15137023, 10148095, 0.18F, 0.85F, 9, CustomWeatherMode.SNOW),
   LF_ICE("lf_ice", "Glacier Mist", 662096, 6261990, 12120319, 15137023, 14677247, 0.18F, 0.5F, 23, CustomWeatherMode.SNOW),
   LF_STORM("lf_storm", "Dark Squall", 921880, 3028034, 5923960, 1185311, 6978200, 0.2F, 0.0F, 13, CustomWeatherMode.THUNDER),
   LF_BLIZZARD("lf_blizzard", "Arctic Gale", 656920, 2758216, 10719743, 16777215, 13220095, 0.2F, 0.8F, 14, CustomWeatherMode.BLIZZARD),
   LF_DEEP_SEA("lf_deep_sea", "Abyssal Tide", 136734, 739930, 6025958, 12124150, 3854568, 0.18F, 0.35F, 11, CustomWeatherMode.SERVER),
   LF_INFERNO("lf_inferno", "Ember Forge", 1704962, 8002566, 16747038, 16769658, 15226920, 0.2F, 0.25F, 15, CustomWeatherMode.EMBERS),
   LF_MATRIX("lf_matrix", "Digital Pulse", 2052, 138252, 4652922, 14221280, 3725400, 0.18F, 0.1F, 16, CustomWeatherMode.SERVER),
   LF_SUPERNOVA("lf_supernova", "Starburst Nova", 263698, 1055290, 16742988, 5032191, 11044095, 0.2F, 1.0F, 30, CustomWeatherMode.SERVER),
   LF_POLAR("lf_polar", "Boreal Glow", 1551, 670280, 3076288, 4951295, 4774056, 0.18F, 0.9F, 20, CustomWeatherMode.SERVER),
   LF_CHERRY("lf_cherry", "Kyoto Petals", 2034227, 9188224, 16762598, 13144319, 15112392, 0.18F, 0.35F, 26, CustomWeatherMode.PETALS),
   LF_OCEAN("lf_ocean", "Pacific Breeze", 340843, 2932966, 6025958, 12124150, 7921919, 0.16F, 0.1F, 22, CustomWeatherMode.SERVER),
   LF_THUNDER("lf_thunder", "Lightning Veil", 198676, 1320010, 9416959, 13161727, 6981832, 0.18F, 0.2F, 28, CustomWeatherMode.RAIN),
   LF_RIFT("lf_rift", "Aether Rift", 197388, 1706798, 11816191, 5042431, 15255807, 0.2F, 0.9F, 29, CustomWeatherMode.SERVER),
   VF_BLOOD_ECLIPSE("vf_blood_eclipse", "Crimson Moon", 590341, 4851732, 16721992, 16756800, 16726101, 0.2F, 0.9F, 34, CustomWeatherMode.EMBERS),
   VF_CYBER_TOKYO("vf_cyber_tokyo", "Neon Shibuya", 395296, 2494026, 16723640, 2944767, 13131007, 0.2F, 0.7F, 35, CustomWeatherMode.RAIN),
   VF_EMERALD_NEBULA("vf_emerald_nebula", "Jade Cosmos", 199440, 667178, 2553256, 9395199, 3729584, 0.18F, 0.95F, 36, CustomWeatherMode.FIREFLIES),
   VF_SOLAR_MIRAGE("vf_solar_mirage", "Radiant Dunes", 1969720, 14178864, 16765024, 16734848, 16760928, 0.18F, 0.2F, 37, CustomWeatherMode.SERVER),
   VF_VORTEX("vf_vortex", "Quantum Spiral", 197389, 1837624, 12534015, 3402751, 11033855, 0.2F, 0.95F, 43, CustomWeatherMode.SERVER),
   VF_NOCTURNE("vf_nocturne", "Nocturne Vortex", 721156, 4326930, 16718394, 16749624, 16726101, 0.22F, 0.95F, 44, CustomWeatherMode.EMBERS);

   private final String id;
   private final String displayName;
   private final int skyRgb;
   private final int fogRgb;
   private final int cloudRgb;
   private final int sunriseRgb;
   private final int skyLightRgb;
   private final float lightBlend;
   private final float starBrightness;
   private final int liveSkyOrdinal;
   private final CustomWeatherMode defaultWeather;

   CustomSkyTheme(String id, String displayName, int skyRgb, int fogRgb, int cloudRgb, int sunriseRgb, int skyLightRgb, float lightBlend, float starBrightness) {
      this(id, displayName, skyRgb, fogRgb, cloudRgb, sunriseRgb, skyLightRgb, lightBlend, starBrightness, -1, CustomWeatherMode.SERVER);
   }

   CustomSkyTheme(
      String id,
      String displayName,
      int skyRgb,
      int fogRgb,
      int cloudRgb,
      int sunriseRgb,
      int skyLightRgb,
      float lightBlend,
      float starBrightness,
      int liveSkyOrdinal,
      CustomWeatherMode defaultWeather
   ) {
      this.id = id;
      this.displayName = displayName;
      this.skyRgb = skyRgb;
      this.fogRgb = fogRgb;
      this.cloudRgb = cloudRgb;
      this.sunriseRgb = sunriseRgb;
      this.skyLightRgb = skyLightRgb;
      this.lightBlend = lightBlend;
      this.starBrightness = starBrightness;
      this.liveSkyOrdinal = liveSkyOrdinal;
      this.defaultWeather = defaultWeather;
   }

   public boolean isLiveShaderSky() {
      return this.liveSkyOrdinal >= 0;
   }

   public int getLiveSkyOrdinal() {
      return this.liveSkyOrdinal;
   }

   public CustomWeatherMode getDefaultWeather() {
      return this.defaultWeather;
   }

   public String getId() {
      return this.id;
   }

   public Identifier getTextureId() {
      return Identifier.fromNamespaceAndPath("nocturne", "textures/sky/" + this.id + ".png");
   }

   public Identifier getThumbTextureId() {
      return Identifier.fromNamespaceAndPath("nocturne", "textures/sky/thumb/" + this.id + ".png");
   }

   public String getDisplayName() {
      return this.displayName;
   }

   public int getSkyRgb() {
      return this.skyRgb;
   }

   public int getFogRgb() {
      return this.fogRgb;
   }

   public int getCloudRgb() {
      return this.cloudRgb;
   }

   public int getSunriseRgb() {
      return this.sunriseRgb;
   }

   public int getSkyLightRgb() {
      return this.skyLightRgb;
   }

   public float getLightBlend() {
      return this.lightBlend;
   }

   public float getStarBrightness() {
      return this.starBrightness;
   }

   public CustomSkyTheme next() {
      CustomSkyTheme[] all = values();
      return all[(this.ordinal() + 1) % all.length];
   }

   public static CustomSkyTheme fromId(String id) {
      if (id == null) {
         return GALAXY;
      }

      for (CustomSkyTheme theme : values()) {
         if (theme.id.equalsIgnoreCase(id)) {
            return theme;
         }
      }

      return GALAXY;
   }
}
