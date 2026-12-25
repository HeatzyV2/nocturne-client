package dev.nocturne.client.module.utility;

import dev.nocturne.client.core.event.TickEvent;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.screen.ClickGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.Locale;

/** Music while the Nocturne menu is open; it fades in and out with the menu. */
public final class MenuMusicModule extends Module {
	public enum MenuTrack { INDIGO, VELOURS, CRISTAL, NEON, COSMOS }

	private final EnumSetting<MenuTrack> track = settings.choice("track", MenuTrack.INDIGO);
	private final NumberSetting volume = settings.number("volume", 35, 5, 100, 5).unit(" %");
	private Music current;

	public MenuMusicModule() {
		super("menu_music", ModuleCategory.UTILITY, Icons.PLAY, false);
	}

	@Override
	protected void onEnable() {
		on(TickEvent.class, e -> {
			if (!menuOpen() || current != null && !current.isStopped() && current.track == track.value()) return;
			current = new Music(track.value());
			e.client.getSoundManager().play(current);
		});
	}

	private boolean menuOpen() {
		return isEnabled() && Minecraft.getInstance().screen instanceof ClickGuiScreen;
	}

	private final class Music extends AbstractTickableSoundInstance {
		final MenuTrack track;

		Music(MenuTrack track) {
			super(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("nocturne", "menu." + track.name().toLowerCase(Locale.ROOT))),
					SoundSource.MASTER, SoundInstance.createUnseededRandom());
			this.track = track;
			this.volume = 0.01f;
			this.looping = true;
			this.relative = true;
			this.attenuation = SoundInstance.Attenuation.NONE;
		}

		@Override
		public void tick() {
			boolean wanted = current == this && track == MenuMusicModule.this.track.value() && menuOpen();
			float target = wanted ? MenuMusicModule.this.volume.floatValue() / 100 : 0;
			volume += (target - volume) * (wanted ? 0.05f : 0.12f);
			if (!wanted && volume < 0.004f) stop();
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}
	}
}
