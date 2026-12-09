package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WelcomeTest {
	private static final long NOW = 100_000_000_000L;

	@Test
	void aRealAbsenceGetsAGreetingAndAShortOneAHello() {
		assertEquals(2, Welcome.greeting(Welcome.LONG_MILLIS, NOW, null));
		assertEquals(2, Welcome.greeting(Welcome.LONG_MILLIS, NOW, NOW - 1));
		assertEquals(1, Welcome.greeting(Welcome.SHORT_MILLIS, NOW, null));
		assertEquals(0, Welcome.greeting(Welcome.SHORT_MILLIS - 1, NOW, null));
		assertEquals(0, Welcome.greeting(0, NOW, null));
	}

	@Test
	void comingAndGoingDoesNotEarnAHelloEachTime() {
		assertEquals(0, Welcome.greeting(Welcome.SHORT_MILLIS, NOW, NOW - Welcome.HELLO_GAP_MILLIS + 1));
		assertEquals(1, Welcome.greeting(Welcome.SHORT_MILLIS, NOW, NOW - Welcome.HELLO_GAP_MILLIS));
	}

	@Test
	void sheTellsTheMostPressingThingThatChanged() {
		Welcome.Seen then = new Welcome.Seen("Bloomtide", "chair-a", "", Welcome.NONE, "");
		assertEquals("", Welcome.change(then, new Welcome.Seen("Bloomtide", "chair-a", "Ann", Welcome.NONE, "")));
		assertEquals("And it's Deepfrost now.", Welcome.change(then, new Welcome.Seen("Deepfrost", "chair-a", "Ann", Welcome.NONE, "")));
		assertEquals("Bob holds the Chair now.", Welcome.change(then, new Welcome.Seen("Deepfrost", "chair-b", "Bob", Welcome.NONE, "")));
		assertEquals("Nobody holds the Chair right now.", Welcome.change(then, new Welcome.Seen("Bloomtide", Welcome.NONE, "", Welcome.NONE, "")));
		assertTrue(Welcome.change(then, new Welcome.Seen("Bloomtide", "dictator:x", "Rex", Welcome.NONE, "")).startsWith("Rex runs everything now."));
		assertEquals("There's a Blight on now. The notice board has it.", Welcome.change(then, new Welcome.Seen("Deepfrost", "chair-b", "Bob", "Blight", "")));
		assertEquals("Oakvale is under siege. They need you.", Welcome.change(then, new Welcome.Seen("Deepfrost", "chair-b", "Bob", "Blight", "Oakvale")));
	}

	@Test
	void whatSheNeverLookedAtIsNoChange() {
		Welcome.Seen never = new Welcome.Seen("", "", "", "", "");
		assertEquals("", Welcome.change(never, new Welcome.Seen("Deepfrost", "chair-b", "Bob", "Blight", "")));
	}

	@Test
	void everyGreetingIsFilledIn() {
		for (String line : Welcome.LONG_LINES) {
			String said = Lines.fill(line, "name", "Sam", "away", "5 hours");
			assertFalse(said.contains("{"), said);
			assertTrue(said.contains("5 hours") || said.contains("5 Hours"), said);
		}
		for (String line : Welcome.SHORT_LINES) {
			assertFalse(Lines.fill(line, "name", "Sam").contains("{"));
		}
		// She walks over for a real welcome.
		assertEquals("cross", Welcome.LONG_WAY.move());
		assertEquals(Direction.Place.OUT, Welcome.LONG_WAY.place());
	}
}
