package dev.nocturne.client.module.utility;

import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.BoolSetting;
import dev.nocturne.client.module.setting.NumberSetting;
import dev.nocturne.client.ui.Icons;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * Chat timestamps (click one to copy its message), repeated messages stacked as "×n" and a longer history
 * (see ChatComponentMixin).
 */
public final class BetterChatModule extends Module {
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private final BoolSetting timestamps = settings.bool("timestamps", true);
	private final BoolSetting stack = settings.bool("stack", true);
	private final NumberSetting history = settings.number("history", 1000, 100, 5000, 100);
	private final NumberSetting background = settings.number("background", 1.0, 0.0, 1.0, 0.1);

	public BetterChatModule() {
		super("better_chat", ModuleCategory.UTILITY, Icons.LAYOUT_GRID, false);
	}

	/** Scales vanilla's text background opacity. */
	public double background(double vanilla) {
		return isEnabled() ? vanilla * background.value() : vanilla;
	}

	public boolean stacks() {
		return isEnabled() && stack.value();
	}

	public int historyLimit(int vanilla) {
		return isEnabled() ? Math.max(vanilla, history.intValue()) : vanilla;
	}

	/** The message as shown: timestamp and repeat count added around the original. */
	public Component decorate(Component message, int count) {
		if (!isEnabled()) return message;
		MutableComponent out = Component.empty();
		if (timestamps.value()) {
			out.append(Component.literal("[" + LocalTime.now().format(TIME) + "] ").withStyle(style -> style
					.withColor(ChatFormatting.DARK_GRAY)
					.withClickEvent(new ClickEvent.CopyToClipboard(message.getString()))
					.withHoverEvent(new HoverEvent.ShowText(Component.translatable("nocturne.better_chat.copy")))));
		}
		out.append(message);
		if (count > 1) out.append(Component.literal(" ×" + count).withStyle(ChatFormatting.GRAY));
		return out;
	}
}
