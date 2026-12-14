package dev.nocturne.client.module.visual;

import dev.nocturne.client.core.Nocturne;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

/** Resource packs shipped inside the mod (resources/resourcepacks/), switched on by their module. */
final class BuiltinPacks {
	private final String[] names;

	BuiltinPacks(String... names) {
		this.names = names;
		var mod = FabricLoader.getInstance().getModContainer(Nocturne.MOD_ID).orElseThrow();
		for (String name : names) {
			ResourceManagerHelper.registerBuiltinResourcePack(id(name), mod, Component.literal("Nocturne " + name.replace('_', ' ')),
					ResourcePackActivationType.NORMAL);
		}
	}

	private static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath(Nocturne.MOD_ID, name);
	}

	/** Selects one of the packs (or none) and reloads resources only when the selection changed. */
	void select(String wanted) {
		Minecraft mc = Minecraft.getInstance();
		// Modules are all disabled on exit: the selection in options.txt must survive that.
		if (mc == null || mc.options == null || !mc.isRunning()) return;
		PackRepository repository = mc.getResourcePackRepository();
		boolean changed = false;
		for (String name : names) {
			String pack = id(name).toString();
			changed |= name.equals(wanted) ? repository.addPack(pack) : repository.removePack(pack);
		}
		if (changed) mc.options.updateResourcePacks(repository);
	}
}
