package dev.nocturne.client.emote.dance;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.resources.sounds.SoundInstance;

final class DanceSound extends AbstractTickableSoundInstance {
   DanceSound(SoundEvent event, float volume) {
      super(event, SoundSource.MASTER, SoundInstance.createUnseededRandom());
      this.volume = volume;
      this.pitch = 1.0F;
      this.relative = true;
      this.attenuation = SoundInstance.Attenuation.NONE;
      this.looping = false;
   }

   void cancel() {
      this.stop();
   }

   public boolean canPlaySound() {
      return !this.isStopped();
   }

   public void tick() {
   }
}
