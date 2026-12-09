package dev.nocturne.client.core.event;

import net.minecraft.client.Minecraft;

/** Posted at the end of every client tick (20 Hz). A single reused instance: no allocation per tick. */
public final class TickEvent {
	public static final TickEvent INSTANCE = new TickEvent();
	public Minecraft client;

	private TickEvent() {
	}
}
