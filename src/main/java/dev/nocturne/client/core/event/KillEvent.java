package dev.nocturne.client.core.event;

import net.minecraft.world.entity.LivingEntity;

/** Someone or something died of what the local player did: a blow, a crystal or an anchor. */
public record KillEvent(LivingEntity victim) {
}
