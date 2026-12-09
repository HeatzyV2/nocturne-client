package dev.nocturne.client.core;

import net.fabricmc.loader.api.FabricLoader;

/** Creates and installs the client. Kept separate so the entrypoint stays trivial. */
public final class NocturneBootstrap {
	private NocturneBootstrap() {
	}

	public static void boot() {
		String version = FabricLoader.getInstance().getModContainer(Nocturne.MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
		Nocturne nocturne = new Nocturne(version);
		Nocturne.install(nocturne);
		nocturne.initialize();
		VanillaHudOverrides.install(nocturne);
		ClientLifecycle.register(nocturne);
		Nocturne.LOG.info("Nocturne {} initialised with {} modules", version, nocturne.modules().all().size());
	}
}
