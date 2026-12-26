package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.texture.SpriteLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;
import java.util.function.Consumer;

/** The smaller versions of the textures are made on every core. Minecraft makes a whole atlas on a single one. */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderMixin {
	// The task started by stitch(): it has no name in the mappings.
	@WrapOperation(method = "method_45840", at = @At(value = "INVOKE", target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V"), require = 0)
	private static void nocturne$everyCore(Collection<Object> sprites, Consumer<Object> shrink, Operation<Void> original) {
		// Runs on the pool of the current thread, the one that loads resources.
		sprites.parallelStream().forEach(shrink);
	}
}
