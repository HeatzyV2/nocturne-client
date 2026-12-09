package dev.nocturne.client.mixin;

import dev.nocturne.client.core.Nocturne;
import dev.nocturne.client.core.event.KeyInputEvent;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Observes key events for Nocturne keybinds. Never cancels: Minecraft handles every key as usual.
 *
 * <p>The event is posted once Minecraft has finished with the key. Posting it earlier would let a screen opened
 * by the bind receive the very same key press (and the ClickGUI key closes the ClickGUI). Whether a screen was
 * open is captured when the key arrives, so a key that closes a screen never also triggers a bind.</p>
 */
@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Unique
	private Object nocturne$screenAtPress;

	@Inject(method = "keyPress", at = @At("HEAD"))
	private void nocturne$beforeKey(long window, int action, KeyEvent event, CallbackInfo ci) {
		nocturne$screenAtPress = minecraft.screen;
	}

	@Inject(method = "keyPress", at = @At("RETURN"))
	private void nocturne$afterKey(long window, int action, KeyEvent event, CallbackInfo ci) {
		Nocturne nocturne = Nocturne.get();
		if (nocturne == null || window != minecraft.getWindow().handle()) return;
		nocturne.bus().post(new KeyInputEvent(event.key(), event.scancode(), action, event.modifiers(), nocturne$screenAtPress));
		nocturne$screenAtPress = null;
	}
}
