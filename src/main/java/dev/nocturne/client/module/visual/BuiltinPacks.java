package dev.nocturne.client.module.visual;

import dev.nocturne.client.core.Nocturne;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Resource packs shipped inside the mod (resources/resourcepacks/), switched on by their module. */
final class BuiltinPacks {
	/** What each module asked for since the last frame. */
	private static final Map<BuiltinPacks, Optional<String>> WANTED = new LinkedHashMap<>();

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

	/**
	 * Selects one of the packs (or none). Resources reload only when the selection really changed, and once for all the
	 * modules: a profile being applied switches them off and on again.
	 */
	void select(String wanted) {
		Minecraft mc = Minecraft.getInstance();
		// Modules are all disabled on exit: the selection in options.txt must survive that.
		if (mc == null || mc.options == null || !mc.isRunning()) return;
		if (WANTED.isEmpty()) mc.schedule(BuiltinPacks::apply);
		WANTED.put(this, Optional.ofNullable(wanted));
	}

	private static void apply() {
		Minecraft mc = Minecraft.getInstance();
		PackRepository repository = mc.getResourcePackRepository();
		boolean changed = false;
		for (var entry : WANTED.entrySet()) {
			for (String name : entry.getKey().names) {
				String pack = id(name).toString();
				changed |= name.equals(entry.getValue().orElse(null)) ? repository.addPack(pack) : repository.removePack(pack);
			}
		}
		WANTED.clear();
		if (changed && mc.isRunning()) mc.options.updateResourcePacks(repository);
	}
}
