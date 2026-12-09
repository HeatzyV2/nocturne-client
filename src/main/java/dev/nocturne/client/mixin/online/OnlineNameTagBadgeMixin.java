package dev.nocturne.client.mixin.online;

import dev.nocturne.client.online.NocturneOnline;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nocturne badge: a moon before the name tag of players who play with Nocturne. */
@Mixin(EntityRenderer.class)
public abstract class OnlineNameTagBadgeMixin {
	@Inject(method = "getNameTag", at = @At("RETURN"), cancellable = true)
	private void nocturne$badgeNameTag(Entity entity, CallbackInfoReturnable<Component> cir) {
		if (entity instanceof AbstractClientPlayer player) {
			Component badged = NocturneOnline.badge(player.getUUID(), cir.getReturnValue());
			if (badged != null) cir.setReturnValue(badged);
		}
	}
}
