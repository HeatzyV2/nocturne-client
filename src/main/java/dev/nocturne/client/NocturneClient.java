package dev.nocturne.client;

import dev.nocturne.client.core.NocturneBootstrap;
import net.fabricmc.api.ClientModInitializer;

/** Fabric client entrypoint. */
public final class NocturneClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		NocturneBootstrap.boot();
	}
}
