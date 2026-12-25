package dev.nocturne.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.nocturne.client.module.Hooks;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Hitboxes: the colour of the box, and another one while the entity is hurt. */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class HitboxColorMixin {
	@ModifyVariable(method = "showHitboxes", at = @At("STORE"), ordinal = 0)
	private int nocturne$color(int vanilla, @Local(argsOnly = true) Entity entity) {
		return Hooks.hitboxes == null ? vanilla : Hooks.hitboxes.colorFor(entity, vanilla);
	}
}
