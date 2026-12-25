package dev.nocturne.client.cosmetic;

import dev.nocturne.client.module.Hooks;
import dev.nocturne.client.online.NocturneOnline;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

/** The look of each player: yours from your modules, the others' from the Nocturne online service. */
public final class Looks {
	private Looks() {
	}

	/** Null when this player wears nothing, is blocked, or does not use Nocturne. */
	public static Look of(AbstractClientPlayer player) {
		return player == Minecraft.getInstance().player ? own() : NocturneOnline.look(player.getUUID());
	}

	/** From a render state id; null for anything that is not a player of this world. */
	public static Look of(int entityId) {
		var level = Minecraft.getInstance().level;
		Entity e = level == null ? null : level.getEntity(entityId);
		return e instanceof AbstractClientPlayer p ? of(p) : null;
	}

	/** Your own look, straight from the settings. */
	public static Look own() {
		var c = Hooks.cosmetics;
		boolean on = c != null && c.isEnabled();
		var jump = Hooks.jumpCircles;
		boolean jumps = jump != null && jump.isEnabled();
		var aura = Hooks.aura;
		var cosmos = Hooks.cosmos;
		return new Look(on ? c.wingsId() : null, on ? c.wingsColor() : 0, on ? c.wingsScale() : 1, on ? c.hatId() : null, on ? c.bladeId() : null,
				on ? c.petId() : null, on && c.crown(), on ? c.gem() : 0, on && c.halo(), on ? c.haloColor() : 0, on && c.companion(),
				on ? c.companionScale() : 0.25f, aura == null ? null : aura.sharedStyle(), aura == null ? null : aura.sharedColor(),
				jumps ? jump.effectId() : null, jumps ? jump.effectColor() : 0, Hooks.pvpRank == null ? null : Hooks.pvpRank.shared(),
				cosmos == null ? null : cosmos.sharedWeapon(), cosmos == null ? null : cosmos.sharedArmor(),
				dev.nocturne.client.cosmos.Constellation.get() == null ? null : dev.nocturne.client.cosmos.Constellation.get().shared());
	}
}
