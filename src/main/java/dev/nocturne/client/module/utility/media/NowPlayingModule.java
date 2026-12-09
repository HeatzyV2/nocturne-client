package dev.nocturne.client.module.utility.media;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.hud.HudAnchor;
import dev.nocturne.client.hud.HudContext;
import dev.nocturne.client.hud.HudModule;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import dev.nocturne.client.ui.rendering.Render2D;
import dev.nocturne.client.ui.theme.Colors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.util.Locale;

/**
 * Spotify HUD: cover, title, artist and progress of the track playing in Spotify (or, if chosen, any player that
 * reports to Windows). Read-only: it never controls playback. See {@link NowPlayingService}.
 */
public final class NowPlayingModule extends HudModule {
	public enum Source { SPOTIFY, ANY_PLAYER }

	private static final Identifier ART = Identifier.fromNamespaceAndPath("nocturne", "dynamic/now_playing_art");
	private static final float ART_SIZE = 34, GAP = 7, TEXT_WIDTH = 118;

	private final EnumSetting<Source> source = settings.choice("source", Source.SPOTIFY);
	private final BoolSetting showArt = settings.bool("show_art", true);
	private final BoolSetting showProgress = settings.bool("show_progress", true);
	private final BoolSetting hideWhenPaused = settings.bool("hide_when_paused", false);

	private final NowPlayingService service = new NowPlayingService();
	private NowPlayingService.Track shown;
	private String artKey;
	private DynamicTexture texture;
	private boolean preview;
	private String title = "", artist = "";

	public NowPlayingModule() {
		super("now_playing", ModuleCategory.UTILITY, Icons.PLAY, false, HudAnchor.TOP_RIGHT, -4, 48);
	}

	@Override
	protected void onEnable() {
		service.start();
	}

	@Override
	protected void onDisable() {
		service.stop();
		shown = null;
	}

	@Override
	public void update(Minecraft mc) {
		preview = false;
		NowPlayingService.Track t = service.track();
		if (t != null && source.value() == Source.SPOTIFY && !t.app().toLowerCase(Locale.ROOT).contains("spotify")) t = null;
		if (t != null && hideWhenPaused.value() && !t.playing()) t = null;
		shown = t;
		if (t != null) {
			title = t.title().isEmpty() ? "-" : t.title();
			artist = t.artist();
		}
		uploadArt();
	}

	@Override
	public void preview() {
		preview = true;
		shown = new NowPlayingService.Track("Spotify.exe", "Midnight City", "Nocturne", "", true, 83_000, 241_000, 0);
		title = shown.title();
		artist = shown.artist();
	}

	/** Moves a newly decoded cover into a GPU texture. Render thread only. */
	private void uploadArt() {
		NowPlayingService.Art art = service.art();
		String key = art == null ? null : art.key();
		if (key == null ? artKey == null : key.equals(artKey)) return;
		artKey = key;
		if (art == null) return;
		NativeImage image = new NativeImage(art.width(), art.height(), false);
		for (int y = 0; y < art.height(); y++)
			for (int x = 0; x < art.width(); x++) image.setPixel(x, y, art.argb()[y * art.width() + x]);
		if (texture == null) {
			texture = new DynamicTexture(() -> "Nocturne now playing cover", image);
			Minecraft.getInstance().getTextureManager().register(ART, texture);
		} else {
			texture.setPixels(image);
			texture.upload();
		}
	}

	@Override
	public boolean hasContent(Minecraft mc) {
		return shown != null;
	}

	@Override
	public boolean realtime() {
		return true;
	}

	private boolean art() {
		return showArt.value() && (preview || (texture != null && artKey != null && service.art() != null));
	}

	@Override
	public float contentWidth(HudContext ctx) {
		return (showArt.value() ? ART_SIZE + GAP : 0) + TEXT_WIDTH;
	}

	@Override
	public float contentHeight(HudContext ctx) {
		return showArt.value() ? ART_SIZE : ctx.lineHeight() * 2 + (showProgress.value() ? 9 : 0);
	}

	@Override
	public void renderContent(GuiGraphics g, HudContext ctx, float x, float y, float width, float height) {
		NowPlayingService.Track t = shown;
		if (t == null) return;
		float tx = x;
		if (showArt.value()) {
			if (art()) {
				if (preview) Render2D.roundRect(g, x, y, ART_SIZE, ART_SIZE, 5, ctx.fade(Colors.mix(ctx.accentColor(), 0xFF000000, 0.35f)));
				else Render2D.image(g, ART, x, y, ART_SIZE, ART_SIZE, ctx.fade(0xFFFFFFFF));
			} else {
				Render2D.roundRect(g, x, y, ART_SIZE, ART_SIZE, 5, ctx.fade(0x33FFFFFF));
			}
			tx += ART_SIZE + GAP;
		}
		float textWidth = x + width - tx;
		float line = ctx.lineHeight();
		float top = y + (showProgress.value() ? 1 : (height - line * 2 + 4) / 2f);
		ctx.text(fit(ctx, title, textWidth - 10), tx, top, ctx.textColor());
		ctx.text(fit(ctx, artist, textWidth), tx, top + line, ctx.mutedColor());
		drawState(g, ctx, x + width - 6, top + ctx.capHeight() / 2f, t.playing());

		if (showProgress.value()) {
			long pos = preview ? t.positionMs() : t.positionNow();
			float barY = y + height - 3;
			float ratio = t.durationMs() > 0 ? Math.clamp(pos / (float) t.durationMs(), 0f, 1f) : 0f;
			Render2D.roundRect(g, tx, barY, textWidth, 2, 1, ctx.fade(0x33FFFFFF));
			Render2D.roundRect(g, tx, barY, Math.max(2, textWidth * ratio), 2, 1, ctx.accentColor());
			if (t.durationMs() > 0) {
				String time = format(pos) + " / " + format(t.durationMs());
				float tw = ctx.width(time);
				ctx.text(time, x + width - tw, barY - ctx.capHeight() - 4, ctx.mutedColor());
			}
		}
	}

	private static void drawState(GuiGraphics g, HudContext ctx, float cx, float cy, boolean playing) {
		int c = ctx.mutedColor();
		if (playing) {
			// three small equaliser bars
			long now = System.currentTimeMillis();
			for (int i = 0; i < 3; i++) {
				float h = 2 + 4 * (0.5f + 0.5f * (float) Math.sin(now / 160.0 + i * 1.9));
				Render2D.rect(g, cx - 4 + i * 2.6f, cy + 3 - h, 1.6f, h, ctx.accentColor());
			}
		} else {
			Render2D.rect(g, cx - 3.5f, cy - 3, 1.8f, 6, c);
			Render2D.rect(g, cx - 0.5f, cy - 3, 1.8f, 6, c);
		}
	}

	private static String fit(HudContext ctx, String s, float max) {
		if (ctx.width(s) <= max) return s;
		String dots = "…";
		int end = s.length();
		while (end > 0 && ctx.width(s.substring(0, end) + dots) > max) end--;
		return s.substring(0, end).stripTrailing() + dots;
	}

	private static String format(long ms) {
		long s = Math.max(0, ms / 1000);
		return (s / 60) + ":" + String.format(Locale.ROOT, "%02d", s % 60);
	}
}
