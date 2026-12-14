package dev.nocturne.client.update;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.Callable;

/**
 * Replaces the old Nocturne jar with the downloaded one after the game has exited. It runs in its own small JVM,
 * from a copy of this single class in the temp folder, because Windows keeps the game's jars locked while it runs.
 * Uses only java.* and no nested classes, so that one .class file runs without Minecraft or Fabric.
 */
public final class JarSwapper {
	private JarSwapper() {
	}

	/** Called from the game's shutdown hook: starts the helper JVM and returns at once. */
	static void launch(Path oldJar, Path part, Path target) {
		try {
			String resource = "/" + JarSwapper.class.getName().replace('.', '/') + ".class";
			Path classes = Files.createTempDirectory("nocturne-update");
			Path classFile = classes.resolve(JarSwapper.class.getName().replace('.', '/') + ".class");
			Files.createDirectories(classFile.getParent());
			try (InputStream in = JarSwapper.class.getResourceAsStream(resource)) {
				if (in == null) return;
				Files.copy(in, classFile);
			}
			String java = ProcessHandle.current().info().command()
					.orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
			new ProcessBuilder(java, "-cp", classes.toString(), JarSwapper.class.getName(),
					Long.toString(ProcessHandle.current().pid()), oldJar.toString(), part.toString(), target.toString())
					.redirectOutput(ProcessBuilder.Redirect.DISCARD)
					.redirectError(ProcessBuilder.Redirect.DISCARD)
					.start();
		} catch (IOException | RuntimeException ignored) {
			// The .part file stays; the next session downloads the update again.
		}
	}

	public static void main(String[] args) throws Exception {
		long pid = Long.parseLong(args[0]);
		Path oldJar = Path.of(args[1]), part = Path.of(args[2]), target = Path.of(args[3]);
		ProcessHandle.of(pid).ifPresent(game -> game.onExit().join());
		// Old jar first: if it cannot go, keep it and drop the download, never two Nocturne jars in mods/.
		if (!retry(() -> Files.deleteIfExists(oldJar))) {
			Files.deleteIfExists(part);
			return;
		}
		retry(() -> Files.move(part, target, StandardCopyOption.REPLACE_EXISTING));
	}

	/** Retries for up to 20 seconds while antivirus or the OS still holds the file. */
	private static boolean retry(Callable<?> step) throws InterruptedException {
		for (int i = 0; i < 80; i++) {
			try {
				step.call();
				return true;
			} catch (Exception e) {
				Thread.sleep(250);
			}
		}
		return false;
	}
}
