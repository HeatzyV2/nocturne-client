package dev.nocturne.client.module.utility;

import com.mojang.blaze3d.platform.NativeImage;
import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Screenshot browser: lists the game's screenshots folder (newest first), loads thumbnails off the client thread,
 * and opens files or the folder with the operating system. Textures are released when the browser closes.
 */
public final class ScreenshotsModule extends Module {
	public record Shot(Path path, String name, long modified, long size) {
	}

	public static final class Thumbnail {
		public final Identifier id;
		public final int width;
		public final int height;

		Thumbnail(Identifier id, int width, int height) {
			this.id = id;
			this.width = width;
			this.height = height;
		}
	}

	private static final long MAX_THUMBNAIL_SOURCE = 32L * 1024 * 1024;
	private final ExecutorService loader = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Nocturne-Screenshots");
		t.setDaemon(true);
		return t;
	});
	private final Map<Path, Thumbnail> thumbnails = new HashMap<>();
	private final Map<Path, Boolean> loading = new HashMap<>();
	private List<Shot> shots = List.of();
	private int counter;

	public ScreenshotsModule() {
		super("screenshots", ModuleCategory.UTILITY, Icons.CAMERA, false);
	}

	@Override
	public boolean isToggleable() {
		return false;
	}

	public Path directory() {
		return Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots");
	}

	/** Re-reads the folder (cheap: names and timestamps only). */
	public List<Shot> refresh() {
		List<Shot> list = new ArrayList<>();
		Path dir = directory();
		if (Files.isDirectory(dir)) {
			try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
				for (Path path : stream) {
					String name = path.getFileName().toString();
					if (!name.toLowerCase(Locale.ROOT).endsWith(".png") || !Files.isRegularFile(path)) continue;
					FileTime time = Files.getLastModifiedTime(path);
					list.add(new Shot(path, name, time.toMillis(), Files.size(path)));
				}
			} catch (IOException e) {
				Nocturne.LOG.warn("Cannot list screenshots: {}", e.getMessage());
			}
		}
		list.sort(Comparator.comparingLong(Shot::modified).reversed());
		shots = list;
		return shots;
	}

	public List<Shot> shots() {
		return shots;
	}

	/** Returns the thumbnail if ready, otherwise schedules loading and returns null. */
	public Thumbnail thumbnail(Shot shot) {
		Thumbnail ready = thumbnails.get(shot.path());
		if (ready != null || loading.containsKey(shot.path())) return ready;
		loading.put(shot.path(), Boolean.TRUE);
		loader.execute(() -> {
			if (shot.size() > MAX_THUMBNAIL_SOURCE) return;
			try (InputStream in = Files.newInputStream(shot.path())) {
				NativeImage image = NativeImage.read(in);
				Minecraft.getInstance().execute(() -> upload(shot.path(), image));
			} catch (IOException | RuntimeException e) {
				Nocturne.LOG.debug("Thumbnail failed for {}: {}", shot.name(), e.getMessage());
			}
		});
		return null;
	}

	private void upload(Path path, NativeImage image) {
		if (!loading.containsKey(path)) {
			image.close();
			return;
		}
		Identifier id = Identifier.fromNamespaceAndPath("nocturne", "screenshot/" + (counter++));
		DynamicTexture texture = new DynamicTexture(() -> "Nocturne screenshot " + path.getFileName(), image);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		thumbnails.put(path, new Thumbnail(id, image.getWidth(), image.getHeight()));
	}

	/** Frees every thumbnail texture (called when the browser is closed). */
	public void releaseThumbnails() {
		for (Thumbnail thumbnail : thumbnails.values()) Minecraft.getInstance().getTextureManager().release(thumbnail.id);
		thumbnails.clear();
		loading.clear();
	}

	public void openFolder() {
		try {
			Files.createDirectories(directory());
		} catch (IOException ignored) {
			// The OS will report a missing folder.
		}
		Util.getPlatform().openPath(directory());
	}

	public void open(Shot shot) {
		Util.getPlatform().openPath(shot.path());
	}
}
