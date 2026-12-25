package dev.nocturne.client.mixin;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The parts of Minecraft's creation screen that Nocturne's one drives. */
@Mixin(CreateWorldScreen.class)
public interface CreateWorldScreenAccessor {
	@Invoker("onCreate")
	void nocturne$create();

	@Invoker("openExperimentsScreen")
	void nocturne$experiments(WorldDataConfiguration configuration);

	@Invoker("openDataPackSelectionScreen")
	void nocturne$dataPacks(WorldDataConfiguration configuration);
}
