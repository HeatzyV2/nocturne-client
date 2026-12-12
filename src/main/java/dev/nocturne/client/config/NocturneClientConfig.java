package dev.nocturne.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import dev.nocturne.client.aura.AuraColor;
import dev.nocturne.client.aura.AuraStyle;
import dev.nocturne.client.aura.AuraTargetMode;
import dev.nocturne.client.crosshair.CrosshairColor;
import dev.nocturne.client.crosshair.CrosshairStyle;
import dev.nocturne.client.glint.CustomGlintColor;
import dev.nocturne.client.glint.CustomGlintStyle;
import dev.nocturne.client.glint.GlintTargetMode;
import dev.nocturne.client.gui.TitleScreenBackground;
import dev.nocturne.client.knife.KnifeType;
import dev.nocturne.client.outline.BlockOutlineColor;
import dev.nocturne.client.outline.BlockOutlineStyle;
import dev.nocturne.client.sky.CustomSkyTheme;
import dev.nocturne.client.sky.CustomWeatherMode;
import dev.nocturne.client.sky.SkyEffectMode;
import dev.nocturne.client.spotify.LyricLayoutMode;
import dev.nocturne.client.spotify.LyricMotion;
import dev.nocturne.client.spotify.LyricsAnimationStyle;
import dev.nocturne.client.spotify.LyricsColorPreset;
import dev.nocturne.client.spotify.LyricsFontStyle;
import dev.nocturne.client.spotify.SpotifyHudPosition;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class NocturneClientConfig {
   private static final Logger LOGGER = LoggerFactory.getLogger("NocturneClient");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String FILE_NAME = "nocturne-client.json";
   public static final int DEFAULT_MENU_KEY = 344;
   public static final int DEFAULT_KNIFE_INSPECT_KEY = 71;
   private static NocturneClientConfig instance;
   private int menuKeyCode = 344;
   private String accentId = NocturneAccent.LUNAR.getId();
   private String lastSelectedModuleId = "death_animations";
   private boolean wineGlassEnabled = true;
   private boolean customSkyEnabled = false;
   private String customSkyThemeId = CustomSkyTheme.GALAXY.getId();
   private float skyAnimationSpeed = 1.0F;
   private boolean skyFluidEffects = true;
   private String skyEffectModeId = SkyEffectMode.SHOOTING_STARS.getId();
   private String customWeatherId = CustomWeatherMode.SERVER.getId();
   private boolean customGlintEnabled = false;
   private String customGlintTargetModeId = GlintTargetMode.BOTH.getId();
   private String customGlintItemStyleId = CustomGlintStyle.AZURE_SURGE.getId();
   private String customGlintArmorStyleId = CustomGlintStyle.AZURE_SURGE.getId();
   private boolean customGlintTintEnabled = false;
   private String customGlintColorId = CustomGlintColor.CYAN.getId();
   private float customGlintIntensity = 1.35F;
   private float customGlintContrast = 1.0F;
   private float customGlintSaturation = 1.0F;
   private boolean customGlintBloomEnabled = true;
   private float customGlintBloomIntensity = 1.25F;
   private int customGlintBloomSpread = 45;
   private boolean swingSpeedEnabled = false;
   private float swingSpeedMultiplier = 1.0F;
   private boolean freelookEnabled = true;
   private boolean freelookToggleMode = false;
   private int freelookKeyCode = 342;
   private boolean blockOutlineEnabled = false;
   private String blockOutlineStyleId = BlockOutlineStyle.CORNERS_PARTICLES.getId();
   private String blockOutlineColorId = BlockOutlineColor.NEON_CYAN.getId();
   private float blockOutlineWidth = 2.5F;
   private float blockOutlineGlowIntensity = 1.0F;
   private boolean motionBlurEnabled = false;
   private float motionBlurStrength = 0.85F;
   private int motionBlurSamples = 16;
   private boolean zoomEnabled = false; // Nocturne's Zoom module (same C key) stays the default zoom
   private int zoomKeyCode = 67;
   private float zoomDefaultFactor = 0.28F;
   private boolean viewmodelEnabled = false;
   private float viewmodelX = 0.0F;
   private float viewmodelY = 0.0F;
   private float viewmodelZ = 0.0F;
   private float viewmodelScale = 1.0F;
   private float viewmodelPitch = 0.0F;
   private float viewmodelYaw = 0.0F;
   private float viewmodelRoll = 0.0F;
   private boolean viewmodelAffectOffhand = false;
   private boolean customFovEnabled = false;
   private transient int customHandFov;
   private float customFovValue = 115.0F;
   private boolean customFovDisableDynamic = false;
   private boolean saturationEnabled = false;
   private float saturationLevel = 1.35F;
   private boolean emoteSneakToStop = true;
   private boolean emoteWheelieEnabled = true;
   private boolean customKnifeEnabled = false;
   private String customKnifeId = KnifeType.NOCTURNE_CRIMSON_FANG.getId();
   private float customKnifeScale = 1.0F;
   private int customKnifeInspectKey = 71;
   private boolean customKnifeSfxEnabled = true;
   private boolean crosshairEnabled = false;
   private String crosshairStyleId = CrosshairStyle.NOCTURNE.getId();
   private String crosshairColorId = CrosshairColor.PURE_WHITE.getId();
   private float crosshairScale = 1.0F;
   private float crosshairOpacity = 0.95F;
   private boolean discordPresenceEnabled = true;
   private boolean discordShowStatus = true;
   private boolean discordShowElapsedTime = true;
   private String discordAppId = "1578767597724377133";
   private boolean spotifyHudEnabled = true;
   private boolean spotifyShowHudCard = true;
   private boolean spotifyShowProgressBar = true;
   private boolean spotifyHudLyrics = true;
   private int spotifyHudLyricLines = 2;
   private String spotifyHudPositionId = SpotifyHudPosition.BOTTOM_RIGHT.getId(); // top left holds Nocturne's coordinates
   private float spotifyHudScale = 1.0F;
   private float spotifyHudNormX = -1.0F;
   private float spotifyHudNormY = -1.0F;
   private boolean spotifyWorldLyricsEnabled = true;
   private boolean spotifyLyricsGlow = true;
   private String spotifyLyricsFontId = LyricsFontStyle.MONTSERRAT.getId();
   private String spotifyLyricsColorId = LyricsColorPreset.PURE_WHITE.getId();
   private String spotifyLyricsAnimationId = LyricsAnimationStyle.SLIDE_UP.getId();
   private String spotifyLayoutModeId = LyricLayoutMode.LINE.getId();
   private String spotifyAppearAnimId = LyricMotion.Appear.WAVE.getId();
   private String spotifyIdleAnimId = LyricMotion.Idle.WAVE.getId();
   private String spotifyDisappearAnimId = LyricMotion.Disappear.FADE.getId();
   private float spotifyLyricsScale = 1.0F;
   private boolean spotifyLyricsUppercase = false;
   private boolean spotifyLyricsFollowPlayer = true;
   private boolean spotifyLyricsDynamicWords = false;
   private boolean spotifyLyricsMusicNotes = true;
   private boolean customTitleScreenEnabled = true;
   private String titleScreenBackgroundId = TitleScreenBackground.OBSIDIAN_CRIMSON.getId();
   private boolean titleScreenRainEnabled = true;
   private boolean titleScreenParallaxEnabled = true;
   private boolean auraEnabled = false;
   private String auraStyleId = AuraStyle.GLOWING_ORBS.getId();
   private String auraTargetModeId = AuraTargetMode.SELF.getId();
   private boolean auraShowInFirstPerson = true;
   private String auraColorId = AuraColor.NEON_CYAN.getId();
   private int auraCustomR = 255;
   private int auraCustomG = 46;
   private int auraCustomB = 77;
   private int auraOrbCount = 6;
   private float auraOrbitRadius = 0.95F;
   private float auraOrbitSpeed = 1.1F;
   private float auraOrbSize = 1.0F;
   private transient Path configPath;

   public static synchronized NocturneClientConfig getInstance() {
      if (instance == null) {
         Path path = FabricLoader.getInstance().getConfigDir().resolve("nocturne-client.json");
         instance = loadOrCreate(path);
      }

      return instance;
   }

   public static NocturneClientConfig loadOrCreate(Path path) {
      NocturneClientConfig loaded = null;
      if (Files.exists(path)) {
         try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            loaded = (NocturneClientConfig)GSON.fromJson(json, NocturneClientConfig.class);
         } catch (IOException | JsonSyntaxException e) {
            LOGGER.warn("Failed to read Nocturne Client config, restoring defaults", e);
         }
      }

      if (loaded == null) {
         loaded = new NocturneClientConfig();
      }

      loaded.configPath = path;
      loaded.sanitize();
      loaded.save();
      return loaded;
   }

   private void sanitize() {
      if (this.menuKeyCode <= 0) {
         this.menuKeyCode = 344;
      }

      this.accentId = NocturneAccent.fromId(this.accentId).getId();
      if (this.lastSelectedModuleId == null || this.lastSelectedModuleId.isBlank()) {
         this.lastSelectedModuleId = "death_animations";
      }

      this.customSkyThemeId = CustomSkyTheme.fromId(this.customSkyThemeId).getId();
      this.skyAnimationSpeed = clampFloat(this.skyAnimationSpeed, 0.0F, 3.0F, 1.0F);
      this.skyEffectModeId = SkyEffectMode.fromId(this.skyEffectModeId).getId();
      this.customWeatherId = CustomWeatherMode.fromId(this.customWeatherId).getId();
      this.customGlintTargetModeId = GlintTargetMode.fromId(this.customGlintTargetModeId).getId();
      this.customGlintItemStyleId = CustomGlintStyle.fromId(this.customGlintItemStyleId).getId();
      this.customGlintArmorStyleId = CustomGlintStyle.fromId(this.customGlintArmorStyleId).getId();
      this.customGlintColorId = CustomGlintColor.fromId(this.customGlintColorId).getId();
      this.customGlintIntensity = clampFloat(this.customGlintIntensity, 0.25F, 2.5F, 1.35F);
      this.customGlintContrast = clampFloat(this.customGlintContrast, 0.5F, 2.0F, 1.0F);
      this.customGlintSaturation = clampFloat(this.customGlintSaturation, 0.0F, 1.8F, 1.0F);
      this.customGlintBloomIntensity = clampFloat(this.customGlintBloomIntensity, 0.1F, 3.0F, 1.25F);
      this.customGlintBloomSpread = Math.max(10, Math.min(100, this.customGlintBloomSpread));
      this.swingSpeedMultiplier = clampFloat(this.swingSpeedMultiplier, 0.08F, 2.5F, 1.0F);
      if (this.freelookKeyCode <= 0) {
         this.freelookKeyCode = 342;
      }

      this.blockOutlineStyleId = BlockOutlineStyle.fromId(this.blockOutlineStyleId).getId();
      this.blockOutlineColorId = BlockOutlineColor.fromId(this.blockOutlineColorId).getId();
      this.blockOutlineWidth = clampFloat(this.blockOutlineWidth, 1.0F, 6.0F, 2.5F);
      this.blockOutlineGlowIntensity = clampFloat(this.blockOutlineGlowIntensity, 0.0F, 2.0F, 1.0F);
      this.motionBlurStrength = clampFloat(this.motionBlurStrength, 0.05F, 2.0F, 0.85F);
      this.motionBlurSamples = Math.max(4, Math.min(32, this.motionBlurSamples));
      if (this.zoomKeyCode <= 0) {
         this.zoomKeyCode = 67;
      }

      this.zoomDefaultFactor = clampFloat(this.zoomDefaultFactor, 0.06F, 0.7F, 0.28F);
      this.crosshairStyleId = CrosshairStyle.fromId(this.crosshairStyleId).getId();
      this.crosshairColorId = CrosshairColor.fromId(this.crosshairColorId).getId();
      this.crosshairScale = clampFloat(this.crosshairScale, 0.5F, 2.5F, 1.0F);
      this.crosshairOpacity = clampFloat(this.crosshairOpacity, 0.25F, 1.0F, 0.95F);
      this.viewmodelX = clampFloat(this.viewmodelX, -1.0F, 1.0F, 0.0F);
      this.viewmodelY = clampFloat(this.viewmodelY, -1.0F, 1.0F, 0.0F);
      this.viewmodelZ = clampFloat(this.viewmodelZ, -1.5F, 1.5F, 0.0F);
      this.viewmodelScale = clampFloat(this.viewmodelScale, 0.25F, 2.0F, 1.0F);
      this.viewmodelPitch = clampFloat(this.viewmodelPitch, -90.0F, 90.0F, 0.0F);
      this.viewmodelYaw = clampFloat(this.viewmodelYaw, -90.0F, 90.0F, 0.0F);
      this.viewmodelRoll = clampFloat(this.viewmodelRoll, -90.0F, 90.0F, 0.0F);
      this.customFovValue = clampFloat(this.customFovValue, 30.0F, 170.0F, 115.0F);
      this.saturationLevel = clampFloat(this.saturationLevel, 0.0F, 2.5F, 1.35F);
      if (this.discordAppId == null
         || this.discordAppId.isBlank()
         || "1310294827164033054".equals(this.discordAppId)
         || "1054951789318909972".equals(this.discordAppId)
         || "1574483134769135658".equals(this.discordAppId)) {
         this.discordAppId = "1578767597724377133";
      }

      this.spotifyHudPositionId = SpotifyHudPosition.fromId(this.spotifyHudPositionId).getId();
      this.spotifyHudScale = clampFloat(this.spotifyHudScale, 0.4F, 1.5F, 1.0F);
      this.spotifyLyricsFontId = LyricsFontStyle.fromId(this.spotifyLyricsFontId).getId();
      this.spotifyLyricsColorId = LyricsColorPreset.fromId(this.spotifyLyricsColorId).getId();
      this.spotifyLyricsAnimationId = LyricsAnimationStyle.fromId(this.spotifyLyricsAnimationId).getId();
      this.spotifyLayoutModeId = LyricLayoutMode.fromId(this.spotifyLayoutModeId).getId();
      this.spotifyAppearAnimId = LyricMotion.Appear.fromId(this.spotifyAppearAnimId).getId();
      this.spotifyIdleAnimId = LyricMotion.Idle.fromId(this.spotifyIdleAnimId).getId();
      this.spotifyDisappearAnimId = LyricMotion.Disappear.fromId(this.spotifyDisappearAnimId).getId();
      this.spotifyLyricsScale = clampFloat(this.spotifyLyricsScale, 0.6F, 1.8F, 1.0F);
      this.auraStyleId = AuraStyle.fromId(this.auraStyleId).getId();
      this.auraTargetModeId = AuraTargetMode.fromId(this.auraTargetModeId).getId();
      this.auraColorId = AuraColor.fromId(this.auraColorId).getId();
      this.auraCustomR = Math.max(0, Math.min(255, this.auraCustomR));
      this.auraCustomG = Math.max(0, Math.min(255, this.auraCustomG));
      this.auraCustomB = Math.max(0, Math.min(255, this.auraCustomB));
      this.auraOrbCount = Math.max(3, Math.min(12, this.auraOrbCount));
      this.auraOrbitRadius = clampFloat(this.auraOrbitRadius, 0.55F, 1.8F, 0.95F);
      this.auraOrbitSpeed = clampFloat(this.auraOrbitSpeed, 0.3F, 3.0F, 1.1F);
      this.auraOrbSize = clampFloat(this.auraOrbSize, 0.5F, 2.0F, 1.0F);
   }

   private static float clampFloat(float value, float min, float max, float fallback) {
      return !Float.isFinite(value) ? fallback : Math.max(min, Math.min(max, value));
   }

   public synchronized void save() {
      if (this.configPath != null) {
         try {
            Path parent = this.configPath.getParent();
            if (parent != null) {
               Files.createDirectories(parent);
            }

            Files.writeString(this.configPath, GSON.toJson(this), StandardCharsets.UTF_8);
         } catch (IOException e) {
            LOGGER.warn("Failed to save Nocturne Client config", e);
         }
      }
   }

   public int getMenuKeyCode() {
      return this.menuKeyCode;
   }

   public void setMenuKeyCode(int menuKeyCode) {
      if (menuKeyCode > 0 && this.menuKeyCode != menuKeyCode) {
         this.menuKeyCode = menuKeyCode;
         this.save();
      }
   }

   public NocturneAccent getAccent() {
      return NocturneAccent.fromId(this.accentId);
   }

   public void setAccent(NocturneAccent accent) {
      NocturneAccent safe = accent != null ? accent : NocturneAccent.LUNAR;
      if (!safe.getId().equals(this.accentId)) {
         this.accentId = safe.getId();
         this.save();
      }
   }

   public String getLastSelectedModuleId() {
      return this.lastSelectedModuleId;
   }

   public void setLastSelectedModuleId(String lastSelectedModuleId) {
      if (lastSelectedModuleId != null && !lastSelectedModuleId.isBlank() && !lastSelectedModuleId.equals(this.lastSelectedModuleId)) {
         this.lastSelectedModuleId = lastSelectedModuleId;
         this.save();
      }
   }

   public boolean isWineGlassEnabled() {
      return this.wineGlassEnabled;
   }

   public void setWineGlassEnabled(boolean wineGlassEnabled) {
      if (this.wineGlassEnabled != wineGlassEnabled) {
         this.wineGlassEnabled = wineGlassEnabled;
         this.save();
      }
   }

   public boolean isCustomSkyEnabled() {
      return this.customSkyEnabled;
   }

   public void setCustomSkyEnabled(boolean customSkyEnabled) {
      if (this.customSkyEnabled != customSkyEnabled) {
         this.customSkyEnabled = customSkyEnabled;
         this.save();
      }
   }

   public CustomSkyTheme getCustomSkyTheme() {
      return CustomSkyTheme.fromId(this.customSkyThemeId);
   }

   public void setCustomSkyTheme(CustomSkyTheme theme) {
      CustomSkyTheme safe = theme != null ? theme : CustomSkyTheme.GALAXY;
      if (!safe.getId().equals(this.customSkyThemeId)) {
         this.customSkyThemeId = safe.getId();
         this.save();
      }
   }

   public float getSkyAnimationSpeed() {
      return this.skyAnimationSpeed;
   }

   public void setSkyAnimationSpeed(float speed) {
      float rounded = Math.round(clampFloat(speed, 0.0F, 3.0F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.skyAnimationSpeed - rounded) > 1.0E-4F) {
         this.skyAnimationSpeed = rounded;
         this.save();
      }
   }

   public boolean isSkyFluidEffects() {
      return this.skyFluidEffects;
   }

   public void setSkyFluidEffects(boolean fluid) {
      if (this.skyFluidEffects != fluid) {
         this.skyFluidEffects = fluid;
         this.save();
      }
   }

   public SkyEffectMode getSkyEffectMode() {
      return SkyEffectMode.fromId(this.skyEffectModeId);
   }

   public void setSkyEffectMode(SkyEffectMode mode) {
      SkyEffectMode safe = mode != null ? mode : SkyEffectMode.SHOOTING_STARS;
      if (!safe.getId().equals(this.skyEffectModeId)) {
         this.skyEffectModeId = safe.getId();
         this.save();
      }
   }

   public CustomWeatherMode getCustomWeatherMode() {
      return CustomWeatherMode.fromId(this.customWeatherId);
   }

   public void setCustomWeatherMode(CustomWeatherMode mode) {
      CustomWeatherMode safe = mode != null ? mode : CustomWeatherMode.SERVER;
      if (!safe.getId().equals(this.customWeatherId)) {
         this.customWeatherId = safe.getId();
         this.save();
      }
   }

   public boolean isCustomGlintEnabled() {
      return this.customGlintEnabled;
   }

   public void setCustomGlintEnabled(boolean customGlintEnabled) {
      if (this.customGlintEnabled != customGlintEnabled) {
         this.customGlintEnabled = customGlintEnabled;
         this.save();
      }
   }

   public CustomGlintStyle getCustomGlintItemStyle() {
      return CustomGlintStyle.fromId(this.customGlintItemStyleId);
   }

   public void setCustomGlintItemStyle(CustomGlintStyle style) {
      CustomGlintStyle safe = style != null ? style : CustomGlintStyle.AZURE_SURGE;
      if (!safe.getId().equals(this.customGlintItemStyleId)) {
         this.customGlintItemStyleId = safe.getId();
         this.save();
      }
   }

   public CustomGlintStyle getCustomGlintArmorStyle() {
      return CustomGlintStyle.fromId(this.customGlintArmorStyleId);
   }

   public void setCustomGlintArmorStyle(CustomGlintStyle style) {
      CustomGlintStyle safe = style != null ? style : CustomGlintStyle.AZURE_SURGE;
      if (!safe.getId().equals(this.customGlintArmorStyleId)) {
         this.customGlintArmorStyleId = safe.getId();
         this.save();
      }
   }

   public boolean isCustomGlintTintEnabled() {
      return this.customGlintTintEnabled;
   }

   public void setCustomGlintTintEnabled(boolean enabled) {
      if (this.customGlintTintEnabled != enabled) {
         this.customGlintTintEnabled = enabled;
         this.save();
      }
   }

   public CustomGlintColor getCustomGlintColor() {
      return CustomGlintColor.fromId(this.customGlintColorId);
   }

   public void setCustomGlintColor(CustomGlintColor color) {
      CustomGlintColor safe = color != null ? color : CustomGlintColor.CYAN;
      if (!safe.getId().equals(this.customGlintColorId)) {
         this.customGlintColorId = safe.getId();
         this.save();
      }
   }

   public float getCustomGlintIntensity() {
      return this.customGlintIntensity;
   }

   public void setCustomGlintIntensity(float intensity) {
      float rounded = Math.round(clampFloat(intensity, 0.25F, 2.5F, 1.35F) * 20.0F) / 20.0F;
      if (Math.abs(this.customGlintIntensity - rounded) > 1.0E-4F) {
         this.customGlintIntensity = rounded;
         this.save();
      }
   }

   public GlintTargetMode getCustomGlintTargetMode() {
      return GlintTargetMode.fromId(this.customGlintTargetModeId);
   }

   public void setCustomGlintTargetMode(GlintTargetMode mode) {
      GlintTargetMode safe = mode != null ? mode : GlintTargetMode.BOTH;
      if (!safe.getId().equals(this.customGlintTargetModeId)) {
         this.customGlintTargetModeId = safe.getId();
         this.save();
      }
   }

   public float getCustomGlintContrast() {
      return this.customGlintContrast;
   }

   public void setCustomGlintContrast(float contrast) {
      float rounded = Math.round(clampFloat(contrast, 0.5F, 2.0F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.customGlintContrast - rounded) > 1.0E-4F) {
         this.customGlintContrast = rounded;
         this.save();
      }
   }

   public float getCustomGlintSaturation() {
      return this.customGlintSaturation;
   }

   public void setCustomGlintSaturation(float saturation) {
      float rounded = Math.round(clampFloat(saturation, 0.0F, 1.8F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.customGlintSaturation - rounded) > 1.0E-4F) {
         this.customGlintSaturation = rounded;
         this.save();
      }
   }

   public boolean isSwingSpeedEnabled() {
      return this.swingSpeedEnabled;
   }

   public void setSwingSpeedEnabled(boolean enabled) {
      if (this.swingSpeedEnabled != enabled) {
         this.swingSpeedEnabled = enabled;
         this.save();
      }
   }

   public float getSwingSpeedMultiplier() {
      return this.swingSpeedMultiplier;
   }

   public void setSwingSpeedMultiplier(float multiplier) {
      float rounded = Math.round(clampFloat(multiplier, 0.08F, 2.5F, 1.0F) * 25.0F) / 25.0F;
      if (Math.abs(this.swingSpeedMultiplier - rounded) > 1.0E-4F) {
         this.swingSpeedMultiplier = rounded;
         this.save();
      }
   }

   public boolean isFreelookEnabled() {
      return this.freelookEnabled;
   }

   public void setFreelookEnabled(boolean enabled) {
      if (this.freelookEnabled != enabled) {
         this.freelookEnabled = enabled;
         this.save();
      }
   }

   public boolean isFreelookToggleMode() {
      return this.freelookToggleMode;
   }

   public void setFreelookToggleMode(boolean toggleMode) {
      if (this.freelookToggleMode != toggleMode) {
         this.freelookToggleMode = toggleMode;
         this.save();
      }
   }

   public int getFreelookKeyCode() {
      return this.freelookKeyCode;
   }

   public void setFreelookKeyCode(int keyCode) {
      if (keyCode > 0 && this.freelookKeyCode != keyCode) {
         this.freelookKeyCode = keyCode;
         this.save();
      }
   }

   public boolean isBlockOutlineEnabled() {
      return this.blockOutlineEnabled;
   }

   public void setBlockOutlineEnabled(boolean enabled) {
      if (this.blockOutlineEnabled != enabled) {
         this.blockOutlineEnabled = enabled;
         this.save();
      }
   }

   public BlockOutlineStyle getBlockOutlineStyle() {
      return BlockOutlineStyle.fromId(this.blockOutlineStyleId);
   }

   public void setBlockOutlineStyle(BlockOutlineStyle style) {
      BlockOutlineStyle safe = style != null ? style : BlockOutlineStyle.CORNERS_PARTICLES;
      if (!safe.getId().equals(this.blockOutlineStyleId)) {
         this.blockOutlineStyleId = safe.getId();
         this.save();
      }
   }

   public BlockOutlineColor getBlockOutlineColor() {
      return BlockOutlineColor.fromId(this.blockOutlineColorId);
   }

   public void setBlockOutlineColor(BlockOutlineColor color) {
      BlockOutlineColor safe = color != null ? color : BlockOutlineColor.NEON_CYAN;
      if (!safe.getId().equals(this.blockOutlineColorId)) {
         this.blockOutlineColorId = safe.getId();
         this.save();
      }
   }

   public float getBlockOutlineWidth() {
      return this.blockOutlineWidth;
   }

   public void setBlockOutlineWidth(float width) {
      float rounded = Math.round(clampFloat(width, 1.0F, 6.0F, 2.5F) * 4.0F) / 4.0F;
      if (Math.abs(this.blockOutlineWidth - rounded) > 1.0E-4F) {
         this.blockOutlineWidth = rounded;
         this.save();
      }
   }

   public float getBlockOutlineGlowIntensity() {
      return this.blockOutlineGlowIntensity;
   }

   public void setBlockOutlineGlowIntensity(float intensity) {
      float rounded = Math.round(clampFloat(intensity, 0.0F, 2.0F, 1.0F) * 10.0F) / 10.0F;
      if (Math.abs(this.blockOutlineGlowIntensity - rounded) > 1.0E-4F) {
         this.blockOutlineGlowIntensity = rounded;
         this.save();
      }
   }

   public boolean isMotionBlurEnabled() {
      return this.motionBlurEnabled;
   }

   public void setMotionBlurEnabled(boolean enabled) {
      if (this.motionBlurEnabled != enabled) {
         this.motionBlurEnabled = enabled;
         this.save();
      }
   }

   public float getMotionBlurStrength() {
      return this.motionBlurStrength;
   }

   public void setMotionBlurStrength(float strength) {
      float rounded = Math.round(clampFloat(strength, 0.05F, 2.0F, 0.85F) * 20.0F) / 20.0F;
      if (Math.abs(this.motionBlurStrength - rounded) > 1.0E-4F) {
         this.motionBlurStrength = rounded;
         this.save();
      }
   }

   public boolean isDiscordPresenceEnabled() {
      return this.discordPresenceEnabled;
   }

   public void setDiscordPresenceEnabled(boolean enabled) {
      if (this.discordPresenceEnabled != enabled) {
         this.discordPresenceEnabled = enabled;
         this.save();
      }
   }

   public boolean isDiscordShowStatus() {
      return this.discordShowStatus;
   }

   public void setDiscordShowStatus(boolean showStatus) {
      if (this.discordShowStatus != showStatus) {
         this.discordShowStatus = showStatus;
         this.save();
      }
   }

   public boolean isDiscordShowElapsedTime() {
      return this.discordShowElapsedTime;
   }

   public void setDiscordShowElapsedTime(boolean showElapsed) {
      if (this.discordShowElapsedTime != showElapsed) {
         this.discordShowElapsedTime = showElapsed;
         this.save();
      }
   }

   public String getDiscordAppId() {
      return this.discordAppId != null && !this.discordAppId.isBlank() ? this.discordAppId.trim() : "1578767597724377133";
   }

   public boolean isSpotifyHudEnabled() {
      return this.spotifyHudEnabled;
   }

   public void setSpotifyHudEnabled(boolean spotifyHudEnabled) {
      if (this.spotifyHudEnabled != spotifyHudEnabled) {
         this.spotifyHudEnabled = spotifyHudEnabled;
         this.save();
      }
   }

   public boolean isSpotifyShowHudCard() {
      return this.spotifyShowHudCard;
   }

   public void setSpotifyShowHudCard(boolean spotifyShowHudCard) {
      if (this.spotifyShowHudCard != spotifyShowHudCard) {
         this.spotifyShowHudCard = spotifyShowHudCard;
         this.save();
      }
   }

   public boolean isSpotifyHudLyrics() {
      return this.spotifyHudLyrics;
   }

   public void setSpotifyHudLyrics(boolean spotifyHudLyrics) {
      if (this.spotifyHudLyrics != spotifyHudLyrics) {
         this.spotifyHudLyrics = spotifyHudLyrics;
         this.save();
      }
   }

   public int getSpotifyHudLyricLines() {
      return Math.max(1, Math.min(3, this.spotifyHudLyricLines));
   }

   public void setSpotifyHudLyricLines(int lines) {
      int safe = Math.max(1, Math.min(3, lines));
      if (this.spotifyHudLyricLines != safe) {
         this.spotifyHudLyricLines = safe;
         this.save();
      }
   }

   public boolean isSpotifyShowProgressBar() {
      return this.spotifyShowProgressBar;
   }

   public void setSpotifyShowProgressBar(boolean spotifyShowProgressBar) {
      if (this.spotifyShowProgressBar != spotifyShowProgressBar) {
         this.spotifyShowProgressBar = spotifyShowProgressBar;
         this.save();
      }
   }

   public SpotifyHudPosition getSpotifyHudPosition() {
      return SpotifyHudPosition.fromId(this.spotifyHudPositionId);
   }

   public void setSpotifyHudPosition(SpotifyHudPosition position) {
      SpotifyHudPosition safe = position != null ? position : SpotifyHudPosition.TOP_LEFT;
      if (!safe.getId().equals(this.spotifyHudPositionId) || this.spotifyHudNormX >= 0.0F) {
         this.spotifyHudPositionId = safe.getId();
         this.spotifyHudNormX = -1.0F;
         this.spotifyHudNormY = -1.0F;
         this.save();
      }
   }

   public boolean hasCustomSpotifyHudPos() {
      return this.spotifyHudNormX >= 0.0F && this.spotifyHudNormY >= 0.0F;
   }

   public float getSpotifyHudNormX() {
      return this.spotifyHudNormX;
   }

   public float getSpotifyHudNormY() {
      return this.spotifyHudNormY;
   }

   public void setSpotifyHudCustomPos(float normX, float normY) {
      float cx = clampFloat(normX, 0.0F, 1.0F, 0.02F);
      float cy = clampFloat(normY, 0.0F, 1.0F, 0.02F);
      this.spotifyHudNormX = cx;
      this.spotifyHudNormY = cy;
      this.save();
   }

   public void resetHudPositions() {
      this.spotifyHudNormX = -1.0F;
      this.spotifyHudNormY = -1.0F;
      this.save();
   }

   public float getSpotifyHudScale() {
      return this.spotifyHudScale;
   }

   public void setSpotifyHudScale(float scale) {
      float rounded = Math.round(clampFloat(scale, 0.4F, 1.5F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.spotifyHudScale - rounded) > 1.0E-4F) {
         this.spotifyHudScale = rounded;
         this.save();
      }
   }

   public boolean isSpotifyWorldLyricsEnabled() {
      return this.spotifyWorldLyricsEnabled;
   }

   public void setSpotifyWorldLyricsEnabled(boolean enabled) {
      if (this.spotifyWorldLyricsEnabled != enabled) {
         this.spotifyWorldLyricsEnabled = enabled;
         this.save();
      }
   }

   public boolean isSpotifyLyricsGlow() {
      return this.spotifyLyricsGlow;
   }

   public void setSpotifyLyricsGlow(boolean glow) {
      if (this.spotifyLyricsGlow != glow) {
         this.spotifyLyricsGlow = glow;
         this.save();
      }
   }

   public LyricsFontStyle getSpotifyLyricsFont() {
      return LyricsFontStyle.fromId(this.spotifyLyricsFontId);
   }

   public void setSpotifyLyricsFont(LyricsFontStyle font) {
      LyricsFontStyle safe = font != null ? font : LyricsFontStyle.MONTSERRAT;
      if (!safe.getId().equals(this.spotifyLyricsFontId)) {
         this.spotifyLyricsFontId = safe.getId();
         this.save();
      }
   }

   public LyricsColorPreset getSpotifyLyricsColor() {
      return LyricsColorPreset.fromId(this.spotifyLyricsColorId);
   }

   public void setSpotifyLyricsColor(LyricsColorPreset color) {
      LyricsColorPreset safe = color != null ? color : LyricsColorPreset.PURE_WHITE;
      if (!safe.getId().equals(this.spotifyLyricsColorId)) {
         this.spotifyLyricsColorId = safe.getId();
         this.save();
      }
   }

   public LyricsAnimationStyle getSpotifyLyricsAnimation() {
      return LyricsAnimationStyle.fromId(this.spotifyLyricsAnimationId);
   }

   public void setSpotifyLyricsAnimation(LyricsAnimationStyle anim) {
      LyricsAnimationStyle safe = anim != null ? anim : LyricsAnimationStyle.SLIDE_UP;
      if (!safe.getId().equals(this.spotifyLyricsAnimationId)) {
         this.spotifyLyricsAnimationId = safe.getId();
         this.save();
      }
   }

   public float getSpotifyLyricsScale() {
      return this.spotifyLyricsScale;
   }

   public void setSpotifyLyricsScale(float scale) {
      float rounded = Math.round(clampFloat(scale, 0.6F, 1.8F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.spotifyLyricsScale - rounded) > 1.0E-4F) {
         this.spotifyLyricsScale = rounded;
         this.save();
      }
   }

   public boolean isSpotifyLyricsUppercase() {
      return this.spotifyLyricsUppercase;
   }

   public void setSpotifyLyricsUppercase(boolean uppercase) {
      if (this.spotifyLyricsUppercase != uppercase) {
         this.spotifyLyricsUppercase = uppercase;
         this.save();
      }
   }

   public boolean isSpotifyLyricsFollowPlayer() {
      return this.spotifyLyricsFollowPlayer;
   }

   public void setSpotifyLyricsFollowPlayer(boolean followPlayer) {
      if (this.spotifyLyricsFollowPlayer != followPlayer) {
         this.spotifyLyricsFollowPlayer = followPlayer;
         this.save();
      }
   }

   public boolean isSpotifyLyricsDynamicWords() {
      return this.spotifyLyricsDynamicWords;
   }

   public void setSpotifyLyricsDynamicWords(boolean dynamicWords) {
      if (this.spotifyLyricsDynamicWords != dynamicWords) {
         this.spotifyLyricsDynamicWords = dynamicWords;
         this.save();
      }
   }

   public boolean isCustomGlintBloomEnabled() {
      return this.customGlintBloomEnabled;
   }

   public void setCustomGlintBloomEnabled(boolean enabled) {
      if (this.customGlintBloomEnabled != enabled) {
         this.customGlintBloomEnabled = enabled;
         this.save();
      }
   }

   public float getCustomGlintBloomIntensity() {
      return this.customGlintBloomIntensity;
   }

   public void setCustomGlintBloomIntensity(float intensity) {
      float rounded = Math.round(clampFloat(intensity, 0.1F, 3.0F, 1.25F) * 20.0F) / 20.0F;
      if (Math.abs(this.customGlintBloomIntensity - rounded) > 1.0E-4F) {
         this.customGlintBloomIntensity = rounded;
         this.save();
      }
   }

   public int getCustomGlintBloomSpread() {
      return this.customGlintBloomSpread;
   }

   public void setCustomGlintBloomSpread(int spread) {
      int clamped = Math.max(10, Math.min(100, spread));
      if (this.customGlintBloomSpread != clamped) {
         this.customGlintBloomSpread = clamped;
         this.save();
      }
   }

   public boolean isViewmodelEnabled() {
      return this.viewmodelEnabled;
   }

   public void setViewmodelEnabled(boolean enabled) {
      if (this.viewmodelEnabled != enabled) {
         this.viewmodelEnabled = enabled;
         this.save();
      }
   }

   public float getViewmodelX() {
      return this.viewmodelX;
   }

   public void setViewmodelX(float v) {
      float rounded = Math.round(clampFloat(v, -1.0F, 1.0F, 0.0F) * 100.0F) / 100.0F;
      if (Math.abs(this.viewmodelX - rounded) > 1.0E-4F) {
         this.viewmodelX = rounded;
         this.save();
      }
   }

   public float getViewmodelY() {
      return this.viewmodelY;
   }

   public void setViewmodelY(float v) {
      float rounded = Math.round(clampFloat(v, -1.0F, 1.0F, 0.0F) * 100.0F) / 100.0F;
      if (Math.abs(this.viewmodelY - rounded) > 1.0E-4F) {
         this.viewmodelY = rounded;
         this.save();
      }
   }

   public float getViewmodelZ() {
      return this.viewmodelZ;
   }

   public void setViewmodelZ(float v) {
      float rounded = Math.round(clampFloat(v, -1.5F, 1.5F, 0.0F) * 100.0F) / 100.0F;
      if (Math.abs(this.viewmodelZ - rounded) > 1.0E-4F) {
         this.viewmodelZ = rounded;
         this.save();
      }
   }

   public float getViewmodelScale() {
      return this.viewmodelScale;
   }

   public void setViewmodelScale(float v) {
      float rounded = Math.round(clampFloat(v, 0.25F, 2.0F, 1.0F) * 100.0F) / 100.0F;
      if (Math.abs(this.viewmodelScale - rounded) > 1.0E-4F) {
         this.viewmodelScale = rounded;
         this.save();
      }
   }

   public float getViewmodelPitch() {
      return this.viewmodelPitch;
   }

   public void setViewmodelPitch(float v) {
      float rounded = Math.round(clampFloat(v, -90.0F, 90.0F, 0.0F));
      if (Math.abs(this.viewmodelPitch - rounded) > 0.01F) {
         this.viewmodelPitch = rounded;
         this.save();
      }
   }

   public float getViewmodelYaw() {
      return this.viewmodelYaw;
   }

   public void setViewmodelYaw(float v) {
      float rounded = Math.round(clampFloat(v, -90.0F, 90.0F, 0.0F));
      if (Math.abs(this.viewmodelYaw - rounded) > 0.01F) {
         this.viewmodelYaw = rounded;
         this.save();
      }
   }

   public float getViewmodelRoll() {
      return this.viewmodelRoll;
   }

   public void setViewmodelRoll(float v) {
      float rounded = Math.round(clampFloat(v, -90.0F, 90.0F, 0.0F));
      if (Math.abs(this.viewmodelRoll - rounded) > 0.01F) {
         this.viewmodelRoll = rounded;
         this.save();
      }
   }

   public boolean isViewmodelAffectOffhand() {
      return this.viewmodelAffectOffhand;
   }

   public void setViewmodelAffectOffhand(boolean affectOffhand) {
      if (this.viewmodelAffectOffhand != affectOffhand) {
         this.viewmodelAffectOffhand = affectOffhand;
         this.save();
      }
   }

   public int getCustomHandFov() {
      return this.customHandFov;
   }

   public void setCustomHandFov(int fov) {
      this.customHandFov = fov;
   }

   public boolean isCustomFovEnabled() {
      return this.customFovEnabled;
   }

   public void setCustomFovEnabled(boolean enabled) {
      if (this.customFovEnabled != enabled) {
         this.customFovEnabled = enabled;
         this.save();
      }
   }

   public float getCustomFovValue() {
      return this.customFovValue;
   }

   public void setCustomFovValue(float fov) {
      float rounded = Math.round(clampFloat(fov, 30.0F, 170.0F, 115.0F));
      if (Math.abs(this.customFovValue - rounded) > 0.01F) {
         this.customFovValue = rounded;
         this.save();
      }
   }

   public boolean isCustomFovDisableDynamic() {
      return this.customFovDisableDynamic;
   }

   public void setCustomFovDisableDynamic(boolean disableDynamic) {
      if (this.customFovDisableDynamic != disableDynamic) {
         this.customFovDisableDynamic = disableDynamic;
         this.save();
      }
   }

   public boolean isSaturationEnabled() {
      return this.saturationEnabled;
   }

   public void setSaturationEnabled(boolean enabled) {
      if (this.saturationEnabled != enabled) {
         this.saturationEnabled = enabled;
         this.save();
      }
   }

   public float getSaturationLevel() {
      return this.saturationLevel;
   }

   public void setSaturationLevel(float level) {
      float rounded = Math.round(clampFloat(level, 0.0F, 2.5F, 1.35F) * 20.0F) / 20.0F;
      if (Math.abs(this.saturationLevel - rounded) > 1.0E-4F) {
         this.saturationLevel = rounded;
         this.save();
      }
   }

   public int getMotionBlurSamples() {
      return this.motionBlurSamples;
   }

   public void setMotionBlurSamples(int samples) {
      int clamped = Math.max(4, Math.min(32, samples));
      if (this.motionBlurSamples != clamped) {
         this.motionBlurSamples = clamped;
         this.save();
      }
   }

   public boolean isZoomEnabled() {
      return this.zoomEnabled;
   }

   public void setZoomEnabled(boolean enabled) {
      if (this.zoomEnabled != enabled) {
         this.zoomEnabled = enabled;
         this.save();
      }
   }

   public int getZoomKeyCode() {
      return this.zoomKeyCode;
   }

   public void setZoomKeyCode(int keyCode) {
      if (keyCode > 0 && this.zoomKeyCode != keyCode) {
         this.zoomKeyCode = keyCode;
         this.save();
      }
   }

   public float getZoomDefaultFactor() {
      return this.zoomDefaultFactor;
   }

   public void setZoomDefaultFactor(float factor) {
      float rounded = Math.round(clampFloat(factor, 0.06F, 0.7F, 0.28F) * 100.0F) / 100.0F;
      if (Math.abs(this.zoomDefaultFactor - rounded) > 1.0E-4F) {
         this.zoomDefaultFactor = rounded;
         this.save();
      }
   }

   public boolean isEmoteSneakToStop() {
      return this.emoteSneakToStop;
   }

   public void setEmoteSneakToStop(boolean sneakToStop) {
      if (this.emoteSneakToStop != sneakToStop) {
         this.emoteSneakToStop = sneakToStop;
         this.save();
      }
   }

   public LyricLayoutMode getSpotifyLayoutMode() {
      return LyricLayoutMode.fromId(this.spotifyLayoutModeId);
   }

   public void setSpotifyLayoutMode(LyricLayoutMode mode) {
      LyricLayoutMode safe = mode != null ? mode : LyricLayoutMode.LINE;
      if (!safe.getId().equals(this.spotifyLayoutModeId)) {
         this.spotifyLayoutModeId = safe.getId();
         this.save();
      }
   }

   public LyricMotion.Appear getSpotifyAppearAnim() {
      return LyricMotion.Appear.fromId(this.spotifyAppearAnimId);
   }

   public void setSpotifyAppearAnim(LyricMotion.Appear appear) {
      LyricMotion.Appear safe = appear != null ? appear : LyricMotion.Appear.WAVE;
      if (!safe.getId().equals(this.spotifyAppearAnimId)) {
         this.spotifyAppearAnimId = safe.getId();
         this.save();
      }
   }

   public LyricMotion.Idle getSpotifyIdleAnim() {
      return LyricMotion.Idle.fromId(this.spotifyIdleAnimId);
   }

   public void setSpotifyIdleAnim(LyricMotion.Idle idle) {
      LyricMotion.Idle safe = idle != null ? idle : LyricMotion.Idle.WAVE;
      if (!safe.getId().equals(this.spotifyIdleAnimId)) {
         this.spotifyIdleAnimId = safe.getId();
         this.save();
      }
   }

   public LyricMotion.Disappear getSpotifyDisappearAnim() {
      return LyricMotion.Disappear.fromId(this.spotifyDisappearAnimId);
   }

   public void setSpotifyDisappearAnim(LyricMotion.Disappear disappear) {
      LyricMotion.Disappear safe = disappear != null ? disappear : LyricMotion.Disappear.FADE;
      if (!safe.getId().equals(this.spotifyDisappearAnimId)) {
         this.spotifyDisappearAnimId = safe.getId();
         this.save();
      }
   }

   public boolean isSpotifyLyricsMusicNotes() {
      return this.spotifyLyricsMusicNotes;
   }

   public void setSpotifyLyricsMusicNotes(boolean musicNotes) {
      if (this.spotifyLyricsMusicNotes != musicNotes) {
         this.spotifyLyricsMusicNotes = musicNotes;
         this.save();
      }
   }

   public boolean isCrosshairEnabled() {
      return this.crosshairEnabled;
   }

   public void setCrosshairEnabled(boolean enabled) {
      if (this.crosshairEnabled != enabled) {
         this.crosshairEnabled = enabled;
         this.save();
      }
   }

   public CrosshairStyle getCrosshairStyle() {
      return CrosshairStyle.fromId(this.crosshairStyleId);
   }

   public void setCrosshairStyle(CrosshairStyle style) {
      CrosshairStyle safe = style != null ? style : CrosshairStyle.NOCTURNE;
      if (!safe.getId().equals(this.crosshairStyleId)) {
         this.crosshairStyleId = safe.getId();
         this.save();
      }
   }

   public CrosshairColor getCrosshairColor() {
      return CrosshairColor.fromId(this.crosshairColorId);
   }

   public void setCrosshairColor(CrosshairColor color) {
      CrosshairColor safe = color != null ? color : CrosshairColor.PURE_WHITE;
      if (!safe.getId().equals(this.crosshairColorId)) {
         this.crosshairColorId = safe.getId();
         this.save();
      }
   }

   public float getCrosshairScale() {
      return this.crosshairScale;
   }

   public void setCrosshairScale(float scale) {
      float rounded = Math.round(clampFloat(scale, 0.5F, 2.5F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.crosshairScale - rounded) > 1.0E-4F) {
         this.crosshairScale = rounded;
         this.save();
      }
   }

   public float getCrosshairOpacity() {
      return this.crosshairOpacity;
   }

   public void setCrosshairOpacity(float opacity) {
      float rounded = Math.round(clampFloat(opacity, 0.25F, 1.0F, 0.95F) * 20.0F) / 20.0F;
      if (Math.abs(this.crosshairOpacity - rounded) > 1.0E-4F) {
         this.crosshairOpacity = rounded;
         this.save();
      }
   }

   public boolean isEmoteWheelieEnabled() {
      return this.emoteWheelieEnabled;
   }

   public void setEmoteWheelieEnabled(boolean enabled) {
      if (this.emoteWheelieEnabled != enabled) {
         this.emoteWheelieEnabled = enabled;
         this.save();
      }
   }

   public boolean isCustomKnifeEnabled() {
      return this.customKnifeEnabled;
   }

   public void setCustomKnifeEnabled(boolean enabled) {
      if (this.customKnifeEnabled != enabled) {
         this.customKnifeEnabled = enabled;
         this.save();
      }
   }

   public KnifeType getCustomKnifeType() {
      return KnifeType.fromId(this.customKnifeId);
   }

   public void setCustomKnifeType(KnifeType type) {
      KnifeType safe = type != null ? type : KnifeType.NOCTURNE_CRIMSON_FANG;
      if (!safe.getId().equals(this.customKnifeId)) {
         this.customKnifeId = safe.getId();
         this.save();
      }
   }

   public float getCustomKnifeScale() {
      return this.customKnifeScale;
   }

   public void setCustomKnifeScale(float scale) {
      float rounded = Math.round(clampFloat(scale, 0.5F, 1.8F, 1.0F) * 20.0F) / 20.0F;
      if (Math.abs(this.customKnifeScale - rounded) > 1.0E-4F) {
         this.customKnifeScale = rounded;
         this.save();
      }
   }

   public int getCustomKnifeInspectKey() {
      return this.customKnifeInspectKey > 0 ? this.customKnifeInspectKey : 71;
   }

   public void setCustomKnifeInspectKey(int keyCode) {
      if (keyCode > 0 && this.customKnifeInspectKey != keyCode) {
         this.customKnifeInspectKey = keyCode;
         this.save();
      }
   }

   public boolean isCustomKnifeSfxEnabled() {
      return this.customKnifeSfxEnabled;
   }

   public void setCustomKnifeSfxEnabled(boolean enabled) {
      if (this.customKnifeSfxEnabled != enabled) {
         this.customKnifeSfxEnabled = enabled;
         this.save();
      }
   }

   public boolean isCustomTitleScreenEnabled() {
      return this.customTitleScreenEnabled;
   }

   public void setCustomTitleScreenEnabled(boolean enabled) {
      if (this.customTitleScreenEnabled != enabled) {
         this.customTitleScreenEnabled = enabled;
         this.save();
      }
   }

   public TitleScreenBackground getTitleScreenBackground() {
      return TitleScreenBackground.fromId(this.titleScreenBackgroundId);
   }

   public void setTitleScreenBackground(TitleScreenBackground bg) {
      TitleScreenBackground safe = bg != null ? bg : TitleScreenBackground.OBSIDIAN_CRIMSON;
      if (!safe.getId().equals(this.titleScreenBackgroundId)) {
         this.titleScreenBackgroundId = safe.getId();
         this.save();
      }
   }

   public boolean isTitleScreenRainEnabled() {
      return this.titleScreenRainEnabled;
   }

   public void setTitleScreenRainEnabled(boolean enabled) {
      if (this.titleScreenRainEnabled != enabled) {
         this.titleScreenRainEnabled = enabled;
         this.save();
      }
   }

   public boolean isTitleScreenParallaxEnabled() {
      return this.titleScreenParallaxEnabled;
   }

   public void setTitleScreenParallaxEnabled(boolean enabled) {
      if (this.titleScreenParallaxEnabled != enabled) {
         this.titleScreenParallaxEnabled = enabled;
         this.save();
      }
   }

   public boolean isAuraEnabled() {
      return this.auraEnabled;
   }

   public void setAuraEnabled(boolean enabled) {
      if (this.auraEnabled != enabled) {
         this.auraEnabled = enabled;
         this.save();
      }
   }

   public AuraStyle getAuraStyle() {
      return AuraStyle.fromId(this.auraStyleId);
   }

   public void setAuraStyle(AuraStyle style) {
      AuraStyle safe = style != null ? style : AuraStyle.GLOWING_ORBS;
      if (!safe.getId().equals(this.auraStyleId)) {
         this.auraStyleId = safe.getId();
         this.save();
      }
   }

   public AuraTargetMode getAuraTargetMode() {
      return AuraTargetMode.fromId(this.auraTargetModeId);
   }

   public void setAuraTargetMode(AuraTargetMode mode) {
      AuraTargetMode safe = mode != null ? mode : AuraTargetMode.SELF;
      if (!safe.getId().equals(this.auraTargetModeId)) {
         this.auraTargetModeId = safe.getId();
         this.save();
      }
   }

   public boolean isAuraShowInFirstPerson() {
      return this.auraShowInFirstPerson;
   }

   public void setAuraShowInFirstPerson(boolean show) {
      if (this.auraShowInFirstPerson != show) {
         this.auraShowInFirstPerson = show;
         this.save();
      }
   }

   public AuraColor getAuraColor() {
      return AuraColor.fromId(this.auraColorId);
   }

   public void setAuraColor(AuraColor color) {
      AuraColor safe = color != null ? color : AuraColor.NEON_CYAN;
      if (!safe.getId().equals(this.auraColorId)) {
         this.auraColorId = safe.getId();
         this.save();
      }
   }

   public int getAuraCustomR() {
      return this.auraCustomR;
   }

   public void setAuraCustomR(int r) {
      int clamped = Math.max(0, Math.min(255, r));
      if (this.auraCustomR != clamped) {
         this.auraCustomR = clamped;
         this.save();
      }
   }

   public int getAuraCustomG() {
      return this.auraCustomG;
   }

   public void setAuraCustomG(int g) {
      int clamped = Math.max(0, Math.min(255, g));
      if (this.auraCustomG != clamped) {
         this.auraCustomG = clamped;
         this.save();
      }
   }

   public int getAuraCustomB() {
      return this.auraCustomB;
   }

   public void setAuraCustomB(int b) {
      int clamped = Math.max(0, Math.min(255, b));
      if (this.auraCustomB != clamped) {
         this.auraCustomB = clamped;
         this.save();
      }
   }

   public int getAuraOrbCount() {
      return this.auraOrbCount;
   }

   public void setAuraOrbCount(int count) {
      int clamped = Math.max(3, Math.min(12, count));
      if (this.auraOrbCount != clamped) {
         this.auraOrbCount = clamped;
         this.save();
      }
   }

   public float getAuraOrbitRadius() {
      return this.auraOrbitRadius;
   }

   public void setAuraOrbitRadius(float radius) {
      float clamped = clampFloat(radius, 0.55F, 1.8F, 0.95F);
      if (Float.compare(this.auraOrbitRadius, clamped) != 0) {
         this.auraOrbitRadius = clamped;
         this.save();
      }
   }

   public float getAuraOrbitSpeed() {
      return this.auraOrbitSpeed;
   }

   public void setAuraOrbitSpeed(float speed) {
      float clamped = clampFloat(speed, 0.3F, 3.0F, 1.1F);
      if (Float.compare(this.auraOrbitSpeed, clamped) != 0) {
         this.auraOrbitSpeed = clamped;
         this.save();
      }
   }

   public float getAuraOrbSize() {
      return this.auraOrbSize;
   }

   public void setAuraOrbSize(float size) {
      float clamped = clampFloat(size, 0.5F, 2.0F, 1.0F);
      if (Float.compare(this.auraOrbSize, clamped) != 0) {
         this.auraOrbSize = clamped;
         this.save();
      }
   }
}
