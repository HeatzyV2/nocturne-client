package dev.nocturne.client.emote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DuoEmotesTest {
	@Test
	void rockPaperScissors() {
		assertEquals(0, DuoEmotes.winner(1, 1));
		assertEquals(1, DuoEmotes.winner(0, 2)); // rock beats scissors
		assertEquals(1, DuoEmotes.winner(1, 0)); // paper beats rock
		assertEquals(1, DuoEmotes.winner(2, 1)); // scissors beat paper
		assertEquals(-1, DuoEmotes.winner(2, 0));
	}
}
