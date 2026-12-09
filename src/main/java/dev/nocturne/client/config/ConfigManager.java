package dev.nocturne.client.config;

import com.google.gson.JsonObject;
import dev.nocturne.client.profile.ProfileManager;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Debounced persistence. Changes mark the configuration dirty; once nothing has changed for
 * {@link #SAVE_DELAY_MS} the state is serialised on the client thread and written on a background thread.
 * Nothing is ever written from the render loop.
 */
public final class ConfigManager {
	public static final long SAVE_DELAY_MS = 1500;

	private final ProfileManager profiles;
	private final Consumer<String> log;
	private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
		Thread thread = new Thread(r, "Nocturne-Config-IO");
		thread.setDaemon(true);
		return thread;
	});
	private long dirtySince = -1;
	private boolean autoSave = true;
	private int suspended;

	public ConfigManager(ProfileManager profiles, Consumer<String> log) {
		this.profiles = profiles;
		this.log = log;
	}

	public void setAutoSave(boolean autoSave) {
		this.autoSave = autoSave;
	}

	/** Suspends dirty tracking while a whole profile is being applied. */
	public void runSuspended(Runnable action) {
		suspended++;
		try {
			action.run();
		} finally {
			suspended--;
		}
	}

	public void markDirty() {
		if (suspended > 0) return;
		dirtySince = System.currentTimeMillis();
	}

	public boolean isDirty() {
		return dirtySince >= 0;
	}

	/** Called every client tick. */
	public void tick(long now) {
		if (!autoSave || dirtySince < 0 || now - dirtySince < SAVE_DELAY_MS) return;
		dirtySince = -1;
		final String name = profiles.active();
		final JsonObject snapshot = profiles.snapshot();
		io.execute(() -> {
			try {
				var result = profiles.write(name, snapshot);
				if (!result.success()) log.accept("Autosave failed for " + name);
			} catch (RuntimeException e) {
				log.accept("Autosave failed: " + e.getMessage());
			}
		});
	}

	/** Synchronous save on shutdown. */
	public void flush() {
		dirtySince = -1;
		try {
			profiles.saveActive();
		} finally {
			io.shutdown();
			try {
				if (!io.awaitTermination(2, TimeUnit.SECONDS)) io.shutdownNow();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	public static void ensureDirectory(java.nio.file.Path path) {
		try {
			java.nio.file.Files.createDirectories(path);
		} catch (IOException ignored) {
			// Reported later by the operation that needs it.
		}
	}
}
