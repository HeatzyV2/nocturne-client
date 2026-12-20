package dev.nocturne.client.mixin;

import java.util.function.Supplier;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a skin change show on the local player in a world without reconnecting. */
@Mixin(PlayerInfo.class)
public interface PlayerInfoAccessor {
	@Accessor("skinLookup")
	void nocturne$setSkinLookup(Supplier<PlayerSkin> lookup);
}
