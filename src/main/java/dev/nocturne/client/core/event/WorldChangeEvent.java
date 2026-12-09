package dev.nocturne.client.core.event;

/** Posted when the client joins or leaves a world, so modules can reset per-world state. */
public record WorldChangeEvent(boolean joined) {
}
