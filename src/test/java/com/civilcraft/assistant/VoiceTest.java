package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VoiceTest {
	@Test
	void lettersSoundAndTheGapsBetweenWordsDoNot() {
		// Seven letters over seventy ticks: ten ticks each.
		String line = "Hi Sam.";
		assertEquals('H', Voice.letter(line, 0, 70));
		assertEquals('i', Voice.letter(line, 10, 70));
		assertEquals(0, Voice.letter(line, 20, 70));
		assertEquals('S', Voice.letter(line, 30, 70));
		assertEquals(0, Voice.letter(line, 60, 70));
		assertEquals(0, Voice.letter(line, 70, 70));
		assertEquals(0, Voice.letter(line, -1, 70));
		assertEquals(0, Voice.letter("", 0, 70));
		assertEquals(0, Voice.letter(line, 0, 0));
	}

	@Test
	void herMoodMovesHerVoice() {
		assertTrue(Voice.pitch('a', 0, "happy") > Voice.pitch('a', 0, "smug"));
		assertTrue(Voice.pitch('a', 0, "sad") < Voice.pitch('a', 0, "smug"));
		assertEquals(Voice.pitch('a', 0, "smug"), Voice.pitch('a', 0, null));
		assertEquals(Voice.pitch('a', 0, "smug"), Voice.pitch('A', 0, "smug"));
	}

	@Test
	void everyNoteIsOneTheGameCanPlay() {
		for (char letter = '0'; letter <= 'z'; letter++) {
			for (int own = -2; own <= 2; own++) {
				for (String face : List.of("happy", "smug", "sad")) {
					float pitch = Voice.pitch(letter, own, face);
					assertTrue(pitch >= 0.5f && pitch <= 2.0f);
				}
			}
		}
	}

	@Test
	void everyPlayerHasTheirOwnShiftAndKeepsIt() {
		for (int i = 0; i < 50; i++) {
			UUID player = new UUID(i * 31L, i);
			int own = Voice.own(player);
			assertTrue(own >= -2 && own <= 2);
			assertEquals(own, Voice.own(player));
		}
	}
}
