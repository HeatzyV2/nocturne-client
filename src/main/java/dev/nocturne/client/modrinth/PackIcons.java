package dev.nocturne.client.modrinth;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Pack icons from Modrinth's CDN, decoded off-thread (PNG, JPEG, GIF), scaled to 64×64 and registered as textures.
 * Icons in formats Java cannot read (WebP) simply keep the placeholder.
 */
public final class PackIcons {
	private static final int SIZE = 64;
	private static final Object FAILED = new Object();
	private static final Object LOADING = new Object();
	private static final Map<String, Object> ICONS = new HashMap<>();
	private static int counter;

	private PackIcons() {
	}

	/** The icon texture, or null while it loads (or when it cannot be shown). Render thread only. */
	public static Identifier get(String url) {
		if (url == null || url.isBlank()) return null;
		Object state = ICONS.get(url);
		if (state instanceof Identifier id) return id;
		if (state != null) return null;
		ICONS.put(url, LOADING);
		ModrinthPacks.get().bytes(url).thenApply(PackIcons::decode).whenComplete((pixels, error) ->
				Minecraft.getInstance().execute(() -> {
					if (!ICONS.containsKey(url)) return; // released meanwhile
					if (error != null || pixels == null) {
						ICONS.put(url, FAILED);
						return;
					}
					NativeImage image = new NativeImage(SIZE, SIZE, true);
					for (int y = 0; y < SIZE; y++) {
						for (int x = 0; x < SIZE; x++) image.setPixel(x, y, pixels[y * SIZE + x]);
					}
					Identifier id = Identifier.fromNamespaceAndPath("nocturne", "modrinth/icon_" + (counter++));
					Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
					ICONS.put(url, id);
				}));
		return null;
	}

	/** ARGB pixels of the icon scaled to the cache size, or null when the format is unsupported. */
	private static int[] decode(byte[] data) {
		try {
			BufferedImage source = ImageIO.read(new ByteArrayInputStream(data));
			if (source == null) return null;
			BufferedImage scaled = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
			Graphics2D g = scaled.createGraphics();
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			g.drawImage(source, 0, 0, SIZE, SIZE, null);
			g.dispose();
			return scaled.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
		} catch (Throwable t) {
			return null;
		}
	}

	/** Frees every icon texture (the page was closed). Render thread only. */
	public static void releaseAll() {
		for (Object state : ICONS.values()) {
			if (state instanceof Identifier id) Minecraft.getInstance().getTextureManager().release(id);
		}
		ICONS.clear();
	}
}
