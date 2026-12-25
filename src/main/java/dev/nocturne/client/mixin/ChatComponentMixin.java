package dev.nocturne.client.mixin;

import dev.nocturne.client.module.Hooks;
import java.util.List;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Better Chat: timestamps, stacking of repeated messages and a longer history. */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	@Shadow @Final private List<GuiMessage> allMessages;
	@Shadow @Final private List<GuiMessage.Line> trimmedMessages;

	@Unique private @Nullable String nocturne$lastRaw;
	@Unique private @Nullable Component nocturne$lastShown;
	@Unique private int nocturne$repeat;

	@ModifyVariable(method = "addMessage(Lnet/minecraft/network/chat/Component;Lnet/minecraft/network/chat/MessageSignature;Lnet/minecraft/client/GuiMessageTag;)V",
			at = @At("HEAD"), argsOnly = true)
	private Component nocturne$decorate(Component message) {
		dev.nocturne.client.module.utility.ChatBubblesModule.onChat(message.getString());
		if (Hooks.betterChat == null || !Hooks.betterChat.isEnabled()) {
			nocturne$lastRaw = null;
			return message;
		}
		String raw = message.getString();
		// Stack only when the newest message on screen is still the one this mixin added last.
		boolean repeat = Hooks.betterChat.stacks() && raw.equals(nocturne$lastRaw) && !allMessages.isEmpty()
				&& allMessages.getFirst().content() == nocturne$lastShown;
		if (repeat) {
			allMessages.removeFirst();
			if (!trimmedMessages.isEmpty()) trimmedMessages.removeFirst(); // the last line of that message
			while (!trimmedMessages.isEmpty() && !trimmedMessages.getFirst().endOfEntry()) trimmedMessages.removeFirst();
			nocturne$repeat++;
		} else {
			nocturne$repeat = 1;
		}
		nocturne$lastRaw = raw;
		nocturne$lastShown = Hooks.betterChat.decorate(message, nocturne$repeat);
		return nocturne$lastShown;
	}

	@ModifyConstant(method = {"addMessageToDisplayQueue", "addMessageToQueue"}, constant = @Constant(intValue = 100))
	private int nocturne$history(int vanilla) {
		return Hooks.betterChat == null ? vanilla : Hooks.betterChat.historyLimit(vanilla);
	}

	@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "render(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IIZ)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;", ordinal = 1))
	private Object nocturne$chatBackground(Object opacity) {
		return Hooks.betterChat == null ? opacity : (Object) Hooks.betterChat.background((Double) opacity);
	}
}
