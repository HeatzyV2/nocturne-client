package dev.nocturne.client.emote;

import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class EmoteSounds {
   public static final SoundEvent CHOPPER_START = of("emote.chopper_start");
   public static final SoundEvent CHOPPER_RUMBLE = of("emote.chopper_rumble");
   public static final SoundEvent WHEELCHAIR_OPEN = of("emote.wheelchair_open");
   public static final SoundEvent WHEELCHAIR_ROLL = of("emote.wheelchair_roll");
   public static final SoundEvent SCOOTER_ON = of("emote.scooter_on");
   public static final SoundEvent SCOOTER_HUM = of("emote.scooter_hum");
   public static final SoundEvent CASH_STACK = of("emote.cash_stack");
   public static final SoundEvent REVOLVER_LOAD = of("emote.revolver_load");
   public static final SoundEvent REVOLVER_SPIN = of("emote.revolver_spin");
   public static final SoundEvent REVOLVER_CLICK = of("emote.revolver_click");
   public static final SoundEvent REVOLVER_BANG = of("emote.revolver_bang");

   private EmoteSounds() {
   }

   private static SoundEvent of(String path) {
      return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", path));
   }
}
