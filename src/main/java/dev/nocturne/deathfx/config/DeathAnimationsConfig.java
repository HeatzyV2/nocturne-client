package dev.nocturne.deathfx.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DeathAnimationsConfig {
   private static final Logger LOGGER = LoggerFactory.getLogger("NocturneDeathFx");
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final String FILE_NAME = "moon-noir-death-animations.json";
   public static final float MIN_SPEED = 0.25F;
   public static final float MAX_SPEED = 2.5F;
   private static final List<DeathAnimationType> RANDOM_POOL = List.of(
      DeathAnimationType.GUNSHOT,
      DeathAnimationType.CRUCIFIXION,
      DeathAnimationType.COLLAPSE,
      DeathAnimationType.NETHERITE_SWORD,
      DeathAnimationType.RUBY_TREE,
      DeathAnimationType.BLACK_HOLE,
      DeathAnimationType.THUNDERSTORM,
      DeathAnimationType.EVOKER,
      DeathAnimationType.LAST_CIGAR,
      DeathAnimationType.NOIR_EXECUTION,
      DeathAnimationType.GRAVEYARD
   );
   private static DeathAnimationsConfig instance;
   private boolean enabled = true;
   private String selectedAnimationId = DeathAnimationType.GUNSHOT.getId();
   private boolean randomAnimation = false;
   private float animationSpeed = 1.0F;
   private int menuKeyCode = 75;
   private transient Path configPath;

   public static synchronized DeathAnimationsConfig getInstance() {
      if (instance == null) {
         Path path = FabricLoader.getInstance().getConfigDir().resolve("moon-noir-death-animations.json");
         instance = loadOrCreate(path);
      }

      return instance;
   }

   public static DeathAnimationsConfig loadOrCreate(Path path) {
      DeathAnimationsConfig loaded = null;
      if (Files.exists(path)) {
         try {
            String json = Files.readString(path, StandardCharsets.UTF_8);
            loaded = (DeathAnimationsConfig)GSON.fromJson(json, DeathAnimationsConfig.class);
         } catch (IOException | JsonSyntaxException e) {
            LOGGER.warn("Failed to read Death Animations config, restoring defaults", e);
         }
      }

      if (loaded == null) {
         loaded = new DeathAnimationsConfig();
      }

      loaded.configPath = path;
      loaded.sanitize();
      loaded.save();
      return loaded;
   }

   private void sanitize() {
      DeathAnimationType resolved = DeathAnimationType.fromId(this.selectedAnimationId);
      if (resolved == DeathAnimationType.REAPER) {
         resolved = DeathAnimationType.GUNSHOT;
      }

      this.selectedAnimationId = resolved.getId();
      if (!Float.isFinite(this.animationSpeed)) {
         this.animationSpeed = 1.0F;
      }

      this.animationSpeed = Math.max(0.25F, Math.min(2.5F, this.animationSpeed));
      if (this.menuKeyCode <= 0) {
         this.menuKeyCode = 75;
      }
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
            LOGGER.warn("Failed to save Death Animations config", e);
         }
      }
   }

   public boolean isEnabled() {
      return this.enabled;
   }

   public void setEnabled(boolean enabled) {
      if (this.enabled != enabled) {
         this.enabled = enabled;
         this.save();
      }
   }

   public DeathAnimationType getSelectedAnimation() {
      return DeathAnimationType.fromId(this.selectedAnimationId);
   }

   public void setSelectedAnimation(DeathAnimationType type) {
      DeathAnimationType safe = type != null && type != DeathAnimationType.REAPER ? type : DeathAnimationType.GUNSHOT;
      if (!safe.getId().equals(this.selectedAnimationId)) {
         this.selectedAnimationId = safe.getId();
         this.save();
      }
   }

   public void nextAnimation() {
      this.setSelectedAnimation(this.getSelectedAnimation().next());
   }

   public void previousAnimation() {
      this.setSelectedAnimation(this.getSelectedAnimation().previous());
   }

   public boolean isRandomAnimation() {
      return this.randomAnimation;
   }

   public void setRandomAnimation(boolean randomAnimation) {
      if (this.randomAnimation != randomAnimation) {
         this.randomAnimation = randomAnimation;
         this.save();
      }
   }

   public float getAnimationSpeed() {
      return this.animationSpeed;
   }

   public void setAnimationSpeed(float speed) {
      float clamped = Math.max(0.25F, Math.min(2.5F, Float.isFinite(speed) ? speed : 1.0F));
      float rounded = Math.round(clamped * 20.0F) / 20.0F;
      if (Math.abs(this.animationSpeed - rounded) > 1.0E-4F) {
         this.animationSpeed = rounded;
         this.save();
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

   public DeathAnimationType resolveAnimationToPlay(Random random) {
      return !this.randomAnimation ? this.getSelectedAnimation() : RANDOM_POOL.get(random.nextInt(RANDOM_POOL.size()));
   }
}
