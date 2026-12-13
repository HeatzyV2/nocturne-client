package dev.nocturne.client.emote;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

class EmoteRoomKeyTest {
	@Test
	void sameServerTypedDifferentlyGivesOneRoom() {
		String key = EmoteManager.roomKey("elysiasmp.com");
		assertEquals(key, EmoteManager.roomKey("ElysiaSMP.com"));
		assertEquals(key, EmoteManager.roomKey(" elysiasmp.com:25565 "));
		assertEquals(key, EmoteManager.roomKey("elysiasmp.com."));
	}

	@Test
	void otherPortIsAnotherServer() {
		assertEquals("elysiasmp.com:25566", EmoteManager.roomKey("elysiasmp.com:25566"));
		assertNotEquals(EmoteManager.roomKey("elysiasmp.com"), EmoteManager.roomKey("elysiasmp.com:25566"));
	}
}
