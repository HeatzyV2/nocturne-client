package dev.nocturne.client.module.utility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChatParsingTest {
	private static String said(String line, String name) {
		int at = ChatBubblesModule.word(line, name);
		return at < 0 ? null : ChatBubblesModule.message(line, at, at + name.length());
	}

	@Test
	void findsWhatAPlayerSaid() {
		assertEquals("hello", said("<Steve> hello", "Steve"));
		assertEquals("salut à tous", said("[VIP] Steve » salut à tous", "Steve"));
		assertNull(said("Alex: hi Steve: how are you", "Steve"), "a name inside someone else's message");
		assertNull(said("Steve -> Alex: secret", "Steve"), "private messages stay private");
		assertNull(said("Steve2: hello", "Steve"));
		assertNull(said("Steve joined the game", "Steve"));
	}

	@Test
	void wrapsLongMessages() {
		var lines = ChatBubblesModule.lines("word ".repeat(60));
		assertEquals(4, lines.size());
		assertTrue(lines.getLast().endsWith("…"));
		assertEquals(26, ChatBubblesModule.lines("x".repeat(30)).getFirst().length());
	}

	@Test
	void readsPayments() {
		assertEquals(new PaymentsModule.Payment("Steve", 1_500_000), PaymentsModule.parse("Steve paid you $1.5M."));
		assertEquals(new PaymentsModule.Payment(".Bedrock_1", 1234), PaymentsModule.parse("§aYou were paid §2$1,234 by .Bedrock_1"));
		assertEquals(new PaymentsModule.Payment("Alex", 20), PaymentsModule.parse("Alex vous a payé $20"));
		assertNull(PaymentsModule.parse("<Bob> Steve paid you $5"), "a player pretending in the chat");
		assertNull(PaymentsModule.parse("Steve paid you $0"));
		assertEquals("3000000", PaymentsModule.plain(3e6));
		assertEquals("0.50", PaymentsModule.plain(0.5));
		assertEquals("1.5M", PaymentsModule.compact(1.5e6));
	}
}
