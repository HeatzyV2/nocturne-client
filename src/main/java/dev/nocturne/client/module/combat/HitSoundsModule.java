package dev.nocturne.client.module.combat;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;

/** A sound only you hear when one of your hits lands, and another when your target dies. */
public final class HitSoundsModule extends Module {
	public enum Sound {
		PING, BELL, HAT, CHIME, ORB, CRIT;

		SoundEvent event() {
			return switch (this) {
				case PING -> SoundEvents.NOTE_BLOCK_PLING.value();
				case BELL -> SoundEvents.NOTE_BLOCK_BELL.value();
				case HAT -> SoundEvents.NOTE_BLOCK_HAT.value();
				case CHIME -> SoundEvents.AMETHYST_BLOCK_CHIME;
				case ORB -> SoundEvents.EXPERIENCE_ORB_PICKUP;
				case CRIT -> SoundEvents.PLAYER_ATTACK_CRIT;
			};
		}
	}

	private final EnumSetting<Sound> sound = settings.choice("sound", Sound.PING);
	private final NumberSetting volume = settings.number("volume", 0.7, 0.1, 1, 0.05);
	private final NumberSetting pitch = settings.number("pitch", 1.4, 0.5, 2, 0.05);
	private final BoolSetting killSound = settings.bool("kill_sound", true);

	private int seenHits;
	private int killTarget = -1;

	public HitSoundsModule() {
		super("hit_sounds", ModuleCategory.COMBAT, Icons.ZAP, false);
	}

	@Override
	protected void onEnable() {
		seenHits = CombatTracker.get().confirmedHits();
		on(TickEvent.class, e -> tick(e.client));
	}

	private void tick(Minecraft mc) {
		if (mc == null || mc.player == null) return;
		CombatTracker t = CombatTracker.get();
		if (t.confirmedHits() != seenHits) {
			seenHits = t.confirmedHits();
			play(mc, sound.value().event(), pitch.floatValue());
			LivingEntity target = t.target(mc);
			killTarget = target == null ? -1 : target.getId();
		}
		if (killSound.value() && killTarget >= 0) {
			LivingEntity target = t.target(mc);
			if (target == null || target.getId() != killTarget) {
				killTarget = -1;
			} else if (target.isDeadOrDying()) {
				killTarget = -1;
				play(mc, SoundEvents.PLAYER_LEVELUP, 1.2f);
			}
		}
	}

	private void play(Minecraft mc, SoundEvent event, float p) {
		mc.getSoundManager().play(SimpleSoundInstance.forUI(event, p, volume.floatValue()));
	}
}
