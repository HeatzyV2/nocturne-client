package dev.nocturne.client.module.ported;

import dev.nocturne.client.config.NocturneClientConfig;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.spotify.LyricsAnimationStyle;
import dev.nocturne.client.spotify.LyricsColorPreset;
import dev.nocturne.client.spotify.LyricsFontStyle;
import dev.nocturne.client.spotify.SpotifyHudPosition;
import dev.nocturne.client.spotify.WorldLyricsRenderer;

/** Spotify card with synced lyrics, and the lyrics floating in 3D around the player (ported from Nocturne 1.1). */
public final class SpotifyHudModule extends Module {
	private final BoolSetting card = settings.bool("card", true);
	private final EnumSetting<SpotifyHudPosition> position = settings.choice("position", SpotifyHudPosition.BOTTOM_RIGHT);
	private final NumberSetting scale = settings.number("scale", 1.0, 0.4, 1.5, 0.05);
	private final BoolSetting progress = settings.bool("progress", true);
	private final BoolSetting cardLyrics = settings.bool("card_lyrics", true);
	private final BoolSetting worldLyrics = settings.bool("world_lyrics", true);
	private final EnumSetting<LyricsColorPreset> lyricsColor = settings.choice("lyrics_color", LyricsColorPreset.PURE_WHITE);
	private final EnumSetting<LyricsAnimationStyle> lyricsAnimation = settings.choice("lyrics_animation", LyricsAnimationStyle.SLIDE_UP);
	private final EnumSetting<LyricsFontStyle> lyricsFont = settings.choice("lyrics_font", LyricsFontStyle.MONTSERRAT);
	private final NumberSetting lyricsScale = settings.number("lyrics_scale", 1.0, 0.6, 1.8, 0.05);
	private final BoolSetting glow = settings.bool("glow", true);
	private final BoolSetting uppercase = settings.bool("uppercase", false);
	private final BoolSetting follow = settings.bool("follow_player", true);

	public SpotifyHudModule() {
		super("spotify_hud", ModuleCategory.UTILITY, Icons.PLAY, false);
		position.visibleWhen(card::value);
		scale.visibleWhen(card::value);
		progress.visibleWhen(card::value);
		cardLyrics.visibleWhen(card::value);
		for (var s : new dev.nocturne.client.module.setting.Setting<?>[]{lyricsColor, lyricsAnimation, lyricsFont, lyricsScale, glow, uppercase, follow}) {
			s.visibleWhen(worldLyrics::value);
		}
		PortedSync.bind(this, () -> {
			NocturneClientConfig c = NocturneClientConfig.getInstance();
			c.setSpotifyHudEnabled(isEnabled());
			c.setSpotifyShowHudCard(card.value());
			if (c.getSpotifyHudPosition() != position.value()) c.setSpotifyHudPosition(position.value());
			c.setSpotifyHudScale(scale.floatValue());
			c.setSpotifyShowProgressBar(progress.value());
			c.setSpotifyHudLyrics(cardLyrics.value());
			c.setSpotifyWorldLyricsEnabled(worldLyrics.value());
			c.setSpotifyLyricsColor(lyricsColor.value());
			c.setSpotifyLyricsAnimation(lyricsAnimation.value());
			c.setSpotifyLyricsFont(lyricsFont.value());
			c.setSpotifyLyricsScale(lyricsScale.floatValue());
			c.setSpotifyLyricsGlow(glow.value());
			c.setSpotifyLyricsUppercase(uppercase.value());
			c.setSpotifyLyricsFollowPlayer(follow.value());
			if (!isEnabled() || !worldLyrics.value()) WorldLyricsRenderer.getInstance().clear();
		});
	}
}
