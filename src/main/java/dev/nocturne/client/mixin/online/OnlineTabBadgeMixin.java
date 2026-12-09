package dev.nocturne.client.mixin.online;

import dev.nocturne.client.online.NocturneOnline;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nocturne badge in the player list. Skipped when a Nocturne tag already put a moon there. */
@Mixin(PlayerTabOverlay.class)
public abstract class OnlineTabBadgeMixin {
	@Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
	private void nocturne$badgeTab(PlayerInfo entry, CallbackInfoReturnable<Component> cir) {
		if (entry == null || entry.getProfile() == null) return;
		Component badged = NocturneOnline.badge(entry.getProfile().id(), cir.getReturnValue());
		if (badged != null) cir.setReturnValue(badged);
	}
}
