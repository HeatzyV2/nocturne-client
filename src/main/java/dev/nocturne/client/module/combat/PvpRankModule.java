package dev.nocturne.client.module.combat;

import dev.nocturne.client.cosmetic.Look;
import dev.nocturne.client.cosmetic.Looks;
import dev.nocturne.client.module.Module;
import dev.nocturne.client.module.ModuleCategory;
import dev.nocturne.client.module.setting.EnumSetting;
import dev.nocturne.client.ui.Icons;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/** PvP rank before the name: players choose their own, nothing verifies it. */
public final class PvpRankModule extends Module {
	public enum Rank {
		NONE(0), HT1(0xFFD84D), LT1(0xF2C14E), HT2(0xFF9F43), LT2(0xF5A86B), HT3(0xFF6B9A), LT3(0xE58CB0), HT4(0x7FB2FF), LT4(0x9EBBE8), HT5(0x9BE3A8), LT5(0xB4D9BC);

		final int color;

		Rank(int color) {
			this.color = color;
		}
	}

	private final EnumSetting<Rank> rank = settings.choice("rank", Rank.NONE);

	public PvpRankModule() {
		super("pvp_rank", ModuleCategory.COMBAT, Icons.STAR, false);
	}

	/** The rank shared with other players, or null. */
	public String shared() {
		return isEnabled() && rank.value() != Rank.NONE ? rank.value().name().toLowerCase(Locale.ROOT) : null;
	}

	/** The name with its rank in front, or null when there is none to show. */
	public Component decorate(AbstractClientPlayer player, Component name) {
		if (!isEnabled() || name == null) return null;
		Look look = Looks.of(player);
		if (look == null || look.rank() == null) return null;
		for (Rank r : Rank.values()) {
			if (r == Rank.NONE || !r.name().equalsIgnoreCase(look.rank())) continue;
			return Component.empty().append(Component.literal(r.name() + " ").withStyle(s -> s.withBold(true).withColor(r.color))).append(name);
		}
		return null;
	}
}
