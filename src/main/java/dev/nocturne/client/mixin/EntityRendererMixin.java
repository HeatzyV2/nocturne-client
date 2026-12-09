package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;

import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Custom Nametags: the maximum distance at which names are shown (vanilla: 64 blocks). Entities beyond the
 * server's tracking range are not known to the client at all, so a larger value can never reveal hidden players.
 */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@ModifyConstant(method = "extractRenderState", constant = @Constant(doubleValue = 4096.0))
	private double nocturne$nameDistance(double vanilla) {
		return Hooks.nametags == null ? vanilla : Hooks.nametags.maxDistanceSq(vanilla);
	}
}
