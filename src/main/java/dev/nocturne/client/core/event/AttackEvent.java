package dev.nocturne.client.core.event;

import net.minecraft.world.entity.Entity;

/** The local player swung at an entity (detected client-side by Fabric's AttackEntityCallback). */
public record AttackEvent(Entity target, long timeMillis) {
}
