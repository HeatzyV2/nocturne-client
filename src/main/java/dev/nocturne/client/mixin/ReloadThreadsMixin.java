package dev.nocturne.client.mixin;

import dev.nocturne.client.core.ReloadThreads;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.concurrent.Executor;

/** Resources load on threads that do not stop working when one of them waits. */
@Mixin(ReloadableResourceManager.class)
public abstract class ReloadThreadsMixin {
	@ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private Executor nocturne$threads(Executor minecraft) {
		return ReloadThreads.POOL;
	}
}
