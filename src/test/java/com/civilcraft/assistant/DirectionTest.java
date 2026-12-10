package com.civilcraft.assistant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.civilcraft.assistant.Direction.Place;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The tag the model puts in front of a reply to say how she acts it out, and the guess for lines that come without one. */
class DirectionTest {
	@Test
	void theTagComesOffAndSaysWhatSheDoes() {
		Direction.Parsed parsed = Direction.parse("[happy wave out] There you are! I missed you.");
		assertEquals("There you are! I missed you.", parsed.text());
		assertEquals(Direction.of("happy", "wave", null, null, Place.OUT), parsed.direction());
		Direction.Parsed late = Direction.parse("Fine. Have it your way. [wink heart]");
		assertEquals("Fine. Have it your way.", late.text());
		assertEquals(Direction.of("wink", null, null, "heart", null), late.direction());
		assertEquals(Place.IN, Direction.parse("[in] Back to work, then.").direction().place());
	}

	@Test
	void modelsDoNotSpellTheWayTheyWereTold() {
		assertEquals(Direction.of("smile", "wave", null, null, null), Direction.parse("[Smiling, waving] Hi.").direction());
		assertEquals(Direction.of("laugh", "think", "nod", null, null), Direction.parse("[giggle / chin / nods] Yes.").direction());
		// The first word of a kind wins, and a second tag mid-sentence still comes out of the text.
		assertEquals("happy", Direction.parse("[happy sad] Hm.").direction().face());
		Direction.Parsed mid = Direction.parse("[smile] Cows moo to find the herd. [wink] Just like you.");
		assertEquals("Cows moo to find the herd. Just like you.", mid.text());
		assertEquals("smile", mid.direction().face());
	}

	@Test
	void theCutOffMarkerIsNotATag() {
		Direction.Parsed parsed = Direction.parse("The door is gone. [CUT]");
		assertEquals("The door is gone. [CUT]", parsed.text());
		assertTrue(parsed.direction().empty());
		assertEquals("The door is gone. [cut]", Direction.parse("[worried] The door is gone. [cut]").text());
	}

	@Test
	void whatIsNotATagStaysUnlessItStandsWhereTagsStand() {
		// At the very start it is a stage direction, understood or not, and the player must not see it.
		assertEquals("Hello.", Direction.parse("[whispering softly] Hello.").text());
		// Anywhere else, brackets she does not understand are just text.
		assertEquals("The notice was signed [MFLUX] as always.", Direction.parse("The notice was signed [MFLUX] as always.").text());
		assertEquals("No tags here.", Direction.parse("No tags here.").text());
		assertTrue(Direction.parse("No tags here.").direction().empty());
	}

	@Test
	void whatTheTagLeavesOpenComesFromTheGuess() {
		Direction guess = Direction.of("smile", "cheek", null, "question", null);
		assertEquals(guess, Direction.NONE.or(guess));
		assertEquals(Direction.of("happy", "cheek", null, "question", Place.OUT), Direction.of("happy", null, null, null, Place.OUT).or(guess));
	}

	@Test
	void whatSheRemembersSayingKeepsItsTag() {
		assertEquals("[happy wave out] ", Direction.of("happy", "wave", null, null, Place.OUT).tag());
		assertEquals("[nod] ", Direction.of(null, null, "nod", null, null).tag());
		assertEquals("", Direction.NONE.tag());
		// Written back and read again, a tag means the same.
		Direction all = Direction.of("shy", "cheek", "sway", "heart", Place.IN);
		assertEquals(all, Direction.parse(all.tag() + "Oh.").direction());
	}

	@Test
	void aLineWithoutATagGetsAGuess() {
		assertEquals("sleepy", Direction.guess("...").face());
		Direction hurt = Direction.guess("You're hurt, Sam. Please eat something. For me.");
		assertEquals("worried", hurt.face());
		assertEquals(Place.OUT, hurt.place());
		assertEquals("question", Direction.guess("Shall I remind you where the bank is?").sign());
		assertEquals("happy", Direction.guess("A tunnel! They open out here now and then.").face());
		assertEquals(Place.OUT, Direction.guess("Oh, you're awake. Hi Sam.").place());
		Direction plain = Direction.guess("The Banker keeps your coins safe.");
		assertEquals("smile", plain.face());
		// A plain answer leaves her where she is.
		assertNull(plain.place());
	}

	@Test
	void everyFaceThePromptOffersIsOneSheCanMake() {
		for (String face : List.of("smile", "happy", "laugh", "soft", "smug", "worried", "sad", "surprised", "shy", "wink", "think", "serious", "sleepy")) {
			assertTrue(Puppet.knows(face), face);
			assertEquals(face, Direction.parse("[" + face + "] x").direction().face());
		}
		for (String arms : List.of("wave", "chest", "hips", "cheek", "cheer", "clasp", "rain", "cold", "heat", "guard")) {
			assertEquals(arms, Direction.parse("[" + arms + "] x").direction().arms());
		}
		assertEquals("think", Direction.parse("[chin] x").direction().arms());
		assertEquals("rain", Direction.parse("[umbrella] x").direction().arms());
		assertEquals("guard", Direction.parse("[fists] x").direction().arms());
	}
}
