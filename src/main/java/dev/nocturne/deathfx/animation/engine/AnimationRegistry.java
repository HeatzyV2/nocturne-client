package dev.nocturne.deathfx.animation.engine;

import dev.nocturne.deathfx.animation.impl.BlackHoleDeathAnimation;
import dev.nocturne.deathfx.animation.impl.ClassicDeathAnimation;
import dev.nocturne.deathfx.animation.impl.CollapseDeathAnimation;
import dev.nocturne.deathfx.animation.impl.CrucifixionDeathAnimation;
import dev.nocturne.deathfx.animation.impl.EvokerDeathAnimation;
import dev.nocturne.deathfx.animation.impl.GraveyardDeathAnimation;
import dev.nocturne.deathfx.animation.impl.GunshotDeathAnimation;
import dev.nocturne.deathfx.animation.impl.LastCigarDeathAnimation;
import dev.nocturne.deathfx.animation.impl.NoirExecutionDeathAnimation;
import dev.nocturne.deathfx.animation.impl.NetheriteSwordDeathAnimation;
import dev.nocturne.deathfx.animation.impl.RubyTreeDeathAnimation;
import dev.nocturne.deathfx.animation.impl.ThunderstormDeathAnimation;
import dev.nocturne.deathfx.config.DeathAnimationType;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AnimationRegistry {
   private static final Map<DeathAnimationType, DeathAnimation> BY_TYPE = new EnumMap<>(DeathAnimationType.class);
   private static final Map<String, DeathAnimation> BY_ID = new LinkedHashMap<>();

   private AnimationRegistry() {
   }

   public static void register(DeathAnimation animation) {
      if (animation != null) {
         BY_TYPE.put(animation.getType(), animation);
         BY_ID.put(animation.getId(), animation);
      }
   }

   public static DeathAnimation get(DeathAnimationType type) {
      DeathAnimation anim = BY_TYPE.get(type);
      return anim != null ? anim : BY_TYPE.get(DeathAnimationType.GUNSHOT);
   }

   public static DeathAnimation getById(String id) {
      DeathAnimation anim = BY_ID.get(id);
      return anim != null ? anim : BY_TYPE.get(DeathAnimationType.GUNSHOT);
   }

   public static Collection<DeathAnimation> getAll() {
      return Collections.unmodifiableCollection(BY_ID.values());
   }

   static {
      register(new ClassicDeathAnimation());
      register(new GunshotDeathAnimation());
      register(new CrucifixionDeathAnimation());
      register(new CollapseDeathAnimation());
      register(new NetheriteSwordDeathAnimation());
      register(new RubyTreeDeathAnimation());
      register(new BlackHoleDeathAnimation());
      register(new ThunderstormDeathAnimation());
      register(new EvokerDeathAnimation());
      register(new LastCigarDeathAnimation());
      register(new NoirExecutionDeathAnimation());
      register(new GraveyardDeathAnimation());
   }
}
