package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.module.visual.CustomTimeModule;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ClientLevel.class)
public abstract class VisualTimeMixin {
	/** Local only: the server's time is replaced as it arrives, and returns with the next packet once disabled. */
	@ModifyVariable(method = "setTimeFromServer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private long nocturne$time(long dayTime) {
		return nocturne$on() ? CustomTimeModule.ticks(Hooks.customTime.hour.intValue()) : dayTime;
	}

	@ModifyVariable(method = "setTimeFromServer", at = @At("HEAD"), argsOnly = true)
	private boolean nocturne$freeze(boolean ticking) {
		return !nocturne$on() && ticking;
	}

	@Unique
	private static boolean nocturne$on() {
		return Hooks.customTime != null && Hooks.customTime.isEnabled();
	}
}
