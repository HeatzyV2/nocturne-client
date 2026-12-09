package dev.nocturne.deathfx.audio;

import dev.nocturne.deathfx.config.DeathAnimationType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class DeathSoundController {
   private DeathSoundController() {
   }

   public static void playCues(DeathAnimationType type, float prevElapsed, float currElapsed, ClientLevel world, double x, double y, double z) {
      if (type != null && world != null && !(currElapsed <= prevElapsed)) {
         dispatchCues(
            type, prevElapsed, currElapsed, (sound, volume, pitch) -> world.playLocalSound(x, y + 0.9, z, sound, SoundSource.PLAYERS, volume, pitch, false)
         );
      }
   }

   public static void playPreviewCues(DeathAnimationType type, float prevElapsed, float currElapsed) {
      if (type != null && !(currElapsed <= prevElapsed)) {
         Minecraft client = Minecraft.getInstance();
         if (client != null && client.getSoundManager() != null) {
            SoundManager soundManager = client.getSoundManager();
            dispatchCues(type, prevElapsed, currElapsed, (sound, volume, pitch) -> soundManager.play(SimpleSoundInstance.forUI(sound, pitch, volume * 0.65F)));
         }
      }
   }

   private static void dispatchCues(DeathAnimationType type, float prev, float curr, DeathSoundController.SoundSink sink) {
      switch (type) {
         case GUNSHOT:
            if (crossed(prev, curr, 0.18F)) {
               sink.play(SoundEvents.CROSSBOW_HIT, 0.32F, 1.55F);
            }

            if (crossed(prev, curr, 0.67F)) {
               sink.play(SoundEvents.FIREWORK_ROCKET_BLAST, 0.95F, 1.42F);
               sink.play(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.55F, 1.85F);
               sink.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.78F, 0.92F);
            }

            if (crossed(prev, curr, 1.08F)) {
               sink.play(SoundEvents.ANVIL_HIT, 0.34F, 1.85F);
            }

            if (crossed(prev, curr, 1.62F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.85F, 0.8F);
               sink.play(SoundEvents.ROOTED_DIRT_BREAK, 0.35F, 0.78F);
            }
            break;
         case CRUCIFIXION:
            if (crossed(prev, curr, 0.05F)) {
               sink.play(SoundEvents.WOOD_PLACE, 0.62F, 0.74F);
            }

            if (crossed(prev, curr, 0.22F)) {
               sink.play(SoundEvents.RESPAWN_ANCHOR_AMBIENT, 0.5F, 0.92F);
            }

            if (crossed(prev, curr, 0.95F)) {
               sink.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.62F, 0.78F);
            }

            if (crossed(prev, curr, 2.05F)) {
               sink.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.48F, 0.68F);
            }

            if (crossed(prev, curr, 2.58F)) {
               sink.play(SoundEvents.ENDERMAN_TELEPORT, 0.38F, 0.78F);
            }
            break;
         case COLLAPSE:
            if (crossed(prev, curr, 0.3F)) {
               sink.play(SoundEvents.ARMOR_STAND_HIT, 0.48F, 0.85F);
            }

            if (crossed(prev, curr, 1.18F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.95F, 0.72F);
               sink.play(SoundEvents.WOOD_FALL, 0.42F, 0.68F);
            }
            break;
         case NETHERITE_SWORD:
            if (crossed(prev, curr, 0.32F)) {
               sink.play(SoundEvents.ARMOR_STAND_HIT, 0.45F, 0.85F);
            }

            if (crossed(prev, curr, 0.66F)) {
               sink.play(SoundEvents.PLAYER_ATTACK_SWEEP, 0.85F, 0.62F);
            }

            if (crossed(prev, curr, 0.94F)) {
               sink.play(SoundEvents.TRIDENT_HIT, 0.95F, 0.7F);
               sink.play(SoundEvents.ANVIL_LAND, 0.55F, 0.85F);
               sink.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.8F, 0.75F);
            }

            if (crossed(prev, curr, 2.18F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.85F, 0.76F);
            }
            break;
         case RUBY_TREE:
            if (crossed(prev, curr, 0.03F)) {
               sink.play(SoundEvents.ROOTED_DIRT_BREAK, 1.0F, 0.65F);
               sink.play(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.85F, 0.7F);
               sink.play(SoundEvents.CHERRY_WOOD_BREAK, 0.75F, 0.6F);
            }

            if (crossed(prev, curr, 0.28F)) {
               sink.play(SoundEvents.CHERRY_WOOD_BREAK, 0.95F, 0.75F);
               sink.play(SoundEvents.BEACON_ACTIVATE, 0.75F, 1.25F);
               sink.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9F, 0.85F);
            }

            if (crossed(prev, curr, 0.72F)) {
               sink.play(SoundEvents.AMETHYST_CLUSTER_PLACE, 0.95F, 1.1F);
               sink.play(SoundEvents.CHERRY_LEAVES_PLACE, 0.85F, 0.85F);
               sink.play(SoundEvents.BEACON_POWER_SELECT, 0.7F, 1.4F);
            }

            if (crossed(prev, curr, 1.25F)) {
               sink.play(SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.75F);
               sink.play(SoundEvents.TRIDENT_THUNDER.value(), 0.8F, 0.85F);
               sink.play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.05F);
               sink.play(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.75F, 1.3F);
            }

            if (crossed(prev, curr, 2.45F)) {
               sink.play(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.6F, 1.15F);
               sink.play(SoundEvents.BEACON_DEACTIVATE, 0.5F, 0.9F);
            }
            break;
         case BLACK_HOLE:
            if (crossed(prev, curr, 0.03F)) {
               sink.play(SoundEvents.WARDEN_SONIC_CHARGE, 0.78F, 0.78F);
            }

            if (crossed(prev, curr, 0.3F)) {
               sink.play(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.78F, 0.68F);
            }

            if (crossed(prev, curr, 0.96F)) {
               sink.play(SoundEvents.ENDERMAN_TELEPORT, 0.92F, 0.62F);
               sink.play(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.62F, 0.65F);
            }

            if (crossed(prev, curr, 2.05F)) {
               sink.play(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 0.62F, 1.38F);
               sink.play(SoundEvents.WARDEN_SONIC_BOOM, 0.45F, 1.35F);
            }
            break;
         case THUNDERSTORM:
            if (crossed(prev, curr, 0.04F)) {
               sink.play(SoundEvents.RESPAWN_ANCHOR_AMBIENT, 0.4F, 1.3F);
            }

            if (crossed(prev, curr, 0.36F)) {
               sink.play(SoundEvents.LIGHTNING_BOLT_IMPACT, 1.0F, 0.98F);
               sink.play(SoundEvents.LIGHTNING_BOLT_THUNDER, 1.0F, 0.95F);
            }

            if (crossed(prev, curr, 0.74F)) {
               sink.play(SoundEvents.LIGHTNING_BOLT_THUNDER, 0.52F, 0.82F);
            }
            break;
         case REAPER:
            if (crossed(prev, curr, 0.04F)) {
               sink.play(SoundEvents.WITHER_AMBIENT, 0.46F, 0.72F);
               sink.play(SoundEvents.SOUL_SAND_BREAK, 0.68F, 0.65F);
            }

            if (crossed(prev, curr, 0.56F)) {
               sink.play(SoundEvents.PLAYER_ATTACK_SWEEP, 0.92F, 0.55F);
               sink.play(SoundEvents.TRIDENT_HIT, 0.85F, 0.68F);
            }

            if (crossed(prev, curr, 0.64F)) {
               sink.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.88F, 0.72F);
               sink.play(SoundEvents.WITHER_HURT, 0.44F, 0.76F);
            }

            if (crossed(prev, curr, 1.48F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.9F, 0.75F);
            }
            break;
         case EVOKER:
            if (crossed(prev, curr, 0.04F)) {
               sink.play(SoundEvents.EVOKER_PREPARE_SUMMON, 0.85F, 0.85F);
               sink.play(SoundEvents.BOOK_PAGE_TURN, 0.75F, 1.1F);
            }

            if (crossed(prev, curr, 0.38F)) {
               sink.play(SoundEvents.ENCHANTMENT_TABLE_USE, 0.9F, 0.95F);
               sink.play(SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.7F, 1.45F);
               sink.play(SoundEvents.EVOKER_PREPARE_ATTACK, 0.8F, 1.0F);
            }

            if (crossed(prev, curr, 0.85F)) {
               sink.play(SoundEvents.ILLUSIONER_CAST_SPELL, 0.85F, 1.15F);
               sink.play(SoundEvents.PORTAL_AMBIENT, 0.6F, 1.35F);
            }

            if (crossed(prev, curr, 1.3F)) {
               sink.play(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 0.95F);
               sink.play(SoundEvents.EVOKER_FANGS_ATTACK, 0.95F, 1.05F);
               sink.play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.85F, 1.35F);
            }

            if (crossed(prev, curr, 1.85F)) {
               sink.play(SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.75F, 0.75F);
               sink.play(SoundEvents.BEACON_DEACTIVATE, 0.5F, 1.2F);
            }
            break;
         case LAST_CIGAR:
            if (crossed(prev, curr, 0.25F)) {
               sink.play(SoundEvents.FLINTANDSTEEL_USE, 0.6F, 1.15F);
            }

            if (crossed(prev, curr, 0.78F)) {
               sink.play(SoundEvents.CAMPFIRE_CRACKLE, 0.65F, 1.2F);
            }

            if (crossed(prev, curr, 1.12F)) {
               sink.play(SoundEvents.BREEZE_IDLE_AIR, 0.45F, 0.75F);
               sink.play(SoundEvents.FIRE_EXTINGUISH, 0.25F, 1.5F);
            }

            if (crossed(prev, curr, 2.58F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.9F, 0.74F);
            }
            break;
         case NOIR_EXECUTION:
            if (crossed(prev, curr, 0.16F)) {
               sink.play(SoundEvents.CROSSBOW_LOADING_END.value(), 0.42F, 1.35F);
            }

            if (crossed(prev, curr, 1.22F)) {
               sink.play(SoundEvents.FIREWORK_ROCKET_BLAST, 0.98F, 1.35F);
               sink.play(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.62F, 1.75F);
               sink.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.85F, 0.88F);
            }

            if (crossed(prev, curr, 1.48F)) {
               sink.play(SoundEvents.ANVIL_HIT, 0.3F, 1.9F);
            }

            if (crossed(prev, curr, 1.78F)) {
               sink.play(SoundEvents.ARMOR_STAND_FALL, 0.95F, 0.72F);
               sink.play(SoundEvents.ROOTED_DIRT_BREAK, 0.4F, 0.75F);
            }
            break;
         case GRAVEYARD:
            if (crossed(prev, curr, 0.04F)) {
               sink.play(SoundEvents.GRAVEL_BREAK, 0.95F, 0.65F);
               sink.play(SoundEvents.STONE_PLACE, 0.9F, 0.6F);
            }

            if (crossed(prev, curr, 0.5F)) {
               sink.play(SoundEvents.WARDEN_EMERGE, 0.48F, 1.1F);
               sink.play(SoundEvents.SOUL_SAND_BREAK, 0.85F, 0.72F);
            }

            if (crossed(prev, curr, 0.95F)) {
               sink.play(SoundEvents.ZOMBIE_AMBIENT, 0.85F, 0.82F);
               sink.play(SoundEvents.SKELETON_AMBIENT, 0.72F, 0.88F);
            }

            if (crossed(prev, curr, 1.65F)) {
               sink.play(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.5F, 0.75F);
               sink.play(SoundEvents.PLAYER_ATTACK_CRIT, 0.72F, 0.7F);
            }

            if (crossed(prev, curr, 2.25F)) {
               sink.play(SoundEvents.WARDEN_DIG, 0.6F, 1.05F);
               sink.play(SoundEvents.SOUL_SAND_BREAK, 0.85F, 0.65F);
            }

            if (crossed(prev, curr, 3.0F)) {
               sink.play(SoundEvents.PHANTOM_AMBIENT, 0.45F, 0.68F);
               sink.play(SoundEvents.STONE_BREAK, 0.65F, 0.65F);
            }
         case CLASSIC:
      }
   }

   private static boolean crossed(float prev, float curr, float triggerTime) {
      return prev < triggerTime && curr >= triggerTime;
   }

   @FunctionalInterface
   private interface SoundSink {
      void play(SoundEvent var1, float var2, float var3);
   }
}
